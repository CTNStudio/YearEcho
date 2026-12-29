package top.ctnstudio.yearecho.food;

import java.util.List;
import net.minecraft.world.item.ItemStack;

/** 内容按原版栈值和顺序比较。组件可由外层物品共享，但不暴露内部可变的栈。 */
public final class KitchenContents {
	public static final KitchenContents EMPTY = new KitchenContents(List.of());

	private final List<ItemStack> items;
	private final int hash;

	public KitchenContents(List<ItemStack> source) {
		items = source.stream().map(ItemStack::copy).toList();
		hash = ItemStack.hashStackList(items);
	}

	public List<ItemStack> copies() {
		return items.stream().map(ItemStack::copy).toList();
	}

	@Override
	public boolean equals(Object other) {
		return this == other || other instanceof KitchenContents value && ItemStack.listMatches(items, value.items);
	}

	@Override
	public int hashCode() {
		return hash;
	}
}
