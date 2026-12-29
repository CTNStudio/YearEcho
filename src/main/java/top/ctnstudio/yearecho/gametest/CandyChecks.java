package top.ctnstudio.yearecho.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import top.ctnstudio.yearecho.common.gameplay.festival.KitchenInteraction;
import top.ctnstudio.yearecho.food.KitchenData;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.world.block.festival.FeastBlock;
import top.ctnstudio.yearecho.world.block.festival.RuralHearthBlock;
import top.ctnstudio.yearecho.world.blockentity.festival.RuralHearthEntity;

class CandyChecks {
	private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

	static void verify(GameTestHelper helper, BlockPos pos, ServerPlayer player) {
		var level = helper.getLevel();
		var inventory = player.getInventory();
		for (int slot = 0; slot < 36; slot++) {
			inventory.setItem(slot, ItemStack.EMPTY);
		}
		level.removeBlock(pos, false);
		player.setPos(pos.east(2).getCenter());
		checkTable(helper, pos, player);
		level.setBlockAndUpdate(pos, YearEchoBlocks.RURAL_HEARTH.get().defaultBlockState().setValue(RuralHearthBlock.LID, false));
		var hearth = (RuralHearthEntity) level.getBlockEntity(pos);
		boil(helper, player, hearth);
		collect(helper, player, hearth);
		level.removeBlock(pos, false);

		var plate = YearEchoItems.PORCELAIN_PLATE.get();
		for (int portion = 0; portion < 2; portion++) {
			ItemStack dish = take(player);
			place(helper, player, pos, dish, 2);
			bite(helper, player, pos, 10, 3, 12, 5);
			var state = level.getBlockState(pos);
			var entity = level.getBlockEntity(pos);
			HearthGameTests.reload(level, entity);
			var drops = Block.getDrops(state, level, pos, entity);
			helper.assertTrue(drops.size() == 1 && drops.get(0).getCount() == 1
					&& KitchenData.servings(drops.get(0), 2) == 1, "Candy lost its remaining serving");
			level.removeBlock(pos, false);
			place(helper, player, pos, drops.get(0), 1);
			bite(helper, player, pos, 20, portion == 0 ? 6 : 19, 20, portion == 0 ? 8 : 20);
			var empty = level.getBlockState(pos);
			helper.assertTrue(empty.is(YearEchoBlocks.PORCELAIN_PLATE.get()), "Expected the original plate");
			var returned = Block.getDrops(empty, level, pos, level.getBlockEntity(pos));
			helper.assertTrue(returned.size() == 1 && returned.get(0).is(plate) && returned.get(0).getCount() == 1
					&& inventory.countItem(plate) == 0, "Candy duplicated its plate");
			level.removeBlock(pos, false);
		}
		helper.assertTrue(inventory.countItem(YearEchoItems.KITCHEN_GOD_CANDY.get()) == 0, "Extra candy output");
	}

	private static void checkTable(GameTestHelper helper, BlockPos pos, ServerPlayer player) {
		ServerLevel level = helper.getLevel();
		BlockHitResult hit = new BlockHitResult(pos.getCenter(), Direction.UP, pos, false);
		player.setShiftKeyDown(false);
		level.setBlockAndUpdate(pos, YearEchoBlocks.SAUCE_DISH.get().defaultBlockState());
		player.setItemInHand(HAND, new ItemStack(YearEchoItems.VINEGAR.get()));
		helper.assertTrue(KitchenInteraction.use(new PlayerInteractEvent.RightClickBlock(player, HAND, pos, hit))
				&& level.getBlockState(pos).is(YearEchoBlocks.SAUCE_DISH_WITH_VINEGAR.get())
				&& player.getMainHandItem().is(Items.GLASS_BOTTLE), "Vinegar exchange lost its bottle");
		level.removeBlock(pos, false);

		FeastBlock tea = (FeastBlock) YearEchoBlocks.WANHUA_TEA_SET.get();
		level.setBlockAndUpdate(pos, tea.defaultBlockState().setValue(tea.portions(), 2));
		for (int remaining = 1; remaining >= 0; remaining--) {
			player.setItemInHand(HAND, new ItemStack(YearEchoItems.PORCELAIN_BOWL.get()));
			helper.assertTrue(KitchenInteraction.use(new PlayerInteractEvent.RightClickBlock(player, HAND, pos, hit))
					&& player.getMainHandItem().is(YearEchoItems.WANHUA_TEA.get()), "Missing bowl of tea");
			BlockState next = level.getBlockState(pos);
			helper.assertTrue(remaining == 0 ? next.is(YearEchoBlocks.TEA_POT.get())
					: next.is(tea) && next.getValue(tea.portions()) == remaining, "Wrong tea portions");
		}
		level.removeBlock(pos, false);
		player.setItemInHand(HAND, ItemStack.EMPTY);
	}

