package top.ctnstudio.yearecho.server.firecracker;

import top.ctnstudio.yearecho.world.item.firework.LongFireworkTubeItem;
import top.ctnstudio.yearecho.world.entity.firecracker.BigRedFirecracker;
import java.util.function.Consumer;
import top.ctnstudio.yearecho.world.blockentity.firecracker.FuseWireBlockEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.server.level.ServerPlayer;
import top.ctnstudio.yearecho.common.gameplay.festival.FestivalProgress;
import top.ctnstudio.yearecho.world.entity.firework.FireworkCarrierEntity;
import top.ctnstudio.yearecho.world.entity.projectile.firecracker.ThrownFirecracker;
import top.ctnstudio.yearecho.common.gameplay.firecracker.fuse.FuseState;
import top.ctnstudio.yearecho.world.item.firecracker.FirecrackerItem;
import top.ctnstudio.yearecho.world.item.firecracker.SparklerItem;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.util.firecracker.FirecrackerWaterproof;
import top.ctnstudio.yearecho.util.server.firecracker.FuseStackUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import java.util.UUID;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

@SuppressWarnings("deprecation")
public final class FuseExposure {
	private static final double CONTACT_EPSILON = 1.0E-6;
	private static final float WATER_CHANCE = 0.70F;
	private static final float POWDER_SNOW_CHANCE = 0.30F;

	public static boolean canLight(Entity holder, ItemStack stack) {
		return FirecrackerWaterproof.isWaterproof(stack) || !submerged(holder);
	}

	public static boolean submerged(Entity entity) {
		return submerged(entity.level(), entity.getBoundingBox());
	}

