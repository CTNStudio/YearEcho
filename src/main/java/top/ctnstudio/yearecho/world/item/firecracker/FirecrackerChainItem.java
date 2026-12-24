package top.ctnstudio.yearecho.world.item.firecracker;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import top.ctnstudio.yearecho.common.gameplay.firecracker.fuse.FuseState;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.util.firecracker.FuseIgnitionUtil;
import top.ctnstudio.yearecho.world.entity.firework.FirecrackerChainEntity;

public class FirecrackerChainItem extends FirecrackerPropItem {
	public FirecrackerChainItem(Block block, Properties properties) {
		super(block, properties);
	}

	public static int capacity() {
		return FirecrackerChainEntity.STRING_CRACKER_COUNT;
	}

	public static int remaining(ItemStack stack) {
		return Math.clamp(stack.getOrDefault(YearEchoDataComponents.FIRECRACKER_CHAIN_REMAINING, capacity()), 1, capacity());
	}

	public static int popped(ItemStack stack) {
		return capacity() - remaining(stack);
	}

	public static void setRemaining(ItemStack stack, int count) {
		// 完整挂鞭省略剩余响数组件，使其能与新制的挂鞭堆叠。
		if (count >= capacity()) {
			stack.remove(YearEchoDataComponents.FIRECRACKER_CHAIN_REMAINING);
			return;
		}
		stack.set(YearEchoDataComponents.FIRECRACKER_CHAIN_REMAINING, Math.max(1, count));
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		InteractionHand source = FuseIgnitionUtil.findIgnitionHand(player, hand);
		if (source == null || stack.has(YearEchoDataComponents.FUSE.get())) return InteractionResult.PASS;

		if (level instanceof ServerLevel server) {
			var igniter = player.getItemInHand(source);
			if (FuseIgnitionUtil.igniteInHand(server, player, hand, stack, FuseState.STANDARD_DURATION)) return InteractionResult.FAIL;

			FuseIgnitionUtil.consumeIgniter(player, source, igniter);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean isBarVisible(ItemStack stack) {
		return remaining(stack) < capacity() && !stack.has(YearEchoDataComponents.FUSE);
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		return Math.max(1, Math.round(13F * remaining(stack) / capacity()));
	}

	@Override
	public int getBarColor(ItemStack stack) {
		return Mth.hsvToRgb(remaining(stack) / (3F * capacity()), 1, 1);
	}

}
