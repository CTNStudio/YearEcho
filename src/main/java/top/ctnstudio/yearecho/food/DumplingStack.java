package top.ctnstudio.yearecho.food;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.world.item.festival.RawDumplingItem;
import top.ctnstudio.yearecho.world.item.festival.ReunionFoodItem;

/** 单只沿用旧格式。混堆按顺序存单只，数量限定有效前缀，漏斗退回时恢复数量即可。 */
public final class DumplingStack {
	private DumplingStack() {}

	public static boolean supports(ItemStack stack) {
		return stack.getItem() instanceof RawDumplingItem
				|| stack.getItem() instanceof ReunionFoodItem && stack.is(YearEchoItems.DUMPLING.get());
	}

	public static boolean mixed(ItemStack stack) {
		return supports(stack) && KitchenData.grouped(stack);
	}

	/** 异馅堆合并与空槽移动一并接管，拒收时不能回退到只改数量的分支。 */
	public static boolean quickMove(List<Slot> slots, ItemStack stack, int start, int end, boolean reverse) {
		boolean stackable = stack.isStackable();
		int before = stack.getCount();
		for (int i = 0; stackable && i < end - start && !stack.isEmpty(); i++) {
			Slot slot = slots.get(reverse ? end - 1 - i : start + i);
			ItemStack target = slot.getItem();
			if (target.isEmpty() || !target.isStackable() || !slot.mayPlace(stack)) continue;
			if (move(stack, target, slot.getMaxStackSize(target), stack.getCount()) > 0) {
				slot.setChanged();
			}
		}

		// 合并可能改变槽的准入条件，按剩余栈重新查空槽。
		for (int i = 0; i < end - start && !stack.isEmpty(); i++) {
			Slot slot = slots.get(reverse ? end - 1 - i : start + i);
			if (!slot.getItem().isEmpty() || !slot.mayPlace(stack)) continue;
			int amount = Math.min(stack.getCount(), slot.getMaxStackSize(stack));
			if (amount <= 0) continue;
			slot.setByPlayer(stack.split(amount));
			slot.setChanged();
			break;
		}
		return stack.getCount() < before;
	}

	/** 先按原版处理，普通左右拖动可追加同类异馅，创造复制沿用原版。 */
	public static boolean canDistribute(Slot slot, ItemStack stack, boolean ignoreSize, int mode) {
		if (AbstractContainerMenu.canItemQuickReplace(slot, stack, ignoreSize)) return true;
		return canAppend(slot, stack, ignoreSize, mode);
	}

	public static boolean canAppend(Slot slot, ItemStack stack, boolean ignoreSize, int mode) {
		if (slot == null || !ignoreSize || (mode != 0 && mode != 1)) return false;
		ItemStack target = slot.getItem();
		return compatible(stack, target) && target.isStackable()
				&& target.getCount() < Math.min(stack.getMaxStackSize(), slot.getMaxStackSize(stack));
	}

	public static boolean compatible(ItemStack a, ItemStack b) {
		if (a == b || a.isEmpty() || !b.is(a.getItem()) || !supports(a)) return false;
		return KitchenData.sameShell(a, b);
	}

	/** 原版已按最终槽量扣除光标计数，按本轮有效尾段精确组装，不拿内层单只重新判定外壳。 */
	public static ItemStack distributed(ItemStack carried, ItemStack previous, int offset, int count) {
		int end = carried.getCount() - offset;
		int added = count - previous.getCount();
		if (added <= 0 || added > end) throw new IllegalArgumentException("Invalid quick craft allocation");
		if (previous.isEmpty() && !mixed(carried)) return carried.copyWithCount(added);
		List<ItemStack> values = previous.isEmpty() ? new ArrayList<>() : units(previous);
		values.addAll(units(carried).subList(end - added, end));
		ItemStack placed = previous.isEmpty() ? carried.copy() : previous.copy();
		save(placed, values);
		return placed;
	}

	/** 由背包调用方写入数量。此处只移除已取走的单位，保留余栈的原封签。 */
	public static int keepPrefix(ItemStack stack, int count) {
		if (count > 0 && count < stack.getCount() && mixed(stack)) {
			KitchenData.replaceContents(stack, units(stack).subList(0, count));
		}
		return count;
	}

	/** 拆分后实际存储与可见数量一致，保留原封签以便原版漏斗拒收时回滚。 */
	public static void compact(ItemStack stack) {
		if (!stack.isEmpty() && mixed(stack)) {
			KitchenData.replaceContents(stack, units(stack));
		}
	}

	/** 仅用于原版漏斗未移动物品、已恢复原数量的分支。 */
	public static void restoreLast(ItemStack stack, ItemStack rejected) {
		List<ItemStack> restored = units(stack);
		restored.set(restored.size() - 1, rejected.copyWithCount(1));
		KitchenData.replaceContents(stack, restored);
	}

