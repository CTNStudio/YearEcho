package top.ctnstudio.yearecho.gametest;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStackResourceHandler;
import net.neoforged.neoforge.transfer.item.VanillaInventoryCodeHooks;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import top.ctnstudio.yearecho.food.DumplingStack;

final class TransferResourceChecks extends ItemStackResourceHandler {
	private ItemStack stack;
	private int attempts;

	private TransferResourceChecks(ItemStack stack) {
		this.stack = stack;
	}

	@Override
	protected ItemStack getStack() {
		return stack;
	}

	@Override
	protected void setStack(ItemStack stack) {
		this.stack = stack;
	}

	@Override
	public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
		attempts++;
		return super.extract(index, resource, amount, transaction);
	}

	static void verify(HopperBlockEntity hopper, ItemStack mixed) {
		TransferResourceChecks ordinary = new TransferResourceChecks(new ItemStack(Items.STONE, 2));
		if (!VanillaInventoryCodeHooks.extractHook(hopper, ordinary) || ordinary.attempts != 1
				|| ordinary.stack.getCount() != 1 || !hopper.getItem(0).is(Items.STONE)
				|| hopper.getItem(0).getCount() != 1) throw new AssertionError("ordinary transfer repeated");

		TransferResourceChecks source = new TransferResourceChecks(mixed.copy());
		for (int slot = 0; slot < hopper.getContainerSize(); slot++) {
			hopper.setItem(slot, new ItemStack(Items.STONE, 64));
		}
		if (VanillaInventoryCodeHooks.extractHook(hopper, source) || source.attempts != 1
				|| !ItemStack.matches(source.stack, mixed)) throw new AssertionError("rejection lost source");
		hopper.setItem(0, DumplingStack.units(mixed).get(0));
		if (!VanillaInventoryCodeHooks.extractHook(hopper, source) || source.attempts != 2
				|| !ItemStack.listMatches(DumplingStack.units(hopper.getItem(0)), DumplingStack.units(mixed))
				|| !ItemStack.matches(source.getResource(0).toStack(), DumplingStack.units(mixed).get(0))) {
			throw new AssertionError("successful transfer changed units");
		}
		hopper.clearContent();
	}
}
