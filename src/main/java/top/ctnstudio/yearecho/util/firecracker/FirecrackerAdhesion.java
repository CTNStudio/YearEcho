package top.ctnstudio.yearecho.util.firecracker;

import top.ctnstudio.yearecho.registry.YearEchoItems;
import net.minecraft.world.item.ItemStack;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;

public final class FirecrackerAdhesion {
	public static final String NAME = "item.yearecho.sticky_firecracker";

	private FirecrackerAdhesion() {}

	public static boolean isSticky(ItemStack stack) {
		return stack.is(YearEchoItems.SKY_MONKEY.get()) || Boolean.TRUE.equals(YearEchoDataComponents.STICKY.get(stack));
	}

	public static ItemStack apply(ItemStack stack) {
		if (stack.isEmpty()) return ItemStack.EMPTY;
		ItemStack result = stack.copyWithCount(1);
		YearEchoDataComponents.STICKY.set(result, true);
		return result;
	}
}
