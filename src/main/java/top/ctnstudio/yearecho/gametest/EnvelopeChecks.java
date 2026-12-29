package top.ctnstudio.yearecho.gametest;

import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.component.ItemContainerContents;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import top.ctnstudio.yearecho.food.KitchenData;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.world.item.festival.RedEnvelopeItem;
import top.ctnstudio.yearecho.world.menu.DecorationDialogMenu;
import top.ctnstudio.yearecho.world.menu.EnvelopeLayout;
import top.ctnstudio.yearecho.world.menu.RedEnvelopeMenu;

class EnvelopeChecks {
	static void verify(GameTestHelper helper, ServerPlayer sender, ServerPlayer recipient) {
		BlockPos origin = helper.absolutePos(new BlockPos(0, 30, 0));
		sender.setPos(origin.getCenter());
		recipient.setPos(origin.east().getCenter());
		checkLayout(helper, recipient);
		ItemStack gift = roundTrip(helper, sender, recipient);
		sender.setItemInHand(InteractionHand.MAIN_HAND, gift);
		declineAndInvalidate(helper, sender, recipient, gift);
		acceptAndUnwrap(helper, sender, recipient, gift);
	}

	private static void checkLayout(GameTestHelper helper, ServerPlayer player) {
		var clicks = new EnvelopeLayout.SealClicks();
		helper.assertTrue(!clicks.press(0, true) && !clicks.press(250, true), "Slow presses sealed a gift");
		clicks.cancel();
		helper.assertTrue(!clicks.press(300, true) && !clicks.press(320, false) && !clicks.press(330, true),
				"Canceled or ineligible click armed the seal");
		helper.assertTrue(clicks.press(579, true) && !clicks.press(580, true) && !clicks.press(581, true),
				"Double-click must send only once");
		helper.assertTrue(!new EnvelopeLayout.SealClicks().press(582, true), "Reopened screen inherited a click");
		checkBounds(helper, EnvelopeLayout.WISH, 45, 96, 84, 31);
		helper.assertTrue(!EnvelopeLayout.WISH.contains(87, 84) && EnvelopeLayout.WISH.contains(87, 111)
				&& EnvelopeLayout.WISH.contains(128, 126), "Wish editor hit area shifted");
		checkBounds(helper, EnvelopeLayout.SEAL, 148, 108, 18, 18);
		checkBounds(helper, EnvelopeLayout.OPEN, 44, 34, 14, 14);

		ItemStack blank = new ItemStack(YearEchoItems.RED_ENVELOPE.get());
		player.setItemInHand(InteractionHand.MAIN_HAND, blank);
		RedEnvelopeMenu menu = new RedEnvelopeMenu(7, player.getInventory(), InteractionHand.MAIN_HAND);
		player.containerMenu = menu;
		for (int index = 0; index < 39; index++) {
			var slot = menu.getSlot(index);
			int row = (index - 3) / 9;
			int x = index < 3 ? 61 + index * 18 : 8 + (index - 3) % 9 * 18;
			int y = index < 3 ? 58 : row == 3 ? 194 : 136 + row * 18;
			helper.assertTrue(slot.x == x && slot.y == y, "Envelope slot offset " + index);
		}
		player.getInventory().setItem(9, new ItemStack(Items.BOOK));
		player.getInventory().setItem(8, ItemStack.EMPTY);
		helper.assertTrue(menu.quickMoveStack(player, 3).is(Items.BOOK) && menu.getSlot(0).getItem().is(Items.BOOK)
				&& player.getInventory().getItem(9).isEmpty(), "Inventory to gift transfer");
		helper.assertTrue(menu.quickMoveStack(player, 0).is(Items.BOOK) && menu.getSlot(38).getItem().is(Items.BOOK)
				&& player.getInventory().getItem(8).is(Items.BOOK), "Gift to hotbar transfer");
		helper.assertTrue(menu.quickMoveStack(player, 38).is(Items.BOOK), "Hotbar to gift transfer");
		menu.seal(player, "");
		ItemStack packed = player.getMainHandItem();
		menu.seal(player, "late");
		helper.assertTrue(blank.isEmpty() && player.getMainHandItem() == packed && RedEnvelopeItem.gift(packed).is(Items.BOOK)
				&& player.getInventory().countItem(Items.BOOK) == 0 && !DecorationChecks.done(player, 41),
				"Repeated seal changed contents or awarded opening");
		helper.assertTrue(DecorationPrivacyChecks.privateData(DecorationPrivacyChecks.reload(helper, packed))
				.getStringOr("yearecho_wish", "").isEmpty(), "Reload restored a cleared wish");
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
	}