	private static void boil(GameTestHelper helper, ServerPlayer player, RuralHearthEntity hearth) {
		for (var ingredient : java.util.List.of(Items.WHEAT, Items.SUGAR)) {
			player.setItemInHand(HAND, new ItemStack(ingredient, 2));
			hearth.interact(player, HAND, false);
			hearth.interact(player, HAND, false);
			helper.assertTrue(player.getMainHandItem().isEmpty(), "Incomplete double batch");
		}
		player.setItemInHand(HAND, new ItemStack(Items.COAL));
		hearth.interact(player, HAND, true);
		player.setItemInHand(HAND, new ItemStack(Items.FLINT_AND_STEEL));
		hearth.interact(player, HAND, true);
		player.setItemInHand(HAND, ItemStack.EMPTY);
		hearth.interact(player, HAND, false);
		for (int tick = 0; tick < 399; tick++) {
			hearth.cook(hearth.getBlockState());
		}
		helper.assertTrue(hearth.getBlockState().getValue(RuralHearthBlock.LID), "Candy ready before 20 seconds");
		hearth.cook(hearth.getBlockState());
		helper.assertTrue(!hearth.getBlockState().getValue(RuralHearthBlock.LID), "Candy did not finish at 20 seconds");
		HearthGameTests.reload(helper.getLevel(), hearth);
	}

	private static void collect(GameTestHelper helper, ServerPlayer player, RuralHearthEntity hearth) {
		var candy = YearEchoItems.KITCHEN_GOD_CANDY.get();
		var plate = YearEchoItems.PORCELAIN_PLATE.get();
		var inventory = player.getInventory();
		hearth.interact(player, HAND, false);
		ItemStack bowl = new ItemStack(YearEchoItems.PORCELAIN_BOWL.get());
		player.setItemInHand(HAND, bowl);
		hearth.interact(player, HAND, false);
		helper.assertTrue(bowl.getCount() == 1 && inventory.countItem(candy) == 0, "Served candy without a plate");
		player.setItemInHand(HAND, new ItemStack(plate, 2));
		for (int served = 1; served <= 2; served++) {
			hearth.interact(player, HAND, false);
			helper.assertTrue(inventory.countItem(plate) == 2 - served && inventory.countItem(candy) == served,
					"Expected exactly one plate per double serving");
			HearthGameTests.reload(helper.getLevel(), hearth);
		}
		ItemStack probe = new ItemStack(Items.WHEAT);
		player.setItemInHand(HAND, probe);
		hearth.interact(player, HAND, false);
		helper.assertTrue(probe.isEmpty(), "There was more than one output per batch");
	}

	private static ItemStack take(ServerPlayer player) {
		for (int slot = 0; slot < 36; slot++) {
			var stack = player.getInventory().getItem(slot);
			if (stack.is(YearEchoItems.KITCHEN_GOD_CANDY.get())) {
				return stack.split(1);
			}
		}
		throw new AssertionError("Missing cooked candy");
	}

	private static void place(GameTestHelper helper, ServerPlayer player, BlockPos pos, ItemStack stack, int expected) {
		player.setItemInHand(HAND, stack);
		player.setShiftKeyDown(true);
		var hit = new BlockHitResult(pos.below().getCenter(), Direction.UP, pos.below(), false);
		var event = new PlayerInteractEvent.RightClickBlock(player, HAND, pos.below(), hit);
		helper.assertTrue(KitchenInteraction.use(event), "Cannot place candy");
		player.setShiftKeyDown(false);
		var state = helper.getLevel().getBlockState(pos);
		helper.assertTrue(state.is(YearEchoBlocks.KITCHEN_GOD_CANDY.get()) && player.getMainHandItem().isEmpty()
				&& state.getValue(((FeastBlock) state.getBlock()).portions()) == expected, "Candy changed while placing");
	}

	private static void bite(GameTestHelper helper, ServerPlayer player, BlockPos pos,
			int hunger, int saturation, int expectedHunger, int expectedSaturation) {
		var food = player.getFoodData();
		food.setFoodLevel(hunger);
		food.setSaturation(saturation);
		var level = helper.getLevel();
		var state = level.getBlockState(pos);
		var hit = new BlockHitResult(pos.getCenter(), Direction.UP, pos, false);
		helper.assertTrue(state.useWithoutItem(level, player, hit).consumesAction(), "Candy bite failed");
		helper.assertTrue(food.getFoodLevel() == expectedHunger && food.getSaturationLevel() == expectedSaturation,
				"Wrong nutrition for one piece of candy");
	}
}
