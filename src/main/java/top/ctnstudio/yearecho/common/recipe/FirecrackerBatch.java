package top.ctnstudio.yearecho.common.recipe;

import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

class FirecrackerBatch {
	// 每格只消耗一件。配件仅占一格，不允许将不同引信截止刻、强化等级或其他数据合并。
	static ItemStack collect(CraftingInput input, Predicate<ItemStack> material, Predicate<ItemStack> accepts) {
		boolean found = false;
		ItemStack first = ItemStack.EMPTY;
		int count = 0;
		for (int slot = 0; slot < input.size(); slot++) {
			ItemStack stack = input.getItem(slot);
			if (stack.isEmpty()) continue;
			if (material.test(stack)) {
				if (found) return ItemStack.EMPTY;
				found = true;
				continue;
			}
			if (!accepts.test(stack) || ++count > 8 || count > stack.getMaxStackSize()) return ItemStack.EMPTY;
			if (!first.isEmpty() && !ItemStack.isSameItemSameComponents(first, stack)) return ItemStack.EMPTY;
			first = stack;
		}
		return found && count > 0 ? first.copyWithCount(count) : ItemStack.EMPTY;
	}
}
