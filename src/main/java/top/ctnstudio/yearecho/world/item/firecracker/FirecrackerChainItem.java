package top.ctnstudio.yearecho.world.item.firecracker;

import java.util.Objects;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.world.entity.firework.FirecrackerChainEntity;

public class FirecrackerChainItem extends FirecrackerPropItem {
	public FirecrackerChainItem(Properties properties) {
		super(properties);
	}

	public static int capacity() {
		return FirecrackerChainEntity.STRING_CRACKER_COUNT;
	}

	public static int remaining(ItemStack stack) {
		return Mth.clamp(Objects.requireNonNullElse(YearEchoDataComponents.FIRECRACKER_CHAIN_REMAINING.get(stack), capacity()), 1, capacity());
	}

	public static int popped(ItemStack stack) {
		return capacity() - remaining(stack);
	}

	public static void setRemaining(ItemStack stack, int count) {
		// 完整挂鞭省略剩余响数组件，使其能与新制的挂鞭堆叠。
		if (count >= capacity()) {
			YearEchoDataComponents.FIRECRACKER_CHAIN_REMAINING.remove(stack);
			return;
		}
		YearEchoDataComponents.FIRECRACKER_CHAIN_REMAINING.set(stack, Math.max(1, count));
	}

	@Override
	public boolean isBarVisible(ItemStack stack) {
		return remaining(stack) < capacity() && !YearEchoDataComponents.FUSE.has(stack);
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		return Math.max(1, Math.round(13F * remaining(stack) / capacity()));
	}

	@Override
	public int getBarColor(ItemStack stack) {
		return Mth.hsvToRgb(remaining(stack) / (3F * capacity()), 1, 1);
	}

	@Override
	public boolean shouldCauseReequipAnimation(ItemStack previous, ItemStack current, boolean changedSlot) {
		if (!changedSlot && previous.is(this) && current.is(this) && remaining(previous) != remaining(current)) {
			return false;
		}
		return super.shouldCauseReequipAnimation(previous, current, changedSlot);
	}
}