	/** 在服务器读出有效单只。旧版同馅堆按原数量展开。 */
	public static List<ItemStack> units(ItemStack stack) {
		int count = stack.getCount();
		List<ItemStack> result = new ArrayList<>(count);
		if (KitchenData.grouped(stack)) {
			for (ItemStack item : KitchenData.contents(stack)) {
				if (result.size() >= count) break;
				if (item.is(stack.getItem()) && !KitchenData.grouped(item)) {
					result.add(item);
				}
			}
			// 客户端只有占位数据。缺失记录不继承其他单只的馅料。
			while (result.size() < count) {
				result.add(new ItemStack(stack.getItem()));
			}
			return result;
		}
		for (int n = 0; n < count; n++) {
			result.add(stack.copyWithCount(1));
		}
		return result;
	}

	private static void save(ItemStack target, List<ItemStack> units) {
		target.setCount(units.size());
		if (!units.isEmpty()) {
			KitchenData.group(target, units);
		}
	}

	/** 预览与转移均取同一段，不改动来源，也不触发抽签。 */
	public static ItemStack tail(ItemStack source, int amount) {
		int size = Math.min(amount, source.getCount());
		if (size <= 0) return ItemStack.EMPTY;
		if (!KitchenData.grouped(source)) return source.copyWithCount(size);
		List<ItemStack> units = units(source);
		if (size == 1) return units.get(units.size() - 1);
		ItemStack copy = source.copyWithCount(size);
		save(copy, units.subList(units.size() - size, units.size()));
		return copy;
	}

	/** 仅在确定取用后调用。将抽中的单只换到末尾，由调用方按原版流程扣减一次。 */
	public static ItemStack select(ItemStack stack, Player player) {
		if (!KitchenData.grouped(stack)) return stack.copyWithCount(1);
		if (player.level().isClientSide()) return tail(stack, 1);
		List<ItemStack> units = units(stack);
		int last = units.size() - 1;
		if (last > 0) {
			Collections.swap(units, last, player.getRandom().nextInt(units.size()));
			save(stack, units);
		}
		return units.get(last);
	}

	/** 原版已接受交付且接下来只扣数量。保留创造手中整堆，交付独立单只。 */
	public static ItemStack forDelivery(ItemStack stack, Player player, boolean consume) {
		if (!consume) return tail(stack, 1);
		ItemStack selected = select(stack, player);
		keepPrefix(stack, stack.getCount() - 1);
		return selected;
	}

	public static ItemStack take(ItemStack stack, Player player) {
		ItemStack selected = select(stack, player);
		stack.shrink(1);
		compact(stack);
		return selected;
	}

	/** 保留物品名等非厨房数据，仅在可以实际接收时写入。 */
	public static int move(ItemStack source, ItemStack target, int limit, int requested) {
		if (!compatible(source, target)) return 0;
		int room = Math.min(limit, target.getMaxStackSize()) - target.getCount();
		int moved = Math.min(room, Math.min(requested, source.getCount()));
		if (moved <= 0) return 0;
		List<ItemStack> merged = units(target);
		List<ItemStack> from = units(source);
		merged.addAll(from.subList(from.size() - moved, from.size()));
		save(target, merged);
		source.shrink(moved);
		compact(source);
		return moved;
	}

	public static boolean click(ItemStack source, Slot slot, ClickAction action, Player player) {
		ItemStack target = slot.getItem();
		if (!compatible(source, target) || !slot.mayPlace(source) || !slot.mayPickup(player)) return false;
		int requested = action == ClickAction.SECONDARY ? 1 : source.getCount();
		if (move(source, target, slot.getMaxStackSize(target), requested) > 0) {
			slot.setChanged();
		}
		return true;
	}

	/** 背包快捷合成先移动结果，回调时按本次制作标识只标记对应的一只。 */
	public static void markMoved(Inventory inventory, ItemStack crafted, UUID author) {
		String seal = KitchenData.seal(crafted);
		if (seal.isEmpty()) return;
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			ItemStack moved = inventory.getItem(slot);
			if (!moved.is(YearEchoItems.RAW_DUMPLING.get())) continue;
			if (mark(moved, seal, author)) {
				inventory.setChanged();
				return;
			}
		}
	}

	private static boolean mark(ItemStack moved, String seal, UUID author) {
		if (!KitchenData.grouped(moved)) {
			if (!seal.equals(KitchenData.seal(moved))) return false;
			KitchenData.mark(moved, author);
			return true;
		}
		List<ItemStack> items = units(moved);
		for (ItemStack item : items) {
			if (seal.equals(KitchenData.seal(item))) {
				KitchenData.mark(item, author);
				save(moved, items);
				return true;
			}
		}
		return false;
	}
}
