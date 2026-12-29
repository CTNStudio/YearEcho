package top.ctnstudio.yearecho.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import top.ctnstudio.yearecho.common.decoration.LanternRiddle;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.world.block.decoration.FestivalFixture;
import top.ctnstudio.yearecho.world.item.festival.LanternRiddleItem;
import top.ctnstudio.yearecho.world.menu.DecorationDialogMenu;

class LanternChecks {
	static void verify(GameTestHelper helper, ServerPlayer author, ServerPlayer solver) {
		ServerLevel level = helper.getLevel();
		BlockPos pos = helper.absolutePos(new BlockPos(0, 31, 1));
		level.setBlockAndUpdate(pos.above(), Blocks.STONE.defaultBlockState());
		BlockState lamp = YearEchoBlocks.RED_LANTERN.get().defaultBlockState().setValue(FestivalFixture.LIT, true);
		level.setBlockAndUpdate(pos, lamp);
		ItemStack original = write(author, "1\n题\n甲\n乙\n丙\n丁");
		author.getMainHandItem().getItem().use(level, author, InteractionHand.MAIN_HAND);
		AbstractContainerMenu trial = author.containerMenu;
		trial.clickMenuButton(author, 0);
		helper.assertTrue(author.containerMenu == trial && trial instanceof DecorationDialogMenu dialog && dialog.failed(),
				"Wrong guess closed the question");
		trial.clickMenuButton(author, 1);
		helper.assertTrue(ItemStack.matches(author.getMainHandItem(), original) && author.containerMenu == author.inventoryMenu,
				"Author could not solve own riddle");

		ItemStack replacement = write(solver, "2\n下一题\n甲\n乙\n丙\n丁");
		DecorationPrivacyChecks.samePublicData(helper, original, replacement);
		checkLegacy(helper, original);
		author.setItemInHand(InteractionHand.MAIN_HAND, DecorationPrivacyChecks.reload(helper, original));
		hang(level, author, pos);
		hang(level, solver, pos);
		helper.assertTrue(author.getMainHandItem().isEmpty() && ItemStack.matches(solver.getMainHandItem(), replacement)
				&& level.getBlockState(pos).getValue(LanternRiddleItem.HANGING)
				&& DecorationChecks.done(author, 37) && !DecorationChecks.done(solver, 37), "Concurrent hang replaced the paper");
		solver.setItemInHand(InteractionHand.OFF_HAND, solver.getMainHandItem());
		solver.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		AbstractContainerMenu old = guess(helper, solver, pos);
		DecorationChecks.reload(level, pos);
		helper.assertTrue(!old.clickMenuButton(solver, 1), "Stale display answered after reload");
		solver.closeContainer();
		String firstKey = solvedKey(level, pos);
		helper.assertTrue(solved(author, firstKey) && !solved(solver, firstKey), "Solve state shared between players");
		guess(helper, solver, pos).clickMenuButton(solver, 1);
		helper.assertTrue(solved(solver, firstKey), "Second player could not solve reloaded riddle");

		AbstractContainerMenu first = guess(helper, author, pos);
		AbstractContainerMenu second = guess(helper, solver, pos);
		FestivalFixture.Display removed = (FestivalFixture.Display) level.getBlockEntity(pos);
		level.removeBlock(pos, false);
		helper.assertTrue(!first.clickMenuButton(author, 1), "Removed question was accepted");
		author.closeContainer();
		checkDrop(helper, pos, original);
		// 两人的拆灯请求即便都持有旧实体，第二次也不能再生成题纸。
		LanternRiddleItem.drop(removed);
		helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2),
				entity -> entity.isAlive() && entity.getItem().is(YearEchoItems.LANTERN_RIDDLE.get())).isEmpty(),
				"Second removal duplicated the paper");
		level.setBlockAndUpdate(pos, lamp.setValue(FestivalFixture.LIT, false));
		solver.setItemInHand(InteractionHand.MAIN_HAND, solver.getOffhandItem());
		solver.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
		hang(level, solver, pos);
		String secondKey = solvedKey(level, pos);
		helper.assertTrue(!second.clickMenuButton(solver, 1) && !solved(solver, secondKey)
				&& !DecorationChecks.done(solver, 37), "Replaced or unlit riddle credited");
		solver.closeContainer();
		guess(helper, author, pos).clickMenuButton(author, 2);
		helper.assertTrue(solved(author, secondKey) && !solved(solver, secondKey), "New riddle reused old state");
		level.removeBlock(pos, false);
		checkDrop(helper, pos, replacement);
	}

	private static void checkLegacy(GameTestHelper helper, ItemStack paper) {
		ItemStack old = new ItemStack(YearEchoItems.LANTERN_RIDDLE.get());
		String question = DecorationPrivacyChecks.privateData(paper).getStringOr("yearecho_riddle", "");
		DecorationPrivacyChecks.legacyTag(old, "yearecho_riddle", question);
		ItemStack migrated = DecorationPrivacyChecks.reload(helper, old);
		DecorationPrivacyChecks.packets(helper, migrated);
		helper.assertTrue(!question.isEmpty() && question.equals(DecorationPrivacyChecks.privateData(migrated)
				.getStringOr("yearecho_riddle", "")), "Lost legacy question");
	}

	private static ItemStack write(ServerPlayer author, String text) {
		ItemStack paper = new ItemStack(YearEchoItems.LANTERN_RIDDLE.get());
		paper.set(DataComponents.CUSTOM_NAME, Component.literal("灯下题签"));
		author.setItemInHand(InteractionHand.MAIN_HAND, paper);
		paper.getItem().use(author.level(), author, InteractionHand.MAIN_HAND);
		DecorationDialogMenu.submit(author, author.containerMenu.containerId, text);
		return paper.copy();
	}

	private static void hang(ServerLevel level, ServerPlayer player, BlockPos pos) {
		LanternRiddleItem.interactAtLantern(level.getBlockState(pos), player, player.getMainHandItem(), pos);
	}

	private static AbstractContainerMenu guess(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
		player.setShiftKeyDown(true);
		LanternRiddleItem.interactAtLantern(helper.getLevel().getBlockState(pos), player, player.getMainHandItem(), pos);
		player.setShiftKeyDown(false);
		helper.assertTrue(player.containerMenu instanceof DecorationDialogMenu, "Cannot open a hanging question");
		return player.containerMenu;
	}

	private static String solvedKey(ServerLevel level, BlockPos pos) {
		CompoundTag data = level.getBlockEntity(pos).getPersistentData();
		LanternRiddle riddle = LanternRiddle.read(data.getStringOr("yearecho_riddle", ""));
		if (riddle == null) throw new AssertionError("Missing persisted riddle");
		return "yearecho_riddle_" + riddle.id();
	}

	private static boolean solved(ServerPlayer player, String key) {
		return player.getPersistentData().getCompoundOrEmpty(Player.PERSISTED_NBT_TAG).contains(key);
	}

	private static void checkDrop(GameTestHelper helper, BlockPos pos, ItemStack original) {
		List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2),
				entity -> entity.isAlive() && entity.getItem().is(YearEchoItems.LANTERN_RIDDLE.get()));
		helper.assertTrue(drops.size() == 1 && ItemStack.matches(drops.get(0).getItem(), original), "Riddle lost or copied");
		drops.get(0).discard();
	}
}
