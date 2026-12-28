package top.ctnstudio.yearecho.world.entity;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;

public class PickedItem {
	public static ItemStack from(ItemStack source) {
		if (source.isEmpty()) return ItemStack.EMPTY;

		var result = new ItemStack(source.getItem());
		copy(source, result, DataComponents.CUSTOM_NAME);
		copy(source, result, DataComponents.CUSTOM_MODEL_DATA);
		copy(source, result, DataComponents.DYED_COLOR);
		copy(source, result, DataComponents.BANNER_PATTERNS);
		copy(source, result, DataComponents.FIREWORKS);
		copy(source, result, DataComponents.FIREWORK_EXPLOSION);
		copy(source, result, YearEchoDataComponents.ARTWORK.get());
		copy(source, result, YearEchoDataComponents.FIREWORK_SHOW.get());
		copy(source, result, YearEchoDataComponents.FIREWORK_SALVO_INDEX.get());
		copy(source, result, YearEchoDataComponents.FIRECRACKER_CHAIN_REMAINING.get());
		copy(source, result, YearEchoDataComponents.BIG_RED_FIRECRACKER_REMAINING.get());
		copy(source, result, YearEchoDataComponents.STICKY.get());
		copy(source, result, YearEchoDataComponents.HONEYCOMB_WATERPROOF.get());
		return result;
	}

	private static <T> void copy(ItemStack source, ItemStack result, DataComponentType<T> type) {
		T value = source.get(type);
		if (value != null) {
			result.set(type, value);
		}
	}
}