	private static void checkBounds(GameTestHelper helper, EnvelopeLayout.Box box, int x, int y, int w, int h) {
		helper.assertTrue(box.contains(x, y) && box.contains(x + w - 0.01, y + h - 0.01)
				&& !box.contains(x - 0.01, y) && !box.contains(x, y - 0.01)
				&& !box.contains(x + w, y) && !box.contains(x, y + h), "Incorrect envelope hit area");
	}

	private static ItemStack roundTrip(GameTestHelper helper, ServerPlayer sender, ServerPlayer recipient) {
		ItemStack dumpling = new ItemStack(YearEchoItems.RAW_DUMPLING.get());
		KitchenData.pack(dumpling, List.of(new ItemStack(Items.DIAMOND), new ItemStack(Items.APPLE)));
		ItemStack blank = new ItemStack(YearEchoItems.RED_ENVELOPE.get());
		ItemStack sealed = RedEnvelopeItem.seal(blank, List.of(dumpling, new ItemStack(Items.GOLD_INGOT, 4)), "平安", sender);
		ItemStack other = RedEnvelopeItem.seal(new ItemStack(YearEchoItems.RED_ENVELOPE.get()),
				List.of(new ItemStack(Items.BOOK)), "另一份私信", recipient);
		DecorationPrivacyChecks.samePublicData(helper, sealed, other);
		ServerLevel level = helper.getLevel();
		privateCopy(helper, level, sealed);
		DecorationPrivacyChecks.legacyTag(blank, "yearecho_sender", sender.getUUID().toString());
		DecorationPrivacyChecks.legacyTag(blank, "yearecho_signature", "旧署名");
		DecorationPrivacyChecks.legacyTag(blank, "yearecho_wish", "旧私信");
		Tag saved = ItemStack.CODEC.encodeStart(level.registryAccess().createSerializationContext(NbtOps.INSTANCE), sealed)
				.getOrThrow();
		ItemStack loaded = ItemStack.CODEC.parse(level.registryAccess().createSerializationContext(NbtOps.INSTANCE), saved)
				.getOrThrow();
		blank.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(dumpling)));
		Tag old = ItemStack.CODEC.encodeStart(level.registryAccess().createSerializationContext(NbtOps.INSTANCE), blank).getOrThrow();
		ItemStack legacy = ItemStack.CODEC.parse(level.registryAccess().createSerializationContext(NbtOps.INSTANCE), old)
				.getOrThrow();
		helper.assertTrue(legacy.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).getSlots() == 0
				&& legacy.has(YearEchoDataComponents.ENVELOPE_GIFTS.get()), "Legacy container still visible");
		ItemStackTemplate template = ItemStackTemplate.CODEC.parse(level.registryAccess().createSerializationContext(NbtOps.INSTANCE),
				old).getOrThrow();
		helper.assertTrue(template.get(DataComponents.CONTAINER).getSlots() == 0
				&& template.get(YearEchoDataComponents.ENVELOPE_GIFTS.get()).getSlots() == 1, "Template leaked legacy gifts");
		privateCopy(helper, level, template.create());
		privateCopy(helper, level, loaded);
		privateCopy(helper, level, legacy);
		DecorationPrivacyChecks.packets(helper, legacy);
		helper.assertTrue(DecorationPrivacyChecks.privateData(legacy).getStringOr("yearecho_wish", "").equals("旧私信"),
				"Legacy wish was not preserved");
		List<ItemStack> restored = KitchenData.contents(RedEnvelopeItem.gift(legacy));
		helper.assertTrue(restored.size() == 2 && restored.get(0).is(Items.DIAMOND) && restored.get(1).is(Items.APPLE)
				&& saved.equals(ItemStack.CODEC.encodeStart(level.registryAccess().createSerializationContext(NbtOps.INSTANCE),
				loaded).getOrThrow()) && RedEnvelopeItem.gifts(loaded).size() == 2, "Saving or syncing changed server gifts");
		return loaded;
	}

	private static void privateCopy(GameTestHelper helper, ServerLevel level, ItemStack sealed) {
		RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
		try {
			ItemStack.STREAM_CODEC.encode(buffer, sealed);
			ItemStack shell = ItemStack.STREAM_CODEC.decode(buffer);
			helper.assertTrue(RedEnvelopeItem.sealed(shell) && RedEnvelopeItem.gifts(shell).isEmpty()
					&& shell.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).getSlots() == 0
					&& KitchenData.contents(RedEnvelopeItem.gift(sealed)).size() == 2, "Wire copy exposed or deleted a filling");
		} finally {
			buffer.release();
		}
	}

	private static AbstractContainerMenu invite(GameTestHelper helper, ServerPlayer sender, ServerPlayer recipient) {
		RedEnvelopeItem.offer(sender, recipient, InteractionHand.MAIN_HAND);
		helper.assertTrue(recipient.containerMenu instanceof DecorationDialogMenu && !sender.getMainHandItem().isEmpty(),
				"Gift moved before acceptance");
		return recipient.containerMenu;
	}

	private static void declineAndInvalidate(GameTestHelper helper, ServerPlayer sender, ServerPlayer recipient, ItemStack gift) {
		AbstractContainerMenu declined = invite(helper, sender, recipient);
		RedEnvelopeItem.offer(sender, recipient, InteractionHand.MAIN_HAND);
		helper.assertTrue(recipient.containerMenu == declined, "Repeated offer replaced active dialog");
		recipient.closeContainer();
		helper.assertTrue(!declined.clickMenuButton(recipient, 0) && !declined.clickMenuButton(recipient, 0),
				"Declined offer reopened");
		AbstractContainerMenu stale = invite(helper, sender, recipient);
		sender.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		sender.setItemInHand(InteractionHand.OFF_HAND, gift);
		helper.assertTrue(!stale.clickMenuButton(recipient, 0), "Offer survived hand change");
		sender.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
		sender.setItemInHand(InteractionHand.MAIN_HAND, gift);
		helper.assertTrue(!stale.clickMenuButton(recipient, 0), "Expired offer revived after hand restoration");
		recipient.closeContainer();
		for (ServerPlayer moving : List.of(sender, recipient)) {
			AbstractContainerMenu far = invite(helper, sender, recipient);
			BlockPos previous = moving.blockPosition();
			moving.setPos(previous.east(10).getCenter());
			helper.assertTrue(!far.clickMenuButton(recipient, 0), "Remote transfer");
			moving.setPos(previous.getCenter());
			recipient.closeContainer();
		}
		helper.assertTrue(sender.getMainHandItem() == gift && recipient.getInventory().countItem(YearEchoItems.RED_ENVELOPE.get()) == 0,
				"Decline lost or duplicated an envelope");
	}

	private static void acceptAndUnwrap(GameTestHelper helper, ServerPlayer sender, ServerPlayer recipient, ItemStack gift) {
		for (int slot = 0; slot < 36; slot++) {
			recipient.getInventory().setItem(slot, new ItemStack(Items.STONE, 64));
		}
		ItemStack before = gift.copy();
		AbstractContainerMenu offer = invite(helper, sender, recipient);
		offer.clickMenuButton(recipient, 0);
		helper.assertTrue(ItemStack.matches(gift, before) && recipient.containerMenu == offer,
				"Full recipient lost gift or invitation");
		recipient.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		offer.clickMenuButton(recipient, 0);
		ItemStack received = recipient.getMainHandItem();
		helper.assertTrue(gift.isEmpty() && ItemStack.matches(received, before)
				&& !offer.clickMenuButton(recipient, 0) && !DecorationChecks.done(recipient, 41), "Acceptance awarded or duplicated");
		received.getItem().use(recipient.level(), recipient, InteractionHand.MAIN_HAND);
		AbstractContainerMenu preview = recipient.containerMenu;
		recipient.getInventory().setItem(11, ItemStack.EMPTY);
		preview.clickMenuButton(recipient, 0);
		helper.assertTrue(ItemStack.matches(received, before) && !DecorationChecks.done(recipient, 41)
				&& recipient.getInventory().getItem(11).isEmpty(), "Partial delivery changed ownership or award");
		recipient.getInventory().setItem(12, ItemStack.EMPTY);
		preview.clickMenuButton(recipient, 0);
		ItemStack food = recipient.getInventory().getItem(11);
		helper.assertTrue(received.isEmpty() && ItemStack.matches(food, RedEnvelopeItem.gift(before))
				&& KitchenData.contents(food).size() == 2 && recipient.getInventory().countItem(Items.GOLD_INGOT) == 4
				&& DecorationChecks.done(recipient, 41) && !preview.clickMenuButton(recipient, 0), "Unwrap did not commit once");
	}

	/** 退出测试必须排在这两位测试玩家的最后一个操作。 */
	static void disconnect(GameTestHelper helper, ServerPlayer sender, ServerPlayer recipient) {
		ItemStack gift = RedEnvelopeItem.seal(new ItemStack(YearEchoItems.RED_ENVELOPE.get()), new ItemStack(Items.APPLE), "");
		sender.setItemInHand(InteractionHand.MAIN_HAND, gift);
		recipient.setItemInHand(InteractionHand.MAIN_HAND, gift.copy());
		AbstractContainerMenu receive = invite(helper, sender, recipient);
		AbstractContainerMenu send = invite(helper, recipient, sender);
		recipient.disconnect();
		helper.assertTrue(!receive.clickMenuButton(recipient, 0) && !send.clickMenuButton(sender, 0)
				&& !gift.isEmpty() && ItemStack.matches(gift, recipient.getMainHandItem()), "Disconnected player transferred a gift");
	}
}
