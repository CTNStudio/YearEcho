package top.ctnstudio.yearecho.world.item.firecracker;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

@SuppressWarnings("deprecation")
public class LargeFirecrackerItem extends Item {
	public LargeFirecrackerItem(Properties properties) {
		super(properties);
	}

	@Override
	public @NotNull InteractionResultHolder<ItemStack> use(
			@NotNull Level level,
			Player player,
			@NotNull InteractionHand hand) {
		return FirecrackerItem.useInHand(level, player, hand);
	}

	@Override
	public void releaseUsing(
			@NotNull ItemStack stack,
			@NotNull Level level,
			@NotNull LivingEntity user,
			int timeLeft) {
		FirecrackerItem.releaseThrow(stack, level, user, timeLeft);
	}

	@Override
	public boolean overrideOtherStackedOnMe(
			@NotNull ItemStack stack,
			@NotNull ItemStack other,
			@NotNull Slot slot,
			@NotNull ClickAction action,
			@NotNull Player player,
			@NotNull SlotAccess access) {
		if (action != ClickAction.SECONDARY || stack.isEmpty()) {
			return false;
		}
		return FirecrackerItem.igniteStackInGui(stack, other, slot, player);
	}

	@Override
	public boolean overrideStackedOnOther(
			@NotNull ItemStack stack,
			Slot slot,
			@NotNull ClickAction action,
			@NotNull Player player) {
		ItemStack target = slot.getItem();
		if (action != ClickAction.SECONDARY || stack.isEmpty()) {
			return false;
		}
		return FirecrackerItem.igniteStackInGui(stack, target, slot, player);
	}

	@Override
	public int getUseDuration(@NotNull ItemStack stack) {
		return FirecrackerItem.USE_TICKS;
	}

	@Override
	public @NotNull UseAnim getUseAnimation(@NotNull ItemStack stack) {
		return UseAnim.SPEAR;
	}
}
