package top.ctnstudio.yearecho.gametest;

import net.minecraft.world.level.block.entity.BlockEntity;
import top.ctnstudio.yearecho.common.advancement.FestivalCatalogue;
import top.ctnstudio.yearecho.YearEcho;
import net.minecraft.advancements.AdvancementHolder;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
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
		ServerPlayer recipient = FestivalGameTests.survivalPlayer(helper);
		try {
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
			checkGlass(helper, player);
			checkRiddle(helper, player);
			checkEnvelope(helper, player, other);
			EnvelopeChecks.verify(helper, player, recipient);
			LanternChecks.verify(helper, player, recipient);
			checkWard(helper, player, recipient);
			EnvelopeChecks.disconnect(helper, player, recipient);
		} finally {
			var players = helper.getLevel().getServer().getPlayerList();
			players.remove(recipient);
			players.remove(player);
		}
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

	private static void checkGlass(GameTestHelper helper, ServerPlayer player) {
		ServerLevel level = helper.getLevel();
		BlockPos glass = helper.absolutePos(new BlockPos(0, 29, 0));
		level.setBlockAndUpdate(glass, Blocks.GLASS.defaultBlockState());
		player.setPos(glass.north(3).getCenter());
		WindowCutout.Placement item = (WindowCutout.Placement) YearEchoItems.PAPER_CUT.get();
		ItemStack own = player.getInventory().getItem(7).copy();
		ItemStack foreign = player.getInventory().getItem(8).copy();
		ItemStack previous = player.getMainHandItem();
		for (ItemStack paper : List.of(new ItemStack(item), foreign, own)) {
			player.setItemInHand(InteractionHand.MAIN_HAND, paper);
			item.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, paper,
					new BlockHitResult(glass.getCenter(), Direction.NORTH, glass, false)));
			helper.assertTrue(level.getBlockState(glass.north()).is(item.getBlock())
					&& done(player, 34) == (paper == own), "Glass credited the wrong maker");
			level.removeBlock(glass.north(), false);
		}
		level.removeBlock(glass, false);
		player.setItemInHand(InteractionHand.MAIN_HAND, previous);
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

		ItemStack own = RedEnvelopeItem.seal(blank, List.of(new ItemStack(Items.GOLD_NUGGET)), "自己", player);
		player.setItemInHand(InteractionHand.MAIN_HAND, own);
		player.getInventory().setItem(14, ItemStack.EMPTY);
		own.getItem().use(player.level(), player, InteractionHand.MAIN_HAND);
		player.containerMenu.clickMenuButton(player, 0);
		helper.assertTrue(own.isEmpty() && !done(player, 41), "Opening own gift credited another person's gift");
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
		helper.assertTrue(done(player, 41) && !preview.clickMenuButton(player, 0), "Incorrect award or duplicate delivery");
	}

	static boolean done(ServerPlayer player, int number) {
		AdvancementHolder advancement = player.level().getServer().getAdvancements()
				.get(YearEcho.id(FestivalCatalogue.entry(number).path()));
		if (advancement == null) throw new AssertionError("Missing achievement " + number);
		return player.getAdvancements().getOrStartProgress(advancement).isDone();
	}

	/** 从完整方块实体存档构造新对象，避免原实例字段让缺失的持久化测试误通过。 */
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
		reload(level, anchor);
		reload(level, anchor.east());
		helper.assertTrue(!done(first, 35) && !done(second, 35), "Placement credited before repelling a mob");
		level.setBlockAndUpdate(panel, level.getBlockState(panel).setValue(DoorBlock.OPEN, true));
		Mob mob = helper.spawn(EntityType.ZOMBIE, new BlockPos(0, 34, 3));
		mob.setPos(panel.getCenter().add(0, 0, 3));
		mob.setTarget(first);
		HomeDecoration.tickWard(level, anchor, level.getBlockState(anchor));
		helper.assertTrue(mob.getTarget() == null && mob.getDeltaMovement().z > 0, "Opened double door failed to repel");
		helper.assertTrue(done(first, 35) && done(second, 35), "Ward forgot either owner after reload");
		mob.discard();
	}

	private static void attach(Player player, PaperItem guardian, BlockPos door) {
		ItemStack stack = new ItemStack(guardian);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		guardian.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack,
				new BlockHitResult(door.getCenter(), Direction.NORTH, door, false)));
	}
}
