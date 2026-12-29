package top.ctnstudio.yearecho.gametest;

import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import top.ctnstudio.yearecho.common.recipe.HearthBatch;
import top.ctnstudio.yearecho.common.recipe.HearthRecipe;
import top.ctnstudio.yearecho.food.DumplingPlate;
import top.ctnstudio.yearecho.food.DumplingStack;
import top.ctnstudio.yearecho.food.Dumplings;
import top.ctnstudio.yearecho.food.KitchenData;
import top.ctnstudio.yearecho.food.MealBuff;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.world.block.festival.RuralHearthBlock;
import top.ctnstudio.yearecho.world.blockentity.festival.RuralHearthEntity;

public final class HearthGameTests {
	private HearthGameTests() {}

	public static void verify(GameTestHelper helper, ServerPlayer player) {
		ServerLevel level = helper.getLevel();
		BlockPos pos = helper.absolutePos(new BlockPos(0, 25, 0));
		BlockState previous = level.getBlockState(pos);
		BlockState support = level.getBlockState(pos.below());
		Inventory inventory = player.getInventory();
		List<ItemStack> saved = new ArrayList<ItemStack>();
		FoodData food = player.getFoodData();
		int hunger = food.getFoodLevel();
		float saturation = food.getSaturationLevel();
		boolean creative = player.getAbilities().instabuild;
		boolean mayBuild = player.getAbilities().mayBuild;
		boolean crouching = player.isShiftKeyDown();
		for (int slot = 0; slot < 36; slot++) {
			saved.add(inventory.getItem(slot).copy());
		}
		try {
			require(previous.isAir() && support.isAir(), "occupied hearth test position");
			player.getAbilities().instabuild = false;
			player.getAbilities().mayBuild = true;
			player.setShiftKeyDown(false);
			level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
			checkBatches();
			ItemStack raw = quickCraft(player);
			DumplingChecks.verify(helper, pos, player, raw);
			VanillaDumplingChecks.verify(helper, pos, player);
			checkPlate(level, pos, player, raw);
			checkHearth(level, pos, player, raw);
			CandyChecks.verify(helper, pos, player);
		} finally {
			if (previous.isAir() && support.isAir()) {
				level.setBlockAndUpdate(pos, previous);
				level.setBlockAndUpdate(pos.below(), support);
			}
			for (int slot = 1; slot <= 4; slot++) {
				player.inventoryMenu.getSlot(slot).set(ItemStack.EMPTY);
			}
			for (int slot = 0; slot < saved.size(); slot++) {
				inventory.setItem(slot, saved.get(slot));
			}
			food.setFoodLevel(hunger);
			food.setSaturation(saturation);
			player.getAbilities().instabuild = creative;
			player.getAbilities().mayBuild = mayBuild;
			player.setShiftKeyDown(crouching);
			player.removeEffect(MealBuff.WARM);
		}
	}

	private static void checkBatches() {
		HearthRecipe.Formula formula = new HearthRecipe.Formula(List.of("minecraft:wheat", "minecraft:sugar"),
				Optional.empty(), "minecraft:bread", 1, 400);
		List<ItemStack> items = new ArrayList<ItemStack>();
		for (int i = 1; i <= 20; i++) {
			items.add(new ItemStack(i % 2 == 0 ? Items.WHEAT : Items.SUGAR));
			require(formula.accepts(items) == (i % 2 == 0), "exact batch multiple " + i);
			require(HearthBatch.dumplingWater(i) == (i <= 7 ? 100 : i <= 14 ? 200 : 300), "water tier " + i);
		}
		require(HearthBatch.batches(21, 1) == 0, "overflow");
		require(HearthBatch.advance(31, false, true) == 31 && HearthBatch.advance(31, true, false) == 30, "lid pause");
	}

