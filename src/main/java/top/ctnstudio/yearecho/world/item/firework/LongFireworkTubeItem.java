package top.ctnstudio.yearecho.world.item.firework;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.CampfireBlock;
import top.ctnstudio.yearecho.common.gameplay.placement.PropPlacement;
import top.ctnstudio.yearecho.world.entity.firework.WorkbenchCredit;
import top.ctnstudio.yearecho.common.advancement.FestivalAchievements;
import top.ctnstudio.yearecho.util.firecracker.FirecrackerWaterproof;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import top.ctnstudio.yearecho.api.firework.FireworkProgram;
import top.ctnstudio.yearecho.common.firework.ShowItems;
import top.ctnstudio.yearecho.common.gameplay.firecracker.fuse.FuseState;
import top.ctnstudio.yearecho.common.resource.FireworkLocators;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.server.firecracker.PyroProgress;
import top.ctnstudio.yearecho.util.firecracker.FuseIgnitionUtil;
import top.ctnstudio.yearecho.world.entity.firework.FireworkTubeEntity;

public class LongFireworkTubeItem extends Item {
	public LongFireworkTubeItem(Properties properties) {
		super(properties.stacksTo(1));
	}

	private static boolean burning(ItemStack stack) {
		return stack.getItem() instanceof LongFireworkTubeItem && stack.has(YearEchoDataComponents.FUSE.get());
	}

	public static boolean lightPair(Level level, Player player, BlockPos pos) {
		var state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof BaseFireBlock)
				&& !(state.getBlock() instanceof CampfireBlock && state.getValue(CampfireBlock.LIT))) return false;
		if (!(player.getMainHandItem().getItem() instanceof LongFireworkTubeItem)
				|| !(player.getOffhandItem().getItem() instanceof LongFireworkTubeItem)) return false;
		boolean handled = false;
		for (InteractionHand hand : InteractionHand.values()) {
			var stack = player.getItemInHand(hand);
			if (burning(stack) || ShowItems.isSpentTube(stack)) continue;
			handled = true;
			if (level instanceof ServerLevel server && !FuseIgnitionUtil.igniteInHand(server, player, hand, stack, 16)) {
				PyroProgress.lit(server, player.getUUID());
			}
		}
		return handled;
	}

	private static boolean launch(ServerLevel level, Player player, ItemStack stack, @Nullable FireworkProgram program,
	                              int fired, List<Runnable> bursts) {
		InteractionHand hand = player.getMainHandItem() == stack ? InteractionHand.MAIN_HAND
				: player.getOffhandItem() == stack ? InteractionHand.OFF_HAND : null;
		if (hand == null) return false;
		var axis = player.getLookAngle();
		var local = FireworkLocators.launch("firework_tube_long", player.getUUID(), fired);
		var side = player.getUpVector(1.0F).cross(axis).normalize();
		var origin = player.getEyePosition().add(axis.scale(local.y - 0.425))
				.add(side.scale(local.x)).add(axis.cross(side).scale(local.z));
		return ShowItems.launch(level, player, origin, axis, ShowItems.inherited(stack), program, fired, hand);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.isUsingItem() || stack.has(YearEchoDataComponents.FUSE.get()) || ShowItems.isSpentTube(stack)) {
			return InteractionResult.PASS;
		}
		InteractionHand ignitionHand = FuseIgnitionUtil.findIgnitionHand(player, hand);
		InteractionHand opposite = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
		if (ignitionHand == null && !burning(player.getItemInHand(opposite))) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel server) {
			int duration = 16;
			if (FuseIgnitionUtil.igniteInHand(server, player, hand, stack, duration)) {
				return InteractionResult.FAIL;
			}
			if (ignitionHand != null) {
				FuseIgnitionUtil.consumeIgniter(player, ignitionHand, player.getItemInHand(ignitionHand));
			}
			PyroProgress.lit(server, player.getUUID());
		}
		return InteractionResult.SUCCESS;
	}

	public boolean tickSalvo(ServerLevel level, Player player, ItemStack stack, long now,
	                         Set<UUID> consumed, List<Runnable> bursts) {
		FuseState fuse = stack.get(YearEchoDataComponents.FUSE.get());
		if (fuse != null && player.getMainHandItem() != stack && player.getOffhandItem() != stack) {
			if (consumed.contains(fuse.id()) || !(PropPlacement.create(level, stack, player) instanceof FireworkTubeEntity tube)) return false;
			tube.setPos(player.position());
			tube.ignite(fuse.owner());
			if (!level.addFreshEntity(tube) || tube.isRemoved()) return false;
			consumed.add(fuse.id());
			PyroProgress.transferred(level, tube, fuse);
			stack.shrink(1);
			return true;
		}
		if (fuse == null || !fuse.isDue(now)) {
			return false;
		}
		int fired = ShowItems.progress(stack);
		int capacity = ShowItems.count(stack);
		if (fired >= capacity || !consumed.add(fuse.id())) {
			stack.remove(YearEchoDataComponents.FUSE.get());
			return true;
		}
		FireworkProgram program = FireworkProgram.decode(ShowItems.data(stack));
		if (launch(level, player, stack, program, fired, bursts)) {
			if (player instanceof ServerPlayer operator) {
				WorkbenchCredit.award(operator, stack);
				if (FirecrackerWaterproof.isWaterproof(stack) && level.isRainingAt(player.blockPosition())) {
					FestivalAchievements.award(operator, 13);
				}
			}
			ShowItems.progress(stack, ++fired);
		}
		if (fired == capacity) {
			stack.remove(YearEchoDataComponents.FUSE.get());
		} else {
			int interval = FireworkProgram.DEFAULT_INTERVAL;
			stack.set(YearEchoDataComponents.FUSE.get(), new FuseState(fuse.id(), interval, now + interval, fuse.owner()));
		}
		return true;
	}
}
