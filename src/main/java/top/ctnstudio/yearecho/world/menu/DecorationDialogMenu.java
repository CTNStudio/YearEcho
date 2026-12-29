package top.ctnstudio.yearecho.world.menu;

import java.util.function.BooleanSupplier;
import java.util.function.IntPredicate;
import java.util.function.Predicate;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import top.ctnstudio.yearecho.registry.EnvelopeMenus;

/** 客户端只获得可展示的文字，服务端持有对应物品或方块的校验和操作。 */
public class DecorationDialogMenu extends AbstractContainerMenu {
	private final BooleanSupplier valid;
	private final IntPredicate select;
	private final Predicate<String> write;
	private final DataSlot failed = DataSlot.standalone();
	private boolean closed;

	public DecorationDialogMenu(int id, Inventory inventory) {
		this(id, () -> true, choice -> false, text -> false);
	}

	private DecorationDialogMenu(int id, BooleanSupplier valid, IntPredicate select, Predicate<String> write) {
		super(EnvelopeMenus.DECORATION_DIALOG.get(), id);
		this.valid = valid;
		this.select = select;
		this.write = write;
		addDataSlot(failed);
	}

	public static void open(ServerPlayer player, String mode, BooleanSupplier valid, IntPredicate select, String... fields) {
		// 题目和贺词已拒绝控制字符。旧存档文本也不能影响字段边界。
		StringBuilder title = new StringBuilder(mode);
		for (String field : fields) {
			title.append('\n').append(field.replace('\n', ' '));
		}
		player.openMenu(new SimpleMenuProvider((id, inventory, owner) ->
				new DecorationDialogMenu(id, valid, select, text -> false), Component.literal(title.toString())));
	}

	public static void edit(ServerPlayer player, BooleanSupplier valid, Predicate<String> write) {
		player.openMenu(new SimpleMenuProvider((id, inventory, owner) ->
				new DecorationDialogMenu(id, valid, choice -> false, write), Component.literal("write")));
	}

	public static void submit(Player player, int menuId, String text) {
		if (player instanceof ServerPlayer server && server.containerMenu instanceof DecorationDialogMenu menu
				&& menu.containerId == menuId && menu.stillValid(server)) {
			menu.finish(server, menu.write.test(text));
		}
	}

	@Override
	public boolean clickMenuButton(Player player, int choice) {
		if (!(player instanceof ServerPlayer server) || player.containerMenu != this || !stillValid(player)) return false;
		finish(server, select.test(choice));
		return true;
	}

	private void finish(ServerPlayer player, boolean success) {
		if (success) {
			closed = true;
			player.closeContainer();
		} else {
			failed.set(1);
		}
	}

	public boolean failed() {
		return failed.get() != 0;
	}

	@Override
	public boolean stillValid(Player player) {
		if (closed) return false;
		if (!player.isAlive() || player.isRemoved() || player.isSpectator()
				|| player instanceof ServerPlayer server && server.hasDisconnected() || !valid.getAsBoolean()) {
			closed = true;
		}
		return !closed;
	}

	@Override
	public void removed(Player player) {
		closed = true;
		super.removed(player);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		return ItemStack.EMPTY;
	}
}
