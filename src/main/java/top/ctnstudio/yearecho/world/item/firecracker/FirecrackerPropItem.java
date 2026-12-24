package top.ctnstudio.yearecho.world.item.firecracker;

import net.minecraft.world.level.Level;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.InteractionHand;
import top.ctnstudio.yearecho.registry.ModCommonItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import top.ctnstudio.yearecho.common.gameplay.placement.PropPlacement;

public class FirecrackerPropItem extends Item {
	public FirecrackerPropItem(Properties properties) {
		super(properties);
	}

	@Override
	public @NotNull InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		if (FirecrackerItem.canLight(player.getItemInHand(hand))) {
			return FirecrackerItem.useInHand(level, player, hand);
		}
		return super.use(level, player, hand);
	}

	@Override
	public boolean overrideOtherStackedOnMe(ItemStack stack, ItemStack other, Slot slot, ClickAction action,
	                                        Player player, SlotAccess access) {
		return action == ClickAction.SECONDARY && FirecrackerItem.igniteStackInGui(stack, other, slot, player);
	}

	@Override
	public boolean overrideStackedOnOther(ItemStack stack, Slot slot, ClickAction action, Player player) {
		return action == ClickAction.SECONDARY && FirecrackerItem.igniteStackInGui(stack, slot.getItem(), slot, player);
	}


	@Override
	public @NotNull InteractionResult useOn(UseOnContext context) {
		Player player = context.getPlayer();
		if (player == null || player.isShiftKeyDown() || player.getOffhandItem().is(ModCommonItemTags.SLIME_BALLS)) {
			return InteractionResult.PASS;
		}

		BlockHitResult hit = new BlockHitResult(
				context.getClickLocation(), context.getClickedFace(), context.getClickedPos(), context.isInside());
		return PropPlacement.place(player, context.getHand(), hit);
	}
}
