package top.ctnstudio.yearecho.food;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.jetbrains.annotations.Nullable;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;

public final class KitchenData {
	private static final String GROUP = "yearecho:mixed_dumplings";
	private static final String SEAL = "yearecho:seal";
	private static final String PERSON = "yearecho:diner";
	private static final String PORTIONS = "yearecho:servings";

	private KitchenData() {}

	private static CompoundTag read(ItemStack stack) {
		return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
	}

	private static void edit(ItemStack stack, Consumer<CompoundTag> action) {
		CustomData.update(DataComponents.CUSTOM_DATA, stack, action);
	}

	@Nullable
	public static UUID person(ItemStack stack) {
		String value = stack.get(YearEchoDataComponents.DUMPLING_MAKER.get());
		if (value == null) {
			value = read(stack).getStringOr(PERSON, "");
		}
		if (value.isEmpty()) return null;
		try {
			return UUID.fromString(value);
		} catch (IllegalArgumentException invalid) {
			return null;
		}
	}

	public static void mark(ItemStack stack, UUID person) {
		if (!DumplingStack.supports(stack)) {
			edit(stack, tag -> tag.putString(PERSON, person.toString()));
			return;
		}
		stack.set(YearEchoDataComponents.DUMPLING_MAKER.get(), person.toString());
		edit(stack, tag -> tag.remove(PERSON));
	}

	public static int servings(ItemStack stack, int capacity) {
		int count = read(stack).getIntOr(PORTIONS, 0);
		return count <= 0 ? capacity : Math.min(count, capacity);
	}

	public static void portions(ItemStack stack, int count) {
		edit(stack, tag -> tag.putInt(PORTIONS, count));
	}

	public static List<ItemStack> contents(ItemStack stack) {
		return stack.getOrDefault(YearEchoDataComponents.DUMPLING_CONTENTS.get(), KitchenContents.EMPTY).copies().stream()
				.limit(64).filter(item -> !item.isEmpty()).map(item -> item.copyWithCount(1)).toList();
	}

	public static String seal(ItemStack stack) {
		return read(stack).getStringOr(SEAL, "");
	}

	public static void pack(ItemStack stack, List<ItemStack> items) {
		edit(stack, tag -> tag.putString(SEAL, UUID.randomUUID().toString()));
		replaceContents(stack, items);
	}

	static void replaceContents(ItemStack stack, List<ItemStack> items) {
		stack.set(YearEchoDataComponents.DUMPLING_CONTENTS.get(), new KitchenContents(items.stream().map(item -> item.copyWithCount(1)).toList()));
	}

	static boolean grouped(ItemStack stack) {
		return read(stack).getBooleanOr(GROUP, false);
	}

	static void group(ItemStack stack, List<ItemStack> units) {
		stack.remove(YearEchoDataComponents.DUMPLING_MAKER.get());
		edit(stack, tag -> {
			tag.remove(PERSON);
			tag.putBoolean(GROUP, true);
		});
		// 重组沿用外壳的封签，只有首次包制才分配随机标识。
		replaceContents(stack, units);
	}

	static boolean sameShell(ItemStack a, ItemStack b) {
		return ItemStack.isSameItemSameComponents(shell(a), shell(b));
	}

	private static ItemStack shell(ItemStack item) {
		ItemStack copy = item.copyWithCount(1);
		edit(copy, tag -> {
			tag.remove(PERSON);
			tag.remove(GROUP);
			tag.remove(SEAL);

		});
		copy.remove(YearEchoDataComponents.DUMPLING_MAKER.get());
		copy.remove(YearEchoDataComponents.DUMPLING_CONTENTS.get());
		return copy;
	}
}
