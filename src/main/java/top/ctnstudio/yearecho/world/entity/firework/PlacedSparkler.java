package top.ctnstudio.yearecho.world.entity.firework;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Display.ItemDisplay;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
  import top.ctnstudio.yearecho.common.advancement.FestivalAchievements;
import top.ctnstudio.yearecho.common.firework.WorkbenchCost;
import top.ctnstudio.yearecho.common.gameplay.firecracker.fuse.FuseState;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.util.firecracker.FuseIgnitionUtil;
import top.ctnstudio.yearecho.world.item.firecracker.SparklerItem;

public final class PlacedSparkler {
	private static final String ANCHOR = "YearEchoSparklerFace";

	public static boolean use(Level level, Player player, InteractionHand hand, BlockPos pos, Direction face) {
		if (face == null || player.isSpectator() || !player.mayBuild() || !level.hasChunkAt(pos)
				|| player.distanceToSqr(pos.getCenter()) > 36) return false;
		var stack = player.getItemInHand(hand);
		boolean wand = stack.getItem() instanceof SparklerItem;
		var state = level.getBlockState(pos);
		if (wand && !SparklerItem.isLit(stack) && SparklerItem.isLit(player.getItemInHand(
				hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND))) {
			return SparklerItem.light(level, player, hand);
		}
		if (wand && !SparklerItem.isLit(stack) && (state.getBlock() instanceof BaseFireBlock
				|| state.getBlock() instanceof CampfireBlock && state.getValue(CampfireBlock.LIT))) {
			return SparklerItem.light(level, player, hand);
		}
		if (face == Direction.DOWN || !state.isFaceSturdy(level, pos, face)) return false;
		BlockPos cell = pos.relative(face);
		if (!level.hasChunkAt(cell)) return false;
		if (!wand && !stack.isEmpty() && !FuseIgnitionUtil.isIgniter(stack)) return false;
		return useCell(level, player, hand, pos, face, stack, wand, cell);
	}

	private static boolean useCell(Level level, Player player, InteractionHand hand, BlockPos pos, Direction face,
			ItemStack stack, boolean wand, BlockPos cell) {
		Vec3 center = cell.getCenter().subtract(new Vec3(face.getStepX(), face.getStepY(), face.getStepZ()).scale(0.16));
		for (var display : level.getEntitiesOfClass(ItemDisplay.class, new AABB(cell).inflate(0.01))) {
			var slot = display.getSlot(0);
			if (slot == null || !(slot.get().getItem() instanceof SparklerItem) || !display.blockPosition().equals(cell)) continue;
			if (!(level instanceof ServerLevel server)) return true;
			if (!display.getPersistentData().contains(ANCHOR)) continue;
			return interact(server, display, player, hand, stack, slot.get());
		}
		if (!wand || !level.getBlockState(cell).canBeReplaced()) return false;
		if (!(level instanceof ServerLevel server)) return true;
		if (!server.mayInteract(player, pos) || !server.mayInteract(player, cell)) return false;
		var display = new ItemDisplay(EntityType.ITEM_DISPLAY, level);
		display.setPos(center);
		display.setYRot(face == Direction.UP ? player.getYRot() : face.toYRot());
		display.setXRot(face == Direction.UP ? 0 : 55);
		display.getPersistentData().putInt(ANCHOR, face.get3DDataValue());
		var slot = display.getSlot(0);
		if (slot == null || !slot.set(stack.copyWithCount(1)) || !server.addFreshEntity(display)) return false;
		if (!player.getAbilities().instabuild || SparklerItem.isLit(stack)) {
			stack.shrink(1);
		}
		return true;
	}

	private static boolean interact(ServerLevel level, ItemDisplay display, Player player, InteractionHand hand,
									ItemStack held, ItemStack stored) {
		if (!level.mayInteract(player, display.blockPosition())) return false;
		long now = FuseState.now(level);
		if (SparklerItem.remaining(stored, now) <= 0) {
			display.discard();
			return true;
		}
		if (held.isEmpty()) {
			var recovered = stored.copy();
			SparklerItem.extinguish(recovered, now);
			display.discard();
			if (!player.getInventory().add(recovered)) {
				player.drop(recovered, false);
			}
			return true;
		}
		if (SparklerItem.isLit(stored)) {
			return held.getItem() instanceof SparklerItem && SparklerItem.light(level, player, hand);
		}
		if (!SparklerItem.isLit(held) && !FuseIgnitionUtil.canIgnite(stored, held)) return false;
		var lit = stored.copy();
		var fuse = SparklerItem.resume(lit, level, player);
		lit.set(YearEchoDataComponents.FUSE.get(), fuse);
		var slot = display.getSlot(0);
		if (slot == null || !slot.set(lit)) return false;
		if (!SparklerItem.isLit(held)) {
			FuseIgnitionUtil.consumeIgniter(player, hand, held);
		}
		if (player instanceof ServerPlayer operator) {
			FestivalAchievements.award(operator, 20);
		}
		return true;
	}

	public static void tick(Entity entity) {
		if (!(entity instanceof ItemDisplay display) || entity.isRemoved()
				|| !(entity.level() instanceof ServerLevel level) || !display.getPersistentData().contains(ANCHOR)) return;
		var slot = display.getSlot(0);
		if (slot == null || !(slot.get().getItem() instanceof SparklerItem)) return;
		var stack = slot.get();
		var face = Direction.from3DDataValue(display.getPersistentData().getIntOr(ANCHOR, 1));
		BlockPos support = entity.blockPosition().relative(face.getOpposite());
		long now = FuseState.now(level);
		if (SparklerItem.remaining(stack, now) <= 0) {
			display.discard();
			return;
		}
		if (!level.hasChunkAt(support)) return;
		if (!level.getBlockState(support).isFaceSturdy(level, support, face)
				|| !level.getBlockState(entity.blockPosition()).canBeReplaced()) {
			var drop = stack.copy();
			SparklerItem.extinguish(drop, now);
			if (level.addFreshEntity(new ItemEntity(level, entity.getX(), entity.getY(), entity.getZ(), drop))) {
				display.discard();
			}
			return;
		}
		if (!SparklerItem.isLit(stack)) return;
		Vec3 tip = entity.position().add(new Vec3(face.getStepX(), face.getStepY(), face.getStepZ()).scale(0.29));
		if (face != Direction.UP) {
			tip = tip.add(0, 0.2, 0);
		}
		int rgb = WorkbenchCost.color(level.getRandom().nextInt(16));
		var dust = new DustParticleOptions(rgb, 0.75F);
		level.sendParticles(dust, tip.x, tip.y, tip.z, 4, 0.06, 0.06, 0.06, 0.02);
	}
}
