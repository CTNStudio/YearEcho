package top.ctnstudio.yearecho.world.item.festival;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import top.ctnstudio.yearecho.food.DumplingStack;
import top.ctnstudio.yearecho.food.KitchenData;


public final class RawDumplingItem extends Item {
	public RawDumplingItem(Properties properties) {
		super(properties);
	}

	@Override
	public void onCraftedBy(ItemStack stack, Player player) {
		super.onCraftedBy(stack, player);
		if (player.level().isClientSide()) return;
		KitchenData.mark(stack, player.getUUID());
		DumplingStack.markMoved(player.getInventory(), stack, player.getUUID());
	}

	@Override
	public boolean overrideStackedOnOther(ItemStack stack, Slot slot, ClickAction action, Player player) {
		return DumplingStack.click(stack, slot, action, player) || super.overrideStackedOnOther(stack, slot, action, player);
	}
}
