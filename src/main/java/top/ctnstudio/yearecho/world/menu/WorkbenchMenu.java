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
import top.ctnstudio.yearecho.common.firework.ShowEditing;
import top.ctnstudio.yearecho.common.firework.WorkbenchOrder;
import top.ctnstudio.yearecho.common.firework.WorkbenchRules;
import top.ctnstudio.yearecho.registry.EnvelopeMenus;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;

public class WorkbenchMenu extends AbstractContainerMenu {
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
		this.position = position.immutable();
		addDataSlot(generation);
		input = new SimpleContainer(1) {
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
				return 1;
			}

			@Override
			public boolean mayPlace(ItemStack stack) {
				return WorkbenchOrder.accepts(stack);
			}
		});
		for (int row = 0; row < 4; row++) {
			for (int column = 0; column < 9; column++) {
				int index = row == 3 ? column : 9 + row * 9 + column;
				addSlot(new Slot(inventory, index, 8 + column * 18, row == 3 ? 211 : 153 + row * 18));
			}
		}
	}

	public int revision() {
		return 31 * ShowEditing.revision(input.getItem(0)) + generation.get();
	}

	@Override
	public boolean stillValid(Player player) {
		if (inventory.player != player || !player.isAlive() || player.isSpectator() || !player.mayBuild()) return false;
		if (!(player.level() instanceof ServerLevel level)) return true;

		return player.distanceToSqr(position.getCenter()) <= 36 && level.hasChunkAt(position)
				&& level.getBlockState(position).is(YearEchoBlocks.FIREWORK_WORKBENCH.get());
	}

	public void claim(ServerPlayer player, int revision, String data, boolean quick) {
		if (player.containerMenu != this || !stillValid(player) || player.isUsingItem() || !getCarried().isEmpty()
				|| input.isEmpty() || revision != revision()) return;

		var rules = WorkbenchRules.current(((ServerLevel) player.level()).getServer().getResourceManager());
		var order = WorkbenchOrder.quote(input.getItem(0), data, rules);
		if (order == null) return;

		ItemStack[] after = order.plan(inventory, player.getAbilities().instabuild, quick);
		if (after == null) return;

		input.removeItemNoUpdate(0);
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
		if (index < 0 || index >= slots.size() || !stillValid(player)) return ItemStack.EMPTY;

		Slot source = getSlot(index);
		ItemStack stack = source.getItem();
		if (stack.isEmpty() || !source.mayPickup(player)) return ItemStack.EMPTY;

		ItemStack before = stack.copy();
		if (index == 0) {
			if (!moveItemStackTo(stack, 1, slots.size(), true)) return ItemStack.EMPTY;
		} else {
			if (!input.isEmpty() || !WorkbenchOrder.accepts(stack)) return ItemStack.EMPTY;

			input.setItem(0, stack.split(1));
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
		super.removed(player);
		if (player instanceof ServerPlayer) {
			clearContainer(player, input);
		}
	}
}