	public static boolean submerged(net.minecraft.world.level.Level level, AABB bounds) {
		AABB box = bounds.deflate(CONTACT_EPSILON);
		for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ),
				BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
			if (!level.hasChunkAt(pos)) {
				continue;
			}
			FluidState fluid = level.getFluidState(pos);
			if (fluid.is(FluidTags.WATER) && pos.getY() + fluid.getHeight(level, pos) > box.minY) {
				return true;
			}
		}
		return false;
	}

	public static void pause(ItemStack stack, long now) {
		if (stack.getItem() instanceof SparklerItem) {
			SparklerItem.extinguish(stack, now);
			return;
		}
		FuseState fuse = vulnerableFuse(stack);
		if (fuse != null && !fuse.isDue(now)) {
			saveRemaining(stack, fuse.remaining(now));
			stack.remove(YearEchoDataComponents.FUSE.get());
		}
	}

	public static void saveRemaining(ItemStack stack, int ticks) {
		stack.set(YearEchoDataComponents.FUSE_REMAINING.get(), ticks);
	}

	public static int takeRemaining(ItemStack stack) {
		Integer saved = stack.get(YearEchoDataComponents.FUSE_REMAINING.get());
		if (saved == null) {
			return 0;
		}
		stack.remove(YearEchoDataComponents.FUSE_REMAINING.get());
		return Math.max(1, saved);
	}

	public static FuseState ignite(ServerLevel level, ItemStack stack, @Nullable UUID owner, int duration) {
		FuseState fresh = FuseState.ignite(level, owner, duration);
		int saved = takeRemaining(stack);
		if (saved == 0) {
			return fresh;
		}
		return fresh.withRemaining(FuseState.now(level), Math.min(saved, duration)).withEnvironmentExposed(true);
	}

	public static boolean tickStack(ServerLevel level, ItemStack stack, Player player) {
		FuseState fuse = vulnerableFuse(stack);
		return fuse != null && updateExposure(level, stack, fuse, player.position(), heldExposure(level, player), false) != null;
	}

	public static float heldExposure(ServerLevel level, Player player) {
		return exposure(level, player.position(), player.getBoundingBox(), player.getBoundingBox().maxY);
	}

	static @Nullable ItemStack exposedCopy(ServerLevel level, ItemStack stack, Vec3 point, AABB contact) {
		FuseState fuse = vulnerableFuse(stack);
		return fuse == null ? null : updateExposure(level, stack, fuse, point, exposure(level, point, contact), true);
	}

	private static @Nullable ItemStack updateExposure(ServerLevel level, ItemStack stack, FuseState fuse, Vec3 point,
	                                                  float chance, boolean copyOnChange) {
		boolean exposed = chance > 0.0F;
		// 每次接触雨水、水体或细雪方块只判定一次。持续暴露时逐刻重试会让引信几乎必然熄灭。
		if (exposed == fuse.wasEnvironmentExposed()) {
			return null;
		}
		ItemStack updated = copyOnChange ? stack.copy() : stack;
		if (exposed && roll(level, chance, point)) {
			if (FirecrackerItem.canLight(stack)) {
				weatherDud(level, fuse, point, chance);
			}
			pause(updated, FuseState.now(level));
		} else {
			updated.set(YearEchoDataComponents.FUSE.get(), fuse.withEnvironmentExposed(exposed));
		}
		return updated;
	}

	public static boolean clearEnvironmentExposure(ItemStack stack) {
		FuseState fuse = FuseStackUtil.fuse(stack);
		if (fuse == null || !fuse.wasEnvironmentExposed()) {
			return false;
		}
		stack.set(YearEchoDataComponents.FUSE.get(), fuse.withEnvironmentExposed(false));
		return true;
	}

	public static void tickThrown(ServerLevel level, ThrownFirecracker entity) {
		ItemStack original = entity.getItem();
		ItemStack updated = exposedCopy(level, original, entity.position(), entity.getBoundingBox());
		if (updated != null) {
			entity.setItem(updated);
		}
	}

	public static float exposure(ServerLevel level, Vec3 point, AABB contact) {
		return exposure(level, point, contact, contact.maxY - 1.0E-4);
	}

	private static float exposure(ServerLevel level, Vec3 point, AABB contact, double top) {
		BlockPos position = BlockPos.containing(point);
		BlockPos upper = BlockPos.containing(point.x, Math.max(point.y, top), point.z);
		if (isRainingAt(level, position) || (!upper.equals(position) && isRainingAt(level, upper))) {
			return WATER_CHANCE;
		}
		boolean powderSnow = false;
		AABB probe = contact.inflate(CONTACT_EPSILON);
		for (BlockPos candidate : BlockPos.betweenClosed(BlockPos.containing(probe.minX, probe.minY, probe.minZ),
				BlockPos.containing(probe.maxX, probe.maxY, probe.maxZ))) {
			if (!level.hasChunkAt(candidate)) {
				continue;
			}
			FluidState fluid = level.getFluidState(candidate);
			if (fluid.is(FluidTags.WATER) && probe.intersects(new AABB(candidate.getX(), candidate.getY(),
					candidate.getZ(), candidate.getX() + 1, candidate.getY() + fluid.getHeight(level, candidate),
					candidate.getZ() + 1))) {
				return WATER_CHANCE;
			}
			BlockState block = level.getBlockState(candidate);
			if (block.is(Blocks.POWDER_SNOW) && contact.intersects(candidate.getX(), candidate.getY(), candidate.getZ(),
					candidate.getX() + 1, candidate.getY() + 1, candidate.getZ() + 1)) {
				powderSnow = true;
			}
		}
		return powderSnow ? POWDER_SNOW_CHANCE : 0.0F;
	}

	private static boolean isRainingAt(ServerLevel level, BlockPos pos) {
		return level.isRaining() && level.hasChunkAt(pos) && level.isRainingAt(pos);
	}

	public static Vec3 handPoint(Player player, InteractionHand hand) {
		Vec3 forward = player.getViewVector(1.0F);
		Vec3 side = forward.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
		boolean right = (player.getMainArm() == HumanoidArm.RIGHT) == (hand == InteractionHand.MAIN_HAND);
		return player.getEyePosition().add(forward.scale(0.65)).add(0.0, -0.35, 0.0)
				.add(side.scale(right ? 0.26 : -0.26));
	}

	public static boolean roll(ServerLevel level, float chance, Vec3 point) {
		if (level.getRandom().nextFloat() >= chance) {
			return false;
		}
		level.playSound(null, point.x, point.y, point.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 1.5F);
		return true;
	}

	public static void weatherDud(ServerLevel level, FuseState fuse, Vec3 point, float chance) {
		if (fuse.owner() == null) return;
		if (chance == POWDER_SNOW_CHANCE || isRainingAt(level, BlockPos.containing(point))) {
			FestivalProgress.trigger(level.getServer().getPlayerList().getPlayer(fuse.owner()), "rain_snow_dud");
		}
	}

	public static void splash(ServerLevel level, Entity bottle, Vec3 impact) {
		boolean extinguished = false;
		AABB area = bottle.getBoundingBox().move(impact.subtract(bottle.position())).inflate(4.0, 2.0, 4.0);
		for (Entity target : level.getEntities(bottle, area, entity -> entity.isAlive()
				&& (entity instanceof ItemEntity || entity instanceof ThrownFirecracker
				|| entity instanceof FireworkCarrierEntity || entity instanceof Player))) {
			if (target instanceof Player player) {
				extinguished |= splashHands(level, player, area, impact);
				continue;
			}
			if (target.distanceToSqr(impact) < 16.0) {
				extinguished |= splashEntity(level, target);
			}
		}
		for (var red : BigRedFirecracker.near(level, area)) {
			extinguished |= red.splash(level, area, impact, WATER_CHANCE);
		}
		extinguished |= splashWires(level, area, impact);
		if (extinguished && bottle instanceof Projectile projectile && projectile.getOwner() instanceof ServerPlayer player) {
			FestivalProgress.trigger(player, "splash_water_extinguish");
		}
	}

	private static boolean splashHands(ServerLevel level, Player player, AABB area, Vec3 impact) {
		if (player.isSpectator()) return false;
		boolean extinguished = false;
		for (InteractionHand hand : InteractionHand.values()) {
			Vec3 point = handPoint(player, hand);
			ItemStack stack = player.getItemInHand(hand);
			if (area.contains(point) && point.distanceToSqr(impact) < 16.0 && splashStack(level, stack, point)) {
				extinguished |= FirecrackerItem.canLight(stack);
				player.getInventory().setChanged();
				player.containerMenu.broadcastChanges();
			}
		}
		return extinguished;
	}

	private static boolean splashEntity(ServerLevel level, Entity target) {
		if (target instanceof ItemEntity item && vulnerableFuse(item.getItem()) != null) {
			return splashCopy(level, item.getItem(), item.position(), item::setItem);
		}
		if (target instanceof ThrownFirecracker thrown && vulnerableFuse(thrown.getItem()) != null) {
			return splashCopy(level, thrown.getItem(), thrown.position(), thrown::setItem);
		}
		if (target instanceof FireworkCarrierEntity firework) { firework.splashFuse(level, WATER_CHANCE); }
		return false;
	}

	private static boolean splashWires(ServerLevel level, AABB area, Vec3 impact) {
		boolean extinguished = false;
		for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(area.minX, area.minY, area.minZ),
				BlockPos.containing(area.maxX, area.maxY, area.maxZ))) {
			if (Vec3.atCenterOf(pos).distanceToSqr(impact) >= 16.0 || !level.hasChunkAt(pos)) continue;
			var block = level.getBlockEntity(pos);
			if (block instanceof FuseWireBlockEntity wire && wire.isBurning()
					&& roll(level, WATER_CHANCE, Vec3.atCenterOf(pos))) {
				extinguished |= wire.extinguish(level);
			}
		}
		return extinguished;
	}

	private static boolean splashCopy(ServerLevel level, ItemStack stack, Vec3 point, Consumer<ItemStack> replace) {
		ItemStack updated = stack.copy();
		if (!splashStack(level, updated, point)) return false;
		replace.accept(updated);
		return FirecrackerItem.canLight(updated);
	}

	private static boolean splashStack(ServerLevel level, ItemStack stack, Vec3 point) {
		if (vulnerableFuse(stack) == null || !roll(level, WATER_CHANCE, point)) {
			return false;
		}
		pause(stack, FuseState.now(level));
		return true;
	}

	private static FuseState vulnerableFuse(ItemStack stack) {
		return (FirecrackerItem.canLight(stack) || stack.getItem() instanceof LongFireworkTubeItem || stack.getItem() instanceof SparklerItem)
				&& !FirecrackerWaterproof.isWaterproof(stack)
				? stack.get(YearEchoDataComponents.FUSE.get()) : null;
	}
}
