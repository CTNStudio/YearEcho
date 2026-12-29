package top.ctnstudio.yearecho.common.firework;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import top.ctnstudio.yearecho.api.firework.FireworkProgram;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** 成品只由原物的副本生成。输入、背包和鼠标在预检结束前均不改变。 */
public record WorkbenchOrder(ItemStack result, Map<Item, Integer> price, ItemStack surplus) {
	public WorkbenchOrder(ItemStack result, Map<Item, Integer> price) {
		this(result, price, ItemStack.EMPTY);
	}

	private static WorkbenchOrder scaled(ItemStack result, Map<Item, Integer> price) {
		Map<Item, Integer> bill = new LinkedHashMap<>();
		price.forEach((item, count) -> bill.put(item, count * result.getCount()));
		return new WorkbenchOrder(result, bill);
	}

	public static boolean accepts(ItemStack stack) {
		return !stack.isEmpty() && !stack.has(YearEchoDataComponents.FUSE)
				&& (ShowItems.count(stack) > 0 || CrackerProgram.capacity(stack) > 0);
	}

	public static FireworkProgram original(ItemStack input) {
		int capacity = ShowItems.count(input);
		var program = FireworkProgram.decode(ShowItems.data(input));
		if (program != null && program.shots().size() == capacity) return program;

		int fuse = capacity == 8 ? 20 : capacity == 1 ? 10 : 16;
		return new FireworkProgram(fuse, FireworkProgram.DEFAULT_INTERVAL, Collections.nCopies(capacity, ShowItems.initial(input)));
	}

	public static @Nullable WorkbenchOrder quote(ItemStack input, String encoded, WorkbenchRules rules) {
		if (!accepts(input) || input.getCount() > input.getMaxStackSize() || ShowItems.isSpentTube(input) || encoded.length() > FireworkProgram.MAX_LENGTH) return null;

		ItemStack result = input.copy();
		if (ShowItems.count(input) == 0) {
			var next = CrackerProgram.decode(input, encoded);
			if (next == null) return null;

			var cost = CrackerProgram.original(input).compare(input, next);
			if (cost == null) return null;

			ShowItems.write(result, next.encode());
			return scaled(result, rules.price(cost));
		}
		var program = FireworkProgram.decode(encoded);
		if (program == null || program.shots().size() != ShowItems.count(input)) return null;

		if (ShowItems.count(input) == 6) {
			program = new FireworkProgram(16, 20, program.shots());
		}
		var before = original(input);
		for (var shot : program.shots()) {
			if (shot.stars().entries().isEmpty()) continue;
			if (ShowItems.count(input) != 6 || before.shots().stream().noneMatch(old -> old.stars().equals(shot.stars()))) {
				return null;
			}
		}
		var cost = WorkbenchCost.compare(before, program);
		ShowItems.apply(result, program);
		return scaled(result, rules.price(cost));
	}

	static boolean usable(ItemStack stack, Item item) {
		return stack.is(item) && !stack.has(YearEchoDataComponents.FUSE.get());
	}

	public int owned(Inventory inventory, Item item) {
		int total = 0;
		for (int slot = 0; slot < 36; slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (usable(stack, item)) {
				total += stack.getCount();
			}
		}
		return total;
	}

	public @Nullable ItemStack[] plan(Inventory inventory, boolean creative, boolean quick) {
		ItemStack[] after = new ItemStack[36];
		for (int slot = 0; slot < after.length; slot++) {
			after[slot] = inventory.getItem(slot).copy();
		}
		if (!creative) {
			for (var entry : price.entrySet()) {
				if (!consume(after, entry.getKey(), entry.getValue())) return null;
			}
		}
		if (!creative && !surplus.isEmpty() && !insert(after, surplus)) return null;
		if (quick && !insert(after, result)) return null;

		return after;
	}

	private boolean consume(ItemStack[] after, Item item, int remaining) {
		for (ItemStack stack : after) {
			if (!usable(stack, item)) continue;

			int amount = Math.min(remaining, stack.getCount());
			stack.shrink(amount);
			remaining -= amount;
			if (remaining == 0) return true;
		}
		return false;
	}

	private boolean insert(ItemStack[] after, ItemStack output) {
		ItemStack result = output.copy();
		int empty = -1;
		for (int index = 0; index < after.length; index++) {
			ItemStack stack = after[index];
			if (stack.isEmpty() && empty == -1) {
				empty = index;
			}
			if (ItemStack.isSameItemSameComponents(stack, result) && stack.getCount() < stack.getMaxStackSize()) {
				int added = Math.min(result.getCount(), stack.getMaxStackSize() - stack.getCount());
				stack.grow(added);
				result.shrink(added);
				if (result.isEmpty()) return true;
			}
		}
		if (empty == -1) return false;

		after[empty] = result;
		return true;
	}
}
