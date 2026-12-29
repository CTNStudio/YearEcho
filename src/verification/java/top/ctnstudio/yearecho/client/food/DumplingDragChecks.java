package top.ctnstudio.yearecho.client.food;

import top.ctnstudio.yearecho.food.KitchenContents;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.HashedPatchMap;
import net.minecraft.network.HashedStack;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerSynchronizer;
import net.minecraft.world.inventory.RemoteSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;
import top.ctnstudio.yearecho.food.DumplingStack;
import top.ctnstudio.yearecho.food.KitchenData;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.registry.YearEchoItems;

/** 在已进世界的客户端渲染线程调用。只操作临时箱子前排，截获发包入口，不打开界面。 */
public final class DumplingDragChecks extends AbstractContainerScreen<ChestMenu> {
	private final List<Integer> packets = new ArrayList<>();
	private final int button;

	private DumplingDragChecks(Inventory inventory, int button) {
		super(ChestMenu.oneRow(0, inventory), inventory, Component.empty());
		this.button = button;
		init(320, 240);
	}

	/** 验证左右键选格、预览剔除、提交序列和取消，不向真实菜单发送点击。 */
	public static void run(GuiGraphicsExtractor graphics) {
		Minecraft client = Minecraft.getInstance();
		if (client.options.touchscreen().get()) {
			throw new IllegalStateException("Mouse quick craft requires a non-touchscreen client");
		}
		Inventory inventory = Objects.requireNonNull(client.player).getInventory();
		new DumplingDragChecks(inventory, 0).checkDumplings(graphics, YearEchoItems.RAW_DUMPLING.get(), false);
		new DumplingDragChecks(inventory, 1).checkDumplings(graphics, YearEchoItems.DUMPLING.get(), false);
		new DumplingDragChecks(inventory, 0).checkDumplings(graphics, YearEchoItems.DUMPLING.get(), true);
		new DumplingDragChecks(inventory, 0).checkOrdinary(graphics);
	}

	private static ItemStack masked(Item item, Item filling) {
		ItemStack stack = new ItemStack(item);
		KitchenData.mark(stack, UUID.randomUUID());
		KitchenData.pack(stack, List.of(new ItemStack(filling)));
		stack.set(YearEchoDataComponents.DUMPLING_CONTENTS.get(), KitchenContents.EMPTY);
		return stack;
	}

	private void checkDumplings(GuiGraphicsExtractor graphics, Item item, boolean cancel) {
		ItemStack cursor = masked(item, Items.CARROT).copyWithCount(8);
		ItemStack other = masked(item, Items.APPLE);
		int limit = other.getMaxStackSize();
		menu.setCarried(cursor.copy());
		menu.getSlot(0).set(other.copyWithCount(limit / 2));
		menu.getSlot(2).set(other.copyWithCount(limit));
		menu.getSlot(3).set(new ItemStack(item == YearEchoItems.DUMPLING.get()
				? YearEchoItems.RAW_DUMPLING.get() : YearEchoItems.DUMPLING.get()));
		menu.getSlot(4).set(other.copyWithCount(limit - 1));
		menu.getSlot(5).set(other.copy());
		KitchenData.portions(menu.getSlot(5).getItem(), 1);
		if (AbstractContainerMenu.canItemQuickReplace(menu.getSlot(0), cursor, true)) {
			throw new AssertionError("Masked fillings unexpectedly matched outside quick craft");
		}
		drag();
		checkSelection(0, 1, 4);
		preview(graphics);
		checkSelection(0, 1, 4);
		menu.getSlot(4).set(other.copyWithCount(limit));
		preview(graphics);
		checkSelection(0, 1);
		release(cancel ? 1 : button);
		if (cancel) {
			if (!packets.isEmpty() || !quickCraftSlots.isEmpty() || isQuickCrafting) {
				throw new AssertionError("Cancelled drag retained slots or sent a click");
			}
		} else {
			checkPackets();
		}
		if (!ItemStack.matches(cursor, menu.getCarried())
				|| !ItemStack.matches(other.copyWithCount(limit / 2), menu.getSlot(0).getItem())) {
			throw new AssertionError("Client drag mutated cursor or target before server processing");
		}
	}

