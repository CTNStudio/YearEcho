package top.ctnstudio.yearecho.gametest;

import net.minecraft.world.inventory.InventoryMenu;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import top.ctnstudio.yearecho.food.KitchenData;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.world.item.festival.RedEnvelopeItem;

final class CreativeSlotChecks {
	private CreativeSlotChecks() {}

	static void verify(GameTestHelper helper, ServerPlayer player) {
		Slot slot = player.inventoryMenu.getSlot(36);
		ItemStack old = slot.getItem();
		player.setGameMode(GameType.CREATIVE);
		try {
			ItemStack raw = new ItemStack(YearEchoItems.RAW_DUMPLING.get());
			KitchenData.pack(raw, List.of(new ItemStack(YearEchoItems.COPPER_COIN.get())));
			KitchenData.mark(raw, player.getUUID());
			ItemStack envelope = RedEnvelopeItem.seal(new ItemStack(YearEchoItems.RED_ENVELOPE.get()), raw, "test");
			helper.assertTrue(RedEnvelopeItem.sealed(envelope), "Missing sealed envelope fixture");
			ItemStack nested = new ItemStack(Items.BARREL);
			nested.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(envelope)));
			ItemStack paper = new ItemStack(YearEchoItems.LANTERN_RIDDLE.get());
			CustomData.update(YearEchoDataComponents.PRIVATE_PAPER.get(), paper, tag -> tag.putString("yearecho_riddle", "test"));
			checkCorrections(helper, player, raw);
			for (ItemStack hidden : List.of(raw, envelope, nested, paper)) {
				slot.set(hidden);
				send(player, 36, ItemStack.EMPTY);
				helper.assertTrue(slot.getItem() == hidden, "Creative clear lost private content");
				send(player, 36, new ItemStack(Items.DIRT));
				helper.assertTrue(slot.getItem() == hidden, "Creative replacement lost private content");
				slot.set(ItemStack.EMPTY);
				send(player, 36, hidden.copy());
				helper.assertTrue(slot.getItem().isEmpty(), "Creative import duplicated private content");
				int before = drops(helper, player);
				send(player, -1, hidden.copy());
				helper.assertTrue(drops(helper, player) == before, "Creative drop duplicated private content");
			}
			send(player, 36, new ItemStack(Items.STONE, 3));
			helper.assertTrue(slot.getItem().is(Items.STONE) && slot.getItem().getCount() == 3, "Ordinary creative slot refused");
		} finally {
			slot.set(old);
			player.setGameMode(GameType.SURVIVAL);
		}
	}

	private static void checkCorrections(GameTestHelper helper, ServerPlayer player, ItemStack hidden) {
		var previous = player.containerMenu;
		int[] replies = {0};
		player.containerMenu = new InventoryMenu(player.getInventory(), true, player) {
			@Override
			public void sendAllDataToRemote() {
				replies[0]++;
			}
		};
		try {
			send(player, 46, hidden.copy());
			send(player, 0, hidden.copy());
			helper.assertTrue(replies[0] == 0, "Ignored creative slot caused a full correction");
			send(player, 36, hidden.copy());
			send(player, -1, hidden.copy());
			helper.assertTrue(replies[0] == 2, "Private writes must correct the active menu once each");
		} finally {
			player.containerMenu = previous;
		}
	}

	private static void send(ServerPlayer player, int slot, ItemStack item) {
		player.connection.handleSetCreativeModeSlot(new ServerboundSetCreativeModeSlotPacket(slot, item));
	}

	private static int drops(GameTestHelper helper, ServerPlayer player) {
		return helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
				player.getBoundingBox().inflate(3)).size();
	}
}
