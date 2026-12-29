package top.ctnstudio.yearecho.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.FrontAndTop;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.decoration.GlowItemFrame;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrafterBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.CrafterBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import top.ctnstudio.yearecho.food.DumplingStack;
import top.ctnstudio.yearecho.food.Dumplings;
import top.ctnstudio.yearecho.food.KitchenData;
import top.ctnstudio.yearecho.registry.YearEchoItems;

/** 每次从同一对异馅异作者的生饺开始，核对取出物、余量和再次煮熟后的归属。 */
final class VanillaDumplingChecks {
	private static final UUID COOK = new UUID(1, 1);
	private static final UUID GUEST = new UUID(2, 2);

	static void verify(GameTestHelper helper, BlockPos pos, ServerPlayer player) {
		ServerLevel level = helper.getLevel();
		Inventory inventory = player.getInventory();
		List<ItemStack> before = new ArrayList<>();
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			before.add(inventory.getItem(i).copy());
		}
		try {
			inventory.clearContent();
			checkAllay(level, player);
			inventory.clearContent();
			checkFrame(level, pos, player, new ItemFrame(level, pos, Direction.NORTH));
			checkFrame(level, pos, player, new GlowItemFrame(level, pos, Direction.NORTH));
			inventory.clearContent();
			checkEnchant(level, pos, player);
			checkDropper(level, pos);
			checkCrafter(level, pos);
			DumplingContainerChecks.verify(level, pos, player);
		} finally {
			for (int i = 0; i < before.size(); i++) {
				inventory.setItem(i, before.get(i));
			}
		}
	}

	static ItemStack pair() {
		ItemStack stack = raw(COOK, Items.CARROT);
		ItemStack coin = raw(GUEST, YearEchoItems.COPPER_COIN.get());
		if (DumplingStack.move(coin, stack, 2, 1) != 1) throw new AssertionError("Could not merge fillings");
		return stack;
	}

	private static ItemStack raw(UUID maker, Item filling) {
		ItemStack raw = new ItemStack(YearEchoItems.RAW_DUMPLING.get());
		KitchenData.mark(raw, maker);
		KitchenData.pack(raw, List.of(new ItemStack(filling)));
		return raw;
	}

	static void checkPair(ServerLevel level, String stage, ItemStack... stacks) {
		List<ItemStack> units = new ArrayList<>();
		for (ItemStack stack : stacks) {
			if (stack.isEmpty()) continue;
			if (!stack.is(YearEchoItems.RAW_DUMPLING.get())) throw new AssertionError(stage + " wrong item");
			units.addAll(DumplingStack.units(stack));
		}
		if (units.size() != 2) throw new AssertionError(stage + " wrong quantity");
		checkOwners(units, stage);
		checkOwners(units.stream().map(raw -> Dumplings.cook(raw, level)).toList(), stage + " cooked");
	}

	private static void checkOwners(List<ItemStack> units, String stage) {
		if (!units.stream().anyMatch(unit -> matches(unit, COOK, Items.CARROT))
				|| !units.stream().anyMatch(unit -> matches(unit, GUEST, YearEchoItems.COPPER_COIN.get()))) {
			throw new AssertionError(stage + " changed coin, filling or maker");
		}
	}

	private static boolean matches(ItemStack unit, UUID maker, Item filling) {
		List<ItemStack> contents = KitchenData.contents(unit);
		return maker.equals(KitchenData.person(unit)) && contents.size() == 1 && contents.get(0).is(filling);
	}

	private static void checkAllay(ServerLevel level, ServerPlayer player) {
		Allay allay = new Allay(EntityType.ALLAY, level);
		ItemStack offered = pair();
		for (int step = 0; step < 2; step++) {
			player.getInventory().clearContent();
			player.setItemInHand(InteractionHand.MAIN_HAND, offered);
			allay.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
			ItemStack left = player.getMainHandItem();
			if (left.getCount() != 1 || allay.getMainHandItem().getCount() != 1) throw new AssertionError("Allay quantity");
			checkPair(level, "allay", left, allay.getMainHandItem());
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			allay.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
			if (!allay.getMainHandItem().isEmpty()) throw new AssertionError("Allay did not release item");
			Inventory inventory = player.getInventory();
			inventory.setItem(9, left);
			checkInventory(level, inventory, "allay returned");
			offered = inventory.removeItemNoUpdate(9);
			for (int i = 0; i < inventory.getContainerSize(); i++) {
				if (!inventory.getItem(i).isEmpty()) {
					DumplingStack.move(inventory.getItem(i), offered, 2, 1);
				}
			}
			checkPair(level, "allay recombined", offered);
		}
	}

	private static void checkInventory(ServerLevel level, Inventory inventory, String stage) {
		List<ItemStack> values = new ArrayList<>();
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			values.add(inventory.getItem(i));
		}
		checkPair(level, stage, values.toArray(ItemStack[]::new));
	}

	private static void checkFrame(ServerLevel level, BlockPos pos, ServerPlayer player, ItemFrame frame) {
		AABB area = new AABB(pos).inflate(2);
		Set<ItemEntity> before = Set.copyOf(level.getEntitiesOfClass(ItemEntity.class, area));
		player.setItemInHand(InteractionHand.MAIN_HAND, pair());
		frame.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
		ItemStack left = player.getMainHandItem();
		if (left.getCount() != 1 || frame.getItem().getCount() != 1) throw new AssertionError("Frame quantity");
		checkPair(level, "frame", left, frame.getItem());
		ItemStack unchanged = left.copy();
		frame.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
		if (!ItemStack.matches(unchanged, left)) throw new AssertionError("Rotation consumed held item");
		frame.dropItem(level, player);
		List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, area, item -> !before.contains(item)
				&& (item.getItem().is(YearEchoItems.RAW_DUMPLING.get()) || item.getItem().is(Items.ITEM_FRAME)
				|| item.getItem().is(Items.GLOW_ITEM_FRAME)));
		try {
			List<ItemStack> raw = drops.stream().map(ItemEntity::getItem)
					.filter(stack -> stack.is(YearEchoItems.RAW_DUMPLING.get())).toList();
			if (raw.size() != 1) throw new AssertionError("Frame drop missing");
			checkPair(level, "frame drop", left, raw.get(0));
		} finally {
			for (ItemEntity item : drops) {
				item.discard();
			}
		}
	}

	private static void checkEnchant(ServerLevel level, BlockPos pos, ServerPlayer player) {
		Inventory inventory = player.getInventory();
		EnchantmentMenu menu = new EnchantmentMenu(1, inventory, ContainerLevelAccess.create(level, pos));
		inventory.setItem(9, pair());
		menu.quickMoveStack(player, 2);
		ItemStack left = inventory.getItem(9);
		if (left.getCount() != 1 || menu.getSlot(0).getItem().getCount() != 1) throw new AssertionError("Enchant quantity");
		checkPair(level, "enchant", left, menu.getSlot(0).getItem());
		ItemStack before = left.copy();
		menu.quickMoveStack(player, 2);
		if (!ItemStack.matches(before, inventory.getItem(9))) throw new AssertionError("Occupied slot changed source");
		menu.removed(player);
		checkInventory(level, inventory, "enchant closed");
	}

	private static void checkDropper(ServerLevel level, BlockPos pos) {
		if (!level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.above())) throw new AssertionError("Dropper space occupied");
		BlockState state = Blocks.DROPPER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.UP);
		level.setBlockAndUpdate(pos, state);
		level.setBlockAndUpdate(pos.above(), Blocks.BARREL.defaultBlockState());
		Container source = (Container) level.getBlockEntity(pos);
		Container target = (Container) level.getBlockEntity(pos.above());
		try {
			ItemStack mixed = pair();
			source.setItem(0, mixed.copy());
			for (int i = 0; i < target.getContainerSize(); i++) {
				target.setItem(i, new ItemStack(Items.STONE, 64));
			}
			state.tick(level, pos, level.getRandom());
			if (!ItemStack.matches(mixed, source.getItem(0))) throw new AssertionError("Rejected dropper changed stack");
			target.setItem(0, ItemStack.EMPTY);
			state.tick(level, pos, level.getRandom());
			if (source.getItem(0).getCount() != 1 || target.getItem(0).getCount() != 1) throw new AssertionError("Dropper quantity");
			checkPair(level, "dropper", source.getItem(0), target.getItem(0));
		} finally {
			source.clearContent();
			target.clearContent();
			level.removeBlock(pos.above(), false);
			level.removeBlock(pos, false);
		}
	}

	// 普通配方只产一只。直接给原版合成器的输出阶段一对异馅，第二台合成器强制走逐件路径。
	private static void checkCrafter(ServerLevel level, BlockPos pos) {
		if (!level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.above())) {
			throw new AssertionError("Crafter space occupied");
		}
		BlockState state = Blocks.CRAFTER.defaultBlockState().setValue(BlockStateProperties.ORIENTATION, FrontAndTop.UP_NORTH);
		level.setBlockAndUpdate(pos, state);
		level.setBlockAndUpdate(pos.above(), state);
		CrafterBlockEntity source = (CrafterBlockEntity) level.getBlockEntity(pos);
		CrafterBlockEntity target = (CrafterBlockEntity) level.getBlockEntity(pos.above());
		try {
			var dispense = CrafterBlock.class.getDeclaredMethod("dispenseItem", ServerLevel.class, BlockPos.class,
					CrafterBlockEntity.class, ItemStack.class, BlockState.class, RecipeHolder.class);
			dispense.setAccessible(true);
			var recipe = level.getServer().getRecipeManager().getRecipes().stream()
					.filter(holder -> holder.id().toString().contains("yearecho:raw_dumpling")).findFirst().orElseThrow();
			dispense.invoke(Blocks.CRAFTER, level, pos, source, pair(), state, recipe);
			if (target.getItem(0).getCount() != 1 || target.getItem(1).getCount() != 1) {
				throw new AssertionError("Crafter did not distribute one unit per slot");
			}
			checkPair(level, "crafter", target.getItem(0), target.getItem(1));
		} catch (ReflectiveOperationException error) {
			throw new AssertionError("Crafter output invocation failed", error);
		} finally {
			source.clearContent();
			target.clearContent();
			level.removeBlock(pos.above(), false);
			level.removeBlock(pos, false);
		}
	}
}
