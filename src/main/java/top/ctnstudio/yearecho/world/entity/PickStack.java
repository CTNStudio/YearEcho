package top.ctnstudio.yearecho.world.entity;

import net.minecraft.world.item.ItemStack;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents.StackTag;

import static top.ctnstudio.yearecho.registry.YearEchoDataComponents.*;

public class PickStack {
	public static ItemStack appearance(ItemStack source) {
		if (source.isEmpty()) return ItemStack.EMPTY;

		var result = new ItemStack(source.getItem());
		copy(source, result, SHOW);
		copy(source, result, FIREWORKS);
		copy(source, result, STICKY);
		copy(source, result, HONEYCOMB_WATERPROOF);
		if (source.hasCustomHoverName()) {
			result.setHoverName(source.getHoverName());
		}
		return result;
	}

	private static <T> void copy(ItemStack source, ItemStack result, StackTag<T> tag) {
		var value = tag.get(source);
		if (value != null) {
			tag.set(result, value);
		}
	}
}
