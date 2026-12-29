package top.ctnstudio.yearecho.server.firecracker;

import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.Container;
import java.util.function.BooleanSupplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import top.ctnstudio.yearecho.common.gameplay.firecracker.fuse.FuseState;
import top.ctnstudio.yearecho.util.server.firecracker.FuseInventory;
import top.ctnstudio.yearecho.util.server.firecracker.FuseStackUtil;

/** 仅在本次输出调用内记录实际移出的单件。原版和装载器处理器都从同一源漏斗 removeItem。 */
public final class HopperTransfer {
	private static final ThreadLocal<HopperTransfer> ACTIVE = new ThreadLocal<>();
	private final HopperBlockEntity source;
	private ItemStack outgoing = ItemStack.EMPTY;
	private int index;
	private ItemStack remainder = ItemStack.EMPTY;
	private boolean collision;

	private HopperTransfer(HopperBlockEntity source) {
		this.source = source;
	}

	public static boolean eject(ServerLevel level, HopperBlockEntity source, BooleanSupplier action) {
		if (!level.getServer().isSameThread()) return action.getAsBoolean();

		HopperTransfer outer = ACTIVE.get();
		HopperTransfer attempt = new HopperTransfer(source);
		ACTIVE.set(attempt);
		try {
			boolean moved = action.getAsBoolean();
			if (moved) {
				attempt.finish(level);
			}
			return moved;
		} finally {
			if (outer == null) {
				ACTIVE.remove();
			} else {
				ACTIVE.set(outer);
			}
		}
	}

	public static void removed(HopperBlockEntity source, int slot, ItemStack item) {
		HopperTransfer attempt = ACTIVE.get();
		if (attempt == null || attempt.source != source) return;

		// 上一个槽可能被拒收，其临时副本不得归到后续成功的其他物品。
		attempt.outgoing = ItemStack.EMPTY;
		if (item.getCount() != 1) return;

		FuseState fuse = FuseStackUtil.explosiveFuse(item);
		if (fuse == null) return;

		attempt.capture(slot, item, fuse);
	}

	private void capture(int slot, ItemStack item, FuseState fuse) {
		index = slot;
		remainder = source.getItem(slot).copy();
		var level = source.getLevel();
		var pos = source.getBlockPos().relative(source.getBlockState().getValue(HopperBlock.FACING));
		collision = level != null && level.hasChunkAt(pos)
				&& level.getBlockEntity(pos) instanceof Container target && contains(target, fuse);
		if (collision || !remainder.isEmpty()) {
			FuseInventory.write(item, fuse.withNewId());
		}
		outgoing = item.copy();
	}

	private void finish(ServerLevel level) {
		if (outgoing.isEmpty() || !ItemStack.matches(remainder, source.getItem(index))) return;

		// 预置同号时余堆也会与旧目标撞号，且同刻到期只能触发一次。仅在提交后换本次源槽。
		if (collision && !remainder.isEmpty()) {
			FuseState stored = FuseStackUtil.explosiveFuse(remainder);
			if (stored != null) {
				FuseInventory.write(remainder, stored.withNewId());
				source.setItem(index, remainder);
				source.setChanged();
			}
		}
		PyroProgress.containerRoute(level, outgoing);
	}

	private static boolean contains(Container container, FuseState fuse) {
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			FuseState other = FuseStackUtil.explosiveFuse(container.getItem(slot));
			if (other != null && other.id().equals(fuse.id())) return true;
		}
		return false;
	}
}
