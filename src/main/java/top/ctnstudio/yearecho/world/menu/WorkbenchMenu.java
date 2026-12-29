package top.ctnstudio.yearecho.world.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import top.ctnstudio.yearecho.common.firework.ShowEditing;
import top.ctnstudio.yearecho.common.firework.WorkbenchOrder;
import top.ctnstudio.yearecho.common.firework.WorkbenchRules;
import top.ctnstudio.yearecho.common.firework.WorkshopSupply;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.registry.EnvelopeMenus;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;

import java.util.concurrent.atomic.AtomicInteger;

public class WorkbenchMenu extends AbstractContainerMenu {
	// Vanilla reuses menu ids after 100 opens. Give each server menu its own synced revision prefix.
	private static final AtomicInteger NEXT_SESSION = new AtomicInteger();
	private final DataSlot session = DataSlot.standalone();
	private final Level openedIn;
	private boolean closed;
	private final SimpleContainer input;
	private final DataSlot generation = DataSlot.standalone();
	private final BlockPos position;
	private final Inventory inventory;

	public WorkbenchMenu(int id, Inventory inventory) {
		this(id, inventory, BlockPos.ZERO);
	}

	public WorkbenchMenu(int id, Inventory inventory, BlockPos position) {
		super(EnvelopeMenus.WORKBENCH.get(), id);
		this.inventory = inventory;
		this.openedIn = inventory.player.level();
		if (inventory.player instanceof ServerPlayer) {
			session.set(1 + Math.floorMod(NEXT_SESSION.getAndIncrement(), 32767));
		}
		addDataSlot(session);
		this.position = position.immutable();
		addDataSlot(generation);
		input = new SimpleContainer(2) {
			@Override
			public void setChanged() {
				super.setChanged();
				if (inventory.player instanceof ServerPlayer) {
					generation.set((generation.get() + 1) & 32767);
				}
			}
		};
		addSlot(new Slot(input, 0, 204, 208) {
			@Override
			public int getMaxStackSize() {
				return 64;
			}

			@Override
			public boolean mayPlace(ItemStack stack) {
				return WorkbenchOrder.accepts(stack);
			}
		});
		addSlot(new Slot(input, 1, 177, 208) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return stack.is(YearEchoItems.FIREWORK_BLUEPRINT.get());
			}
		});
		for (int row = 0; row < 4; row++) {
			for (int column = 0; column < 9; column++) {
				int index = row == 3 ? column : 9 + row * 9 + column;
				addSlot(new Slot(inventory, index, 8 + column * 18, row == 3 ? 211 : 153 + row * 18));
			}
		}
	}

	public ItemStack blueprint() {
		return input.getItem(1);
	}

	public int revision() {
		int contents = 31 * ShowEditing.revision(input.getItem(0)) + 37 * ShowEditing.revision(blueprint());
		return contents + (session.get() << 16) + generation.get();
	}

	@Override
	public boolean stillValid(Player player) {
		if (closed || inventory.player != player || player.level() != openedIn) return false;
		if (!player.isAlive() || player.isSpectator() || !player.mayBuild()) return false;
		if (!(player.level() instanceof ServerLevel level)) return true;

		return player.distanceToSqr(position.getCenter()) <= 36 && level.hasChunkAt(position)
				&& level.getBlockState(position).is(YearEchoBlocks.FIREWORK_WORKBENCH.get());
	}

	public void claim(ServerPlayer player, int revision, String data, boolean quick) {
		if (player.containerMenu != this || !stillValid(player) || player.isUsingItem() || !getCarried().isEmpty()
				|| revision != revision()) return;

		var rules = WorkbenchRules.current(((ServerLevel) player.level()).getServer().getResourceManager());
		boolean saving = data.startsWith("save:");
		var order = saving ? WorkshopSupply.save(player, blueprint(), input.getItem(0), data)
				: WorkshopSupply.quote(inventory, input.getItem(0), data, rules);
		if (order == null) return;

		if (!saving) {
			var original = input.getItem(0);
			if (original.isEmpty() && data.startsWith("make:")) {
				String[] fields = data.split(":", 4);
				original = WorkshopSupply.product(inventory, Integer.parseInt(fields[1]), Integer.parseInt(fields[2]));
			}
			WorkshopSupply.credit(player, order.result(), blueprint(), original);
		}
		ItemStack[] after = order.plan(inventory, player.getAbilities().instabuild, quick);
		if (after == null) return;

		if (!saving) {
			input.removeItemNoUpdate(0);
		}
		input.setChanged();
		for (int slot = 0; slot < after.length; slot++) {
			if (!ItemStack.matches(inventory.getItem(slot), after[slot])) {
				inventory.setItem(slot, after[slot]);
			}
		}
		if (!quick) {
			setCarried(order.result());
		}
		inventory.setChanged();
		broadcastChanges();
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		if (player.containerMenu != this || index < 0 || index >= slots.size() || !stillValid(player)) return ItemStack.EMPTY;

		Slot source = getSlot(index);
		ItemStack stack = source.getItem();
		if (stack.isEmpty() || !source.mayPickup(player)) return ItemStack.EMPTY;

		ItemStack before = stack.copy();
		if (index < 2) {
			if (!moveItemStackTo(stack, 2, slots.size(), true)) return ItemStack.EMPTY;
		} else {
			int target = stack.is(YearEchoItems.FIREWORK_BLUEPRINT.get()) ? 1 : 0;
			if (!input.getItem(target).isEmpty() || !getSlot(target).mayPlace(stack)) return ItemStack.EMPTY;

			input.setItem(target, stack.split(stack.getCount()));
		}
		if (stack.isEmpty()) {
			source.set(ItemStack.EMPTY);
		} else {
			source.setChanged();
		}
		source.onTake(player, stack);
		return before;
	}

	@Override
	public void removed(Player player) {
		if (closed || inventory.player != player) return;
		closed = true;
		super.removed(player);
		if (player instanceof ServerPlayer) {
			clearContainer(player, input);
		}
	}
}
