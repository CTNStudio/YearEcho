package top.ctnstudio.yearecho.gametest;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.world.block.crop.IngredientCropBlock;
import top.ctnstudio.yearecho.world.block.crop.IngredientCrops;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class IngredientGameTests {
	public static void harvest(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos relative = new BlockPos(0, 24, 0);
		BlockPos pos = helper.absolutePos(relative);
		// A regular ServerPlayer inherits the GameTest server's creative mode in 26.1.
		ServerPlayer player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "crop-test"));
		helper.assertTrue(player.gameMode() == GameType.SURVIVAL && !player.isCreative() && !player.getAbilities().instabuild,
				"Harvest needs a survival player");
		BlockPos water = pos.below().east();
		BlockState previous = level.getBlockState(water);
		BlockState soil = level.getBlockState(pos.below());
		BlockState plant = level.getBlockState(pos);
		try {
			level.setBlockAndUpdate(pos.below(), Blocks.FARMLAND.defaultBlockState());
			checkCrop(helper, player, pos, IngredientCrops.GARLIC.get(), YearEchoItems.GARLIC.get());
			checkCrop(helper, player, pos, IngredientCrops.CORN.get(), YearEchoItems.CORN.get());
			IngredientCropBlock rice = IngredientCrops.RICE.get();
			helper.assertTrue(rice.getStateForPlacement(placement(level, pos, rice.asItem())) == null, "Rice accepted dry farmland");
			level.setBlockAndUpdate(water, Blocks.WATER.defaultBlockState());
			checkCrop(helper, player, pos, rice, YearEchoItems.GLUTINOUS_RICE.get());
			level.setBlockAndUpdate(pos.below(), Blocks.DIRT.defaultBlockState());
			helper.assertTrue(rice.getStateForPlacement(placement(level, pos, rice.asItem())) == null, "Rice accepted dirt");
			checkCrop(helper, player, pos, IngredientCrops.GINGER.get(), YearEchoItems.GINGER.get());
			checkTea(helper, player, relative, pos);
			checkSpruce(helper, player, pos);
		} finally {
			level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
			for (ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos))) {
				drop.discard();
			}
			level.setBlockAndUpdate(water, previous);
			level.setBlockAndUpdate(pos.below(), soil);
			level.setBlockAndUpdate(pos, plant);
		}
		helper.succeed();
	}

	private static BlockPlaceContext placement(ServerLevel level, BlockPos pos, Item item) {
		BlockPos soil = pos.below();
		return new BlockPlaceContext(level, null, InteractionHand.MAIN_HAND, new ItemStack(item, 2),
				new BlockHitResult(soil.getCenter(), Direction.UP, soil, false));
	}

	private static void plant(GameTestHelper helper, BlockPos pos, IngredientCropBlock crop, Item seed) {
		ServerLevel level = helper.getLevel();
		BlockPlaceContext context = placement(level, pos, seed);
		helper.assertTrue(crop.asItem() == seed && seed instanceof BlockItem, "Cannot plant " + seed);
		((BlockItem) seed).place(context);
		helper.assertTrue(level.getBlockState(pos).equals(crop.defaultBlockState()) && context.getItemInHand().getCount() == 1,
				"Planting must use one " + seed);
	}

	private static void checkCrop(GameTestHelper helper, ServerPlayer player, BlockPos pos, IngredientCropBlock crop, Item seed) {
		ServerLevel level = helper.getLevel();
		plant(helper, pos, crop, seed);
		List<ItemStack> young = Block.getDrops(crop.defaultBlockState(), level, pos, null);
		helper.assertTrue(young.size() == 1 && young.get(0).is(seed) && young.get(0).getCount() == 1, "Seed duplication " + seed);
		level.setBlockAndUpdate(pos, crop.getStateForAge(crop.getMaxAge()));
		helper.assertTrue(level.destroyBlock(pos, true, player), "Failed harvest " + seed);
		List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos));
		int count = count(drops, seed);
		boolean garlic = crop == IngredientCrops.GARLIC.get();
		helper.assertTrue(count >= 2 && count <= 4 && drops.size() == (garlic ? 2 : 1), "Wrong yield " + seed);
		helper.assertTrue(count(drops, YearEchoItems.GARLIC_SCAPES.get()) == (garlic ? 1 : 0), "Wrong scape count");
		drops.forEach(ItemEntity::discard);
	}

	private static int count(List<ItemEntity> drops, Item item) {
		return drops.stream().map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	private static void checkTea(GameTestHelper helper, ServerPlayer player, BlockPos relative, BlockPos pos) {
		ServerLevel level = helper.getLevel();
		IngredientCropBlock tea = IngredientCrops.TEA.get();
		Item cutting = YearEchoItems.TEA_CUTTING.get();
		plant(helper, pos, tea, cutting);
		level.setBlockAndUpdate(pos, tea.getStateForAge(tea.getMaxAge()));
		helper.useBlock(relative, player);
		helper.useBlock(relative, player);
		List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos));
		helper.assertTrue(drops.size() == 2 && count(drops, cutting) == 1 && count(drops, YearEchoItems.TEA_LEAF.get()) == 2,
				"Picking twice duplicated tea");
		List<ItemStack> stripped = Block.getDrops(level.getBlockState(pos), level, pos, null);
		helper.assertTrue(stripped.size() == 1 && stripped.get(0).is(cutting), "Picked tea still drops leaves");
		drops.forEach(ItemEntity::discard);
		level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
	}

	private static void checkSpruce(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
		// LegacyRandomSource's first nextInt(20) is 0 for seed 0, and 5 for seed 1.
		checkSpruceLoot(helper, player, pos, ItemStack.EMPTY, 0L, 1);
		checkSpruceLoot(helper, player, pos, ItemStack.EMPTY, 1L, 0);
		checkSpruceLoot(helper, player, pos, new ItemStack(Items.SHEARS), 0L, 0);
		checkRepeatedEvent(helper, player, pos);
		helper.assertTrue(player.setGameMode(GameType.CREATIVE) && player.isCreative() && player.getAbilities().instabuild,
				"Creative control did not switch game mode");
		checkSpruceLoot(helper, player, pos, ItemStack.EMPTY, 0L, 0);
	}

	private static void checkSpruceLoot(GameTestHelper helper, ServerPlayer player, BlockPos pos, ItemStack tool, long seed, int expected) {
		ServerLevel level = helper.getLevel();
		player.getRandom().setSeed(seed);
		Block.dropResources(Blocks.SPRUCE_LEAVES.defaultBlockState(), level, pos, null, player, tool);
		List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos));
		helper.assertTrue(count(drops, YearEchoItems.PINE_NUTS.get()) == expected,
				"Wrong pine nut count for " + player.gameMode() + ", tool " + tool + ", seed " + seed);
		if (tool.is(Items.SHEARS)) {
			helper.assertTrue(count(drops, Items.SPRUCE_LEAVES) == 1, "Sheared spruce leaves lost");
		}
		drops.forEach(ItemEntity::discard);
	}

	private static void checkRepeatedEvent(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
		ServerLevel level = helper.getLevel();
		List<ItemEntity> drops = new ArrayList<>();
		ItemEntity original = new ItemEntity(level, 0, 0, 0, new ItemStack(Items.STICK));
		drops.add(original);
		BlockDropsEvent event = new BlockDropsEvent(level, pos, Blocks.SPRUCE_LEAVES.defaultBlockState(), null, drops, player, ItemStack.EMPTY);
		player.getRandom().setSeed(0L);
		NeoForge.EVENT_BUS.post(event);
		helper.assertTrue(drops.contains(original), "Vanilla spruce drops lost");
		helper.assertTrue(count(drops, YearEchoItems.PINE_NUTS.get()) == 1, "Spruce event produced no nuts");
		player.getRandom().setSeed(0L);
		IngredientCrops.spruceDrops(event);
		helper.assertTrue(drops.size() == 2 && count(drops, YearEchoItems.PINE_NUTS.get()) == 1, "Duplicate pine nuts");
	}
}
