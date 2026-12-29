package top.ctnstudio.yearecho.world.menu;

import java.util.List;
import java.util.ArrayList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import top.ctnstudio.yearecho.world.item.festival.RedEnvelopeItem;
import top.ctnstudio.yearecho.registry.EnvelopeMenus;
import top.ctnstudio.yearecho.registry.YearEchoItems;

public class RedEnvelopeMenu extends AbstractContainerMenu {
	public static final int MAX_WISH = 64;
	public static final int SLOTS = 3;
	private final SimpleContainer gift = new SimpleContainer(SLOTS);
	private final InteractionHand hand;
	private final ItemStack blank;

	public RedEnvelopeMenu(int id, Inventory inventory) {
		this(id, inventory, InteractionHand.MAIN_HAND);
	}

	public RedEnvelopeMenu(int id, Inventory inventory, InteractionHand hand) {
		super(EnvelopeMenus.RED_ENVELOPE.get(), id);
		this.hand = hand;
		blank = inventory.player.getItemInHand(hand);
		for (int index = 0; index < SLOTS; index++) {
			var frame = EnvelopeLayout.gift(index);
			addSlot(new Slot(gift, index, frame.x() + 1, frame.y() + 1) {
				@Override
				public boolean mayPlace(ItemStack stack) {
					return RedEnvelopeItem.accepts(stack);
				}
			});
		}
		for (int row = 0; row < 4; row++) {
			for (int column = 0; column < 9; column++) {
				int slot = row == 3 ? column : 9 + row * 9 + column;
				var frame = EnvelopeLayout.inventory(row, column);
				addSlot(new Slot(inventory, slot, frame.x() + 1, frame.y() + 1));
			}
		}
	}

	@Override
	public boolean stillValid(Player player) {
		return player.isAlive() && !player.isSpectator() && player.getItemInHand(hand) == blank
				&& blank.is(YearEchoItems.RED_ENVELOPE.get()) && !RedEnvelopeItem.sealed(blank);
	}

	public void seal(ServerPlayer player, String wish) {
		if (player.containerMenu != this || !stillValid(player) || wish.length() > MAX_WISH
				|| wish.chars().anyMatch(c -> Character.isISOControl(c) || c == 167)) return;

		List<ItemStack> contents = new ArrayList<>();
		for (int slot = 0; slot < SLOTS; slot++) {
			ItemStack giftStack = gift.getItem(slot);
			if (!giftStack.isEmpty()) {
				contents.add(giftStack.copy());
			}
		}
		ItemStack sealed = RedEnvelopeItem.seal(blank, contents, wish.strip(), player);
		if (sealed.isEmpty()) return;
		gift.clearContent();
		// 即使背包已满，也要让礼物留在手中。
		player.setItemInHand(hand, sealed);
		blank.shrink(1);
		if (!blank.isEmpty()) {
			player.getInventory().placeItemBackInInventory(blank);
		}
		player.closeContainer();
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot source = getSlot(index);
		ItemStack stack = source.getItem();
		if (stack.isEmpty() || stack == blank) {
			return ItemStack.EMPTY;
		}
		ItemStack before = stack.copy();
		if (index < SLOTS) {
			if (!moveItemStackTo(stack, SLOTS, slots.size(), true)) {
				return ItemStack.EMPTY;
			}
		} else {
			if (!RedEnvelopeItem.accepts(stack) || !moveItemStackTo(stack, 0, SLOTS, false)) {
				return ItemStack.EMPTY;
			}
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
			clearContainer(player, gift);
		}
	}
}