	private static ItemStack quickCraft(ServerPlayer player) {
		Inventory inventory = player.getInventory();
		InventoryMenu menu = player.inventoryMenu;
		for (int slot = 0; slot < 36; slot++) {
			inventory.setItem(slot, new ItemStack(Items.STONE, 64));
		}
		menu.getSlot(1).set(new ItemStack(Items.WHEAT, 2));
		menu.getSlot(2).set(new ItemStack(YearEchoItems.COPPER_COIN.get(), 2));
		menu.slotsChanged(menu.getSlot(1).container);
		ItemStack preview = menu.getSlot(0).getItem();
		require(preview.is(YearEchoItems.RAW_DUMPLING.get()), "missing raw dumpling");
		String first = KitchenData.seal(preview);
		require(menu.quickMoveStack(player, 0).isEmpty() && menu.getSlot(1).getItem().getCount() == 2, "full inventory");
		require(first.equals(KitchenData.seal(menu.getSlot(0).getItem())), "changed failed result");
		for (int slot = 0; slot < 36; slot++) {
			inventory.setItem(slot, ItemStack.EMPTY);
		}
		require(!menu.quickMoveStack(player, 0).isEmpty(), "first shift craft");
		require(!first.equals(KitchenData.seal(menu.getSlot(0).getItem())), "stale preview after successful shift craft");
		require(!menu.quickMoveStack(player, 0).isEmpty(), "second shift craft");
		List<ItemStack> made = new ArrayList<ItemStack>();
		for (int slot = 0; slot < 36; slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (!stack.is(YearEchoItems.RAW_DUMPLING.get())) continue;
			require(stack.getCount() == 2, "quick craft did not merge");
			List<ItemStack> units = DumplingStack.units(inventory.removeItem(slot, 2));
			require(units.stream().allMatch(unit -> player.getUUID().equals(KitchenData.person(unit))), "missing maker after shift craft");
			made.addAll(units);
		}
		require(made.stream().anyMatch(stack -> first.equals(KitchenData.seal(stack))), "first result lost on transfer");
		require(made.size() == 2 && !KitchenData.seal(made.get(0)).equals(KitchenData.seal(made.get(1))), "mixed batches");
		return made.get(0);
	}

	private static void checkPlate(ServerLevel level, BlockPos pos, ServerPlayer player, ItemStack raw) {
		UUID other = UUID.randomUUID();
		ItemStack meat = new ItemStack(YearEchoItems.RAW_DUMPLING.get());
		KitchenData.mark(meat, other);
		KitchenData.pack(meat, List.of(new ItemStack(Items.PORKCHOP)));
		require(KitchenData.contents(transmitted(level, raw)).isEmpty(), "leaked raw filling");
		ItemStack coin = Dumplings.cook(raw, level);
		ItemStack cooked = Dumplings.cook(meat, level);
		ItemStack first = transmitted(level, coin);
		ItemStack second = transmitted(level, cooked);
		require(KitchenData.contents(first).isEmpty() && KitchenData.contents(second).isEmpty(), "leaked filling");
		require(!ItemStack.isSameItemSameComponents(first, second), "merged previews");
		ItemStack plate = DumplingPlate.plate(List.of(coin, cooked));
		require(KitchenData.contents(transmitted(level, plate)).isEmpty(), "leaked plate");
		Block block = YearEchoBlocks.DUMPLING_PLATE.get();
		level.setBlockAndUpdate(pos, block.defaultBlockState());
		block.setPlacedBy(level, pos, level.getBlockState(pos), player, plate);
		BlockEntity entity = level.getBlockEntity(pos);
		reload(level, entity);
		ItemStack drop = Block.getDrops(level.getBlockState(pos), level, pos, entity).get(0);
		List<ItemStack> restored = KitchenData.contents(drop);
		require(restored.size() == 2 && KitchenData.person(restored.get(0)).equals(player.getUUID()), "lost owner");
		require(other.equals(KitchenData.person(restored.get(1)))
				&& KitchenData.contents(restored.get(1)).get(0).is(Items.COOKED_PORKCHOP), "lost cooked meat");
		level.removeBlock(pos, false);
		level.setBlockAndUpdate(pos, block.defaultBlockState());
		block.setPlacedBy(level, pos, level.getBlockState(pos), player, drop);
		for (int n = 0; n < 2; n++) {
			require(DumplingPlate.use(level, pos, player, ItemStack.EMPTY), "plate bite");
		}
		require(level.getBlockState(pos).is(YearEchoBlocks.PORCELAIN_PLATE.get()), "missing empty plate");
		require(player.getInventory().countItem(YearEchoItems.COPPER_COIN.get()) == 1, "coin duplicated or lost");
	}

