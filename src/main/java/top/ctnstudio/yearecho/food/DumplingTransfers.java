package top.ctnstudio.yearecho.food;

import net.minecraft.world.item.ItemStack;

/** 数量型接口按资源键交付。混堆只对外提供当前尾只，下一只必须重新读取资源键。 */
public final class DumplingTransfers {
	private DumplingTransfers() {}

	public static ItemStack exposed(ItemStack stack) {
		return DumplingStack.mixed(stack) ? DumplingStack.tail(stack, 1) : stack;
	}

	public static boolean append(ItemStack unit, ItemStack target) {
		if (!DumplingStack.compatible(unit, target)) return false;

		return DumplingStack.move(unit, target, target.getMaxStackSize(), 1) == 1;
	}
}