	private void checkOrdinary(GuiGraphicsExtractor graphics) {
		menu.setCarried(new ItemStack(Items.APPLE, 8));
		menu.getSlot(0).set(new ItemStack(Items.APPLE));
		menu.getSlot(2).set(new ItemStack(Items.CARROT));
		menu.getSlot(3).set(new ItemStack(Items.APPLE));
		KitchenData.portions(menu.getSlot(3).getItem(), 1);
		drag();
		checkSelection(0, 1, 4, 5);
		preview(graphics);
		checkSelection(0, 1, 4, 5);
		release(1);
		if (!packets.isEmpty()) throw new AssertionError("Cancelled ordinary drag sent a click");
	}

	private void checkSelection(Integer... expected) {
		Set<Integer> indices = Set.of(expected);
		if (quickCraftSlots.size() != expected.length
				|| !quickCraftSlots.stream().allMatch(slot -> indices.contains(slot.index))) {
			throw new AssertionError("Unexpected quick craft selection " + quickCraftSlots);
		}
	}

	private void checkPackets() {
		if (packets.size() != 4 || packets.get(0) != -999 || packets.get(3) != -999
				|| !packets.subList(1, 3).containsAll(List.of(0, 1))) {
			throw new AssertionError("Unexpected quick craft submission " + packets);
		}
	}

	@Override
	protected void slotClicked(@Nullable Slot slot, int index, int mask, ContainerInput type) {
		int header = slot == null ? (packets.isEmpty() ? 0 : 2) : 1;
		if (type != ContainerInput.QUICK_CRAFT || mask != AbstractContainerMenu.getQuickcraftMask(header, button)) {
			throw new AssertionError("Unexpected click or quick craft phase");
		}
		packets.add(index);
	}

	private MouseButtonEvent event(int index, int key) {
		Slot slot = menu.getSlot(index);
		return new MouseButtonEvent(leftPos + slot.x + 8, topPos + slot.y + 8, new MouseButtonInfo(key, 0));
	}

	private void drag() {
		mouseClicked(event(0, button), false);
		for (int i = 0; i < 6; i++) {
			mouseDragged(event(i, button), 1, 0);
		}
	}

	private void release(int key) {
		mouseReleased(event(1, key));
	}

	private void preview(GuiGraphicsExtractor graphics) {
		extractSlots(graphics, -1, -1);
	}

	/** 在联机客户端线程用两份临时菜单重放预测与回执，不发送网络包或操作实际槽。 */
	public static void checkCursorReplies() {
		Minecraft client = Minecraft.getInstance();
		Player player = Objects.requireNonNull(client.player);
		HashedPatchMap.HashGenerator hash = Objects.requireNonNull(client.getConnection()).decoratedHashOpsGenenerator();
		new Replies(player, hash).drag(false, 0, Timing.SAME_FRAME);
		new Replies(player, hash).drag(true, 0, Timing.SAME_FRAME);
		new Replies(player, hash).drag(true, 0, Timing.AFTER_PICKUP);
		new Replies(player, hash).drag(true, 0, Timing.EACH_PHASE);
		new Replies(player, hash).drag(true, 1, Timing.AFTER_PICKUP);
	}

	private enum Timing {
		SAME_FRAME, AFTER_PICKUP, EACH_PHASE
	}

	// 26 的槽回执增加状态号，光标回执不增加。延迟交付可区分客户端预测与旧光标回写。
	private static final class Replies implements ContainerSynchronizer {
		private final Player player;
		private final HashedPatchMap.HashGenerator hash;
		private final ChestMenu predicted;
		private final ChestMenu authoritative;
		private final List<Runnable> pending = new ArrayList<>();

		private Replies(Player player, HashedPatchMap.HashGenerator hash) {
			this.player = player;
			this.hash = hash;
			predicted = ChestMenu.oneRow(1, player.getInventory());
			authoritative = ChestMenu.oneRow(1, player.getInventory());
		}

		private void drag(boolean mixed, int mode, Timing timing) {
			prepare(mixed);
			click(2, 0, ContainerInput.PICKUP);
			if (timing != Timing.SAME_FRAME) {
				deliver();
			}
			if (predicted.getCarried().getCount() != 4) throw new AssertionError("Pickup failed");
			for (int phase = 0; phase < 4; phase++) {
				int header = phase == 0 ? 0 : phase == 3 ? 2 : 1;
				click(header == 1 ? phase - 1 : -999, AbstractContainerMenu.getQuickcraftMask(header, mode),
						ContainerInput.QUICK_CRAFT);
				if (timing == Timing.EACH_PHASE) {
					deliver();
				}
			}
			verifyDistribution(mode, timing);
		}