	private static void checkHearth(ServerLevel level, BlockPos pos, ServerPlayer player, ItemStack raw) {
		BlockState state = YearEchoBlocks.RURAL_HEARTH.get().defaultBlockState().setValue(RuralHearthBlock.LID, false);
		level.setBlockAndUpdate(pos, state);
		RuralHearthEntity hearth = (RuralHearthEntity) level.getBlockEntity(pos);
		checkImports(level, pos, raw);
		InteractionHand hand = InteractionHand.MAIN_HAND;
		player.setItemInHand(hand, new ItemStack(Items.WATER_BUCKET));
		hearth.interact(player, hand, false);
		require(player.getMainHandItem().is(Items.BUCKET), "missing bucket");
		player.setItemInHand(hand, raw.copyWithCount(20));
		for (int n = 0; n < 21; n++) {
			hearth.interact(player, hand, false);
		}
		require(player.getMainHandItem().getCount() == 1, "capacity");
		player.setItemInHand(hand, new ItemStack(Items.COAL, 2));
		for (int n = 0; n < 2; n++) {
			hearth.interact(player, hand, true);
		}
		player.setItemInHand(hand, new ItemStack(Items.FLINT_AND_STEEL));
		hearth.interact(player, hand, true);
		player.setItemInHand(hand, ItemStack.EMPTY);
		hearth.interact(player, hand, false);
		for (int tick = 0; tick < 300; tick++) {
			hearth.cook(hearth.getBlockState());
		}
		reload(level, hearth);
		for (int tick = 0; tick < 300; tick++) {
			hearth.cook(hearth.getBlockState());
		}
		require(!hearth.getBlockState().getValue(RuralHearthBlock.LID)
				&& hearth.getBlockState().getValue(BlockStateProperties.LIT), "lid or fire at finish");
		player.setItemInHand(hand, new ItemStack(YearEchoItems.PORCELAIN_PLATE.get()));
		hearth.interact(player, hand, false);
		require(KitchenData.contents(player.getMainHandItem()).size() == 20, "lost servings on reload");
		for (int tick = 0; tick < 1800; tick++) {
			hearth.cook(hearth.getBlockState());
		}
		require(!hearth.getBlockState().getValue(BlockStateProperties.LIT), "fuel exceeded 120 seconds");
	}

	private static void checkImports(ServerLevel level, BlockPos pos, ItemStack raw) {
		ResourceHandler<ItemResource> items = level.getCapability(Capabilities.Item.BLOCK, pos, Direction.UP);
		ResourceHandler<FluidResource> tank = level.getCapability(Capabilities.Fluid.BLOCK, pos, Direction.UP);
		require(items != null && tank != null, "missing hearth capability");
		try (Transaction transaction = Transaction.openRoot()) {
			require(tank.insert(FluidResource.of(Fluids.LAVA), 100, transaction) == 0, "accepted lava");
			require(tank.insert(FluidResource.of(Fluids.WATER), 1200, transaction) == 1000, "tank limit");
			require(items.insert(ItemResource.of(raw), 1, transaction) == 1, "ingredient import");
		}
		require(tank.getAmountAsLong(0) == 0 && items.getAmountAsLong(0) == 0, "failed rollback");
		try (Transaction transaction = Transaction.openRoot()) {
			require(tank.insert(FluidResource.of(Fluids.WATER), 50, transaction) == 50, "partial water");
			require(items.insert(ItemResource.of(raw), 1, transaction) == 1, "committed ingredient");
			transaction.commit();
		}
		require(tank.getAmountAsLong(0) == 50 && items.getAmountAsLong(0) == 1, "failed commit");
	}

	static void reload(ServerLevel level, BlockEntity entity) {
		CompoundTag saved = entity.saveWithoutMetadata(level.registryAccess());
		require(entity.getUpdateTag(level.registryAccess()).isEmpty(), "block contents synchronized");
		entity.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
	}

	private static ItemStack transmitted(ServerLevel level, ItemStack stack) {
		RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
		try {
			ItemStack.STREAM_CODEC.encode(buffer, stack);
			return ItemStack.STREAM_CODEC.decode(buffer);
		} finally {
			buffer.release();
		}
	}

	private static void require(boolean condition, String message) {
		if (!condition) throw new AssertionError(message);
	}
}
