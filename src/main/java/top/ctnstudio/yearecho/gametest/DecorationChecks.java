package top.ctnstudio.yearecho.gametest;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import top.ctnstudio.yearecho.common.decoration.HomeDecoration;
import top.ctnstudio.yearecho.world.item.decoration.PaperItem;
import top.ctnstudio.yearecho.world.item.festival.LanternRiddleItem;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import top.ctnstudio.yearecho.world.block.decoration.FestivalFixture;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import top.ctnstudio.yearecho.common.decoration.LanternRiddle;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.world.block.decoration.WindowCutout;
import top.ctnstudio.yearecho.world.item.festival.RedEnvelopeItem;
import top.ctnstudio.yearecho.world.menu.DecorationDialogMenu;

class DecorationChecks {
	static void verify(GameTestHelper helper) {
		ServerPlayer player = FestivalGameTests.survivalPlayer(helper);
		Player other = helper.makeMockPlayer(GameType.SURVIVAL);
		Inventory inventory = player.getInventory();
		ItemStack foreign = new ItemStack(YearEchoItems.PAPER_CUT.get());
		WindowCutout.Placement.prepare(foreign);
		foreign.getItem().onCraftedBy(foreign, other);
		helper.assertTrue(WindowCutout.Placement.madeBy(foreign, other), "Missing original maker");
		inventory.setItem(8, foreign);
		checkCraft(helper, player, player.inventoryMenu, other);
		CraftingMenu bench = new CraftingMenu(1, inventory,
				ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(BlockPos.ZERO)));
		player.containerMenu = bench;
		checkCraft(helper, player, bench, other);
		player.containerMenu = player.inventoryMenu;
		checkRiddle(helper, player);
		checkEnvelope(helper, player, other);
		ServerPlayer recipient = FestivalGameTests.survivalPlayer(helper);
		checkOffer(helper, player, recipient);
		checkHanging(helper, player, recipient);
		checkWard(helper, player, recipient);
	}

	private static void checkCraft(GameTestHelper helper, ServerPlayer player, AbstractContainerMenu menu, Player other) {
		Inventory inventory = player.getInventory();
		for (int index = 0; index < 36; index++) {
			if (index != 8) {
				inventory.setItem(index, new ItemStack(Items.STONE, 64));
			}
		}
		ItemStack shears = new ItemStack(Items.SHEARS);
		shears.setDamageValue(shears.getMaxDamage() - 2);
		menu.getSlot(1).set(shears);
		menu.getSlot(2).set(new ItemStack(YearEchoItems.RED_PAPER.get(), 2));
		ItemStack preview = menu.getSlot(0).getItem().copy();
		helper.assertTrue(preview.is(YearEchoItems.PAPER_CUT.get()) && preview.getCount() == 1, "Window recipe missing");
		helper.assertTrue(menu.quickMoveStack(player, 0).isEmpty() && ItemStack.matches(preview, menu.getSlot(0).getItem())
				&& menu.getSlot(1).getItem().getDamageValue() == shears.getMaxDamage() - 2
				&& menu.getSlot(2).getItem().getCount() == 2, "Full inventory changed the pending craft");

		inventory.setItem(7, ItemStack.EMPTY);
		menu.quickMoveStack(player, 0);
		ItemStack moved = inventory.getItem(7);
		helper.assertTrue(WindowCutout.Placement.madeBy(moved, player) && moved.getCount() == 1
				&& WindowCutout.Placement.madeBy(inventory.getItem(8), other) && inventory.getItem(8).getCount() == 1,
				"Quick craft merged different authors or lost ownership");
		ItemStack worn = menu.getSlot(1).getItem();
		helper.assertTrue(worn.is(Items.SHEARS) && worn.getDamageValue() == worn.getMaxDamage() - 1
				&& menu.getSlot(2).getItem().getCount() == 1, "Shears must wear once");
		menu.clicked(0, 0, ContainerInput.PICKUP, player);
		helper.assertTrue(menu.getSlot(1).getItem().isEmpty() && menu.getSlot(2).getItem().isEmpty()
				&& WindowCutout.Placement.madeBy(menu.getCarried(), player) && ItemStack.matches(moved, menu.getCarried()),
				"Last use must break shears and clear temporary batch IDs");
		menu.setCarried(ItemStack.EMPTY);
	}

	private static void checkRiddle(GameTestHelper helper, Player player) {
		LanternRiddle paper = LanternRiddle.write(player.getUUID(), "2\n谜面\n甲\n乙\n丙\n丁");
		helper.assertTrue(paper != null && paper.equals(LanternRiddle.read(paper.encode())) && paper.answer() == 2,
				"Riddle round trip changed the author, answer or identity");
		for (String invalid : List.of("4\nQ\nA\nB\nC\nD", "1\nQ\nA\nB\nC", "1\nQ\nA\nA\nC\nD", "0\n \nA\nB\nC\nD")) {
			helper.assertTrue(LanternRiddle.write(player.getUUID(), invalid) == null, "Invalid riddle accepted");
		}
	}

	private static void checkEnvelope(GameTestHelper helper, ServerPlayer player, Player author) {
		ItemStack blank = new ItemStack(YearEchoItems.RED_ENVELOPE.get());
		List<ItemStack> gifts = List.of(new ItemStack(Items.APPLE, 2), new ItemStack(Items.DIAMOND), new ItemStack(Items.EMERALD));
		ItemStack sealed = RedEnvelopeItem.seal(blank, gifts, "福".repeat(64), author);
		helper.assertTrue(RedEnvelopeItem.gifts(sealed).size() == 3 && !RedEnvelopeItem.accepts(sealed)
				&& !RedEnvelopeItem.accepts(new ItemStack(Items.CHEST)), "Envelope slot or nesting rule");
		RedEnvelopeItem.gifts(sealed).get(0).shrink(1);
		helper.assertTrue(RedEnvelopeItem.gift(sealed).getCount() == 2, "Gift aliases sealed data");

		player.setItemInHand(InteractionHand.MAIN_HAND, sealed);
		sealed.getItem().use(player.level(), player, InteractionHand.MAIN_HAND);
		AbstractContainerMenu preview = player.containerMenu;
		helper.assertTrue(preview instanceof DecorationDialogMenu && player.getMainHandItem() == sealed, "Premature delivery");
		preview.clickMenuButton(player, 0);
		helper.assertTrue(player.containerMenu == preview && RedEnvelopeItem.gifts(sealed).size() == 3, "Partial delivery");
		for (int slot = 10; slot <= 12; slot++) {
			player.getInventory().setItem(slot, ItemStack.EMPTY);
		}
		preview.clickMenuButton(player, 0);
		helper.assertTrue(player.getMainHandItem().isEmpty() && player.getInventory().countItem(Items.APPLE) == 2
				&& player.getInventory().countItem(Items.DIAMOND) == 1 && player.getInventory().countItem(Items.EMERALD) == 1,
				"Envelope retry changed gift counts");
		helper.assertTrue(!preview.clickMenuButton(player, 0), "Closed envelope delivered twice");
	}

	private static void checkOffer(GameTestHelper helper, ServerPlayer sender, ServerPlayer recipient) {
		BlockPos origin = helper.absolutePos(new BlockPos(0, 30, 0));
		sender.setPos(origin.getCenter());
		recipient.setPos(origin.east().getCenter());
		ItemStack gift = RedEnvelopeItem.seal(new ItemStack(YearEchoItems.RED_ENVELOPE.get()),
				List.of(new ItemStack(Items.GOLD_INGOT)), "平安", sender);
		sender.setItemInHand(InteractionHand.MAIN_HAND, gift);
		RedEnvelopeItem.offer(sender, recipient, InteractionHand.MAIN_HAND);
		AbstractContainerMenu declined = recipient.containerMenu;
		helper.assertTrue(declined instanceof DecorationDialogMenu && !gift.isEmpty(), "Gift moved before consent");
		recipient.closeContainer();
		helper.assertTrue(!declined.clickMenuButton(recipient, 0) && !gift.isEmpty(), "Declined gift transferred");

		RedEnvelopeItem.offer(sender, recipient, InteractionHand.MAIN_HAND);
		AbstractContainerMenu stale = recipient.containerMenu;
		sender.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		helper.assertTrue(!stale.clickMenuButton(recipient, 0), "Offer survived a hand change");
		recipient.closeContainer();
		sender.setItemInHand(InteractionHand.MAIN_HAND, gift);
		RedEnvelopeItem.offer(sender, recipient, InteractionHand.MAIN_HAND);
		AbstractContainerMenu offer = recipient.containerMenu;
		offer.clickMenuButton(recipient, 0);
		helper.assertTrue(gift.isEmpty() && recipient.getInventory().countItem(YearEchoItems.RED_ENVELOPE.get()) == 1
				&& !offer.clickMenuButton(recipient, 0), "Accepted gift not transferred exactly once");
	}

	private static void checkHanging(GameTestHelper helper, ServerPlayer author, ServerPlayer solver) {
		ItemStack paper = new ItemStack(YearEchoItems.LANTERN_RIDDLE.get());
		author.setItemInHand(InteractionHand.MAIN_HAND, paper);
		paper.getItem().use(author.level(), author, InteractionHand.MAIN_HAND);
		DecorationDialogMenu.submit(author, author.containerMenu.containerId, "1\n题\n甲\n乙\n丙\n丁");
		paper.getItem().use(author.level(), author, InteractionHand.MAIN_HAND);
		AbstractContainerMenu trial = author.containerMenu;
		trial.clickMenuButton(author, 0);
		helper.assertTrue(author.containerMenu == trial && trial instanceof DecorationDialogMenu dialog && dialog.failed(),
				"Wrong guess closed the question");
		trial.clickMenuButton(author, 1);
		helper.assertTrue(!paper.isEmpty() && author.containerMenu == author.inventoryMenu, "Author could not solve own riddle");

		BlockPos pos = helper.absolutePos(new BlockPos(0, 31, 1));
		helper.getLevel().setBlockAndUpdate(pos.above(), Blocks.STONE.defaultBlockState());
		BlockState lamp = YearEchoBlocks.RED_LANTERN.get().defaultBlockState().setValue(FestivalFixture.LIT, true);
		helper.getLevel().setBlockAndUpdate(pos, lamp);
		ItemStack original = paper.copy();
		LanternRiddleItem.interactAtLantern(lamp, author, paper, pos);
		BlockState hanging = helper.getLevel().getBlockState(pos);
		helper.assertTrue(paper.isEmpty() && hanging.getValue(LanternRiddleItem.HANGING), "Riddle did not hang");
		solver.setShiftKeyDown(true);
		LanternRiddleItem.interactAtLantern(hanging, solver, ItemStack.EMPTY, pos);
		solver.setShiftKeyDown(false);
		helper.assertTrue(solver.containerMenu instanceof DecorationDialogMenu, "Another solver cannot access the question");
		solver.containerMenu.clickMenuButton(solver, 1);
		helper.getLevel().removeBlock(pos, false);
		List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2),
				entity -> entity.getItem().is(YearEchoItems.LANTERN_RIDDLE.get()));
		helper.assertTrue(drops.size() == 1 && ItemStack.matches(drops.get(0).getItem(), original), "Riddle lost or copied");
	}

	static BlockEntity reload(ServerLevel level, BlockPos pos) {
		BlockEntity original = level.getBlockEntity(pos);
		if (original == null) throw new AssertionError("Missing block entity at " + pos);
		BlockEntity restored = BlockEntity.loadStatic(pos, level.getBlockState(pos),
				original.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
		if (restored == null) throw new AssertionError("Could not restore block entity at " + pos);
		level.setBlockEntity(restored);
		return restored;
	}

	private static void checkWard(GameTestHelper helper, ServerPlayer first, ServerPlayer second) {
		ServerLevel level = helper.getLevel();
		BlockPos panel = helper.absolutePos(new BlockPos(0, 34, 0));
		// 与门神的十刻轮询对齐，不改变共享世界时间。
		for (int offset = 0; offset < 10 && (level.getGameTime() + panel.north().hashCode()) % 10 != 0; offset++) {
			panel = panel.above();
		}
		for (BlockPos door : List.of(panel, panel.east())) {
			BlockState state = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH)
					.setValue(DoorBlock.HINGE, door.equals(panel) ? DoorHingeSide.LEFT : DoorHingeSide.RIGHT);
			level.setBlockAndUpdate(door.below(), Blocks.STONE.defaultBlockState());
			level.setBlock(door, state, 18);
			level.setBlock(door.above(), state.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 18);
		}
		PaperItem qin = (PaperItem) YearEchoItems.QIN_QIONG_PRINT.get();
		PaperItem yuchi = (PaperItem) YearEchoItems.YUCHI_GONG_PRINT.get();
		BlockPos anchor = panel.north();
		first.setPos(anchor.north(2).getCenter());
		second.setPos(anchor.east().north(2).getCenter());
		attach(first, qin, panel);
		attach(second, qin, panel.east());
		helper.assertTrue(level.getBlockState(anchor).is(qin.getBlock()) && level.isEmptyBlock(anchor.east()),
				"Two copies of the same guardian on a double door");
		attach(second, yuchi, panel.east());
		helper.assertTrue(level.getBlockState(anchor.east()).is(yuchi.getBlock()), "Missing paired guardian");
		level.setBlockAndUpdate(panel, level.getBlockState(panel).setValue(DoorBlock.OPEN, true));
		Mob mob = helper.spawn(EntityType.ZOMBIE, new BlockPos(0, 34, 3));
		mob.setPos(panel.getCenter().add(0, 0, 3));
		mob.setTarget(first);
		HomeDecoration.tickWard(level, anchor, level.getBlockState(anchor));
		helper.assertTrue(mob.getTarget() == null && mob.getDeltaMovement().z > 0, "Opened double door failed to repel");
		mob.discard();
	}

	private static void attach(Player player, PaperItem guardian, BlockPos door) {
		ItemStack stack = new ItemStack(guardian);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		guardian.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack,
				new BlockHitResult(door.getCenter(), Direction.NORTH, door, false)));
	}
}