		private void prepare(boolean mixed) {
			ItemStack target = new ItemStack(Items.STONE);
			ItemStack source = new ItemStack(Items.STONE, 4);
			if (mixed) {
				target = filled(Items.CARROT);
				source = target.copy();
				DumplingStack.move(filled(YearEchoItems.COPPER_COIN.get()), source, 4, 1);
				DumplingStack.move(source.copy(), source, 4, 2);
			}
			authoritative.getSlot(0).set(target);
			authoritative.getSlot(2).set(source);
			authoritative.setSynchronizer(this);
		}

		private void verifyDistribution(int mode, Timing timing) {
			int left = mode == 0 ? 0 : 2;
			if (predicted.getCarried().getCount() != left) throw new AssertionError("Wrong local prediction");
			deliver();
			if (authoritative.getCarried().getCount() != left || predicted.getCarried().getCount() != left) {
				throw new AssertionError("Earlier cursor reply replaced the final drag result: " + timing);
			}
			int added = mode == 0 ? 2 : 1;
			for (ChestMenu menu : List.of(predicted, authoritative)) {
				if (menu.getSlot(0).getItem().getCount() != added + 1 || menu.getSlot(1).getItem().getCount() != added
						|| menu.getSlot(2).hasItem()) throw new AssertionError("Wrong distribution after replies");
			}
			if (predicted.getStateId() != authoritative.getStateId()) throw new AssertionError("State id diverged");
		}

		private static ItemStack filled(Item item) {
			ItemStack raw = new ItemStack(YearEchoItems.RAW_DUMPLING.get());
			KitchenData.mark(raw, UUID.randomUUID());
			KitchenData.pack(raw, List.of(new ItemStack(item)));
			return raw;
		}

		private static ItemStack visible(ItemStack stack) {
			ItemStack copy = stack.copy();
			if (copy.has(YearEchoDataComponents.DUMPLING_CONTENTS.get())) {
				copy.set(YearEchoDataComponents.DUMPLING_CONTENTS.get(), KitchenContents.EMPTY);
			}
			return copy;
		}

		private void click(int slot, int button, ContainerInput type) {
			if (predicted.getStateId() != authoritative.getStateId()) throw new AssertionError("Unexpected full resync path");
			List<ItemStack> before = predicted.slots.subList(0, 3).stream().map(s -> s.getItem().copy()).toList();
			predicted.clicked(slot, button, type, player);
			authoritative.suppressRemoteUpdates();
			try {
				authoritative.clicked(slot, button, type, player);
				for (int i = 0; i < before.size(); i++) {
					ItemStack current = predicted.getSlot(i).getItem();
					if (!ItemStack.matches(before.get(i), current)) {
						authoritative.setRemoteSlotUnsafe(i, HashedStack.create(current, hash));
					}
				}
				authoritative.setRemoteCarried(HashedStack.create(predicted.getCarried(), hash));
			} finally {
				authoritative.resumeRemoteUpdates();
			}
			authoritative.broadcastChanges();
		}

		private void deliver() {
			pending.forEach(Runnable::run);
			pending.clear();
		}

		@Override
		public RemoteSlot createSlot() {
			return new RemoteSlot.Synchronized(hash);
		}

		@Override
		public void sendInitialData(AbstractContainerMenu menu, List<ItemStack> items, ItemStack carried, int[] data) {
			if (menu.getStateId() != 0) throw new AssertionError("Unexpected full menu refresh");
			int state = menu.incrementStateId();
			for (int i = 0; i < 3; i++) {
				predicted.setItem(i, state, visible(items.get(i)));
			}
			predicted.setCarried(visible(carried));
		}

		@Override
		public void sendSlotChange(AbstractContainerMenu menu, int slot, ItemStack item) {
			if (slot < 0 || slot > 2) throw new AssertionError("Unexpected player inventory update");
			int state = menu.incrementStateId();
			pending.add(() -> predicted.setItem(slot, state, visible(item)));
		}

		@Override
		public void sendCarriedChange(AbstractContainerMenu menu, ItemStack item) {
			pending.add(() -> predicted.setCarried(visible(item)));
		}

		@Override
		public void sendDataChange(AbstractContainerMenu menu, int id, int value) {
			throw new AssertionError("Unexpected chest data");
		}
	}
}
