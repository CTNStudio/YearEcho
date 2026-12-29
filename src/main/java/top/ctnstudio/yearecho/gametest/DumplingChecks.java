package top.ctnstudio.yearecho.gametest;

import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.food.KitchenContents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import java.util.List;
import java.util.UUID;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.common.advancement.FestivalCatalogue;
import top.ctnstudio.yearecho.food.DumplingStack;
import top.ctnstudio.yearecho.food.Dumplings;
import top.ctnstudio.yearecho.food.KitchenData;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.world.blockentity.festival.PorcelainPlateBlockEntity;

final class DumplingChecks {
	private DumplingChecks() {}

	static void verify(GameTestHelper helper, BlockPos pos, ServerPlayer diner, ItemStack own) {
		ServerLevel level = helper.getLevel();
		ServerPlayer maker = secondPlayer(helper);
		maker.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
		try {
			ItemStack vegetable = raw(diner, Items.CARROT);
			ItemStack coin = raw(maker, YearEchoItems.COPPER_COIN.get());
			ItemStack mixed = merge(vegetable, coin);
			checkPair(mixed, diner.getUUID(), maker.getUUID(), "merge");
			checkValues(mixed);
			checkRollback(mixed);
			checkSplit(mixed);
			checkTransfers(mixed);
			checkNarrowSlot(mixed, diner.getUUID(), maker.getUUID());
			checkPlate(level, pos, diner, maker, mixed);
			checkDrag(diner, maker, vegetable, mixed);
			checkPartialPickup(level, maker, vegetable, mixed);
			checkPickup(diner.getInventory(), vegetable, coin);
			checkHopper(level, pos, vegetable, coin);
			checkMeal(level, diner, maker, own, mixed);
		} finally {
			level.getServer().getPlayerList().remove(maker);
		}
	}

	private static ItemStack raw(ServerPlayer maker, Item filling) {
		ItemStack raw = new ItemStack(YearEchoItems.RAW_DUMPLING.get());
		KitchenData.pack(raw, List.of(new ItemStack(filling)));
		KitchenData.mark(raw, maker.getUUID());
		return raw;
	}

	private static ItemStack merge(ItemStack a, ItemStack b) {
		ItemStack combined = a.copy();
		ItemStack source = b.copy();
		require(DumplingStack.move(source, combined, 2, 1) == 1 && source.isEmpty(), "merge did not consume exactly one");
		return combined;
	}

	private static void checkPair(ItemStack mixed, UUID diner, UUID maker, String stage) {
		List<ItemStack> units = DumplingStack.units(mixed);
		require(units.size() == 2, stage + ": wrong mixed count");
		require(units.stream().anyMatch(item -> diner.equals(KitchenData.person(item))
				&& KitchenData.contents(item).get(0).is(Items.CARROT)), stage + ": carrot assigned to wrong maker");
		require(units.stream().anyMatch(item -> maker.equals(KitchenData.person(item))
				&& KitchenData.contents(item).get(0).is(YearEchoItems.COPPER_COIN.get())), stage + ": coin assigned to wrong maker, coins=" + coins(mixed));
	}

	private static void checkNarrowSlot(ItemStack mixed, UUID diner, UUID maker) {
		SimpleContainer box = new SimpleContainer(1);
		Slot slot = new Slot(box, 0, 0, 0) {
			@Override
			public int getMaxStackSize() {
				return 1;
			}
		};
		ItemStack remaining = mixed.copy();
		var units = DumplingStack.units(remaining);
		require(DumplingStack.quickMove(List.of(slot), remaining, 0, 1, false)
				&& remaining.getCount() == 1 && slot.getItem().getCount() == 1, "partial empty slot count");
		require(KitchenData.contents(remaining).size() == 1
				&& KitchenData.seal(units.get(0)).equals(KitchenData.seal(DumplingStack.tail(remaining, 1)))
				&& KitchenData.seal(units.get(1)).equals(KitchenData.seal(slot.getItem())), "partial empty slot seals");
		checkPair(merge(remaining, slot.getItem()), diner, maker, "partial empty slot");
	}

	private static void checkTransfers(ItemStack mixed) {
		SimpleContainer box = new SimpleContainer(3);
		Slot first = new Slot(box, 0, 0, 0) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return stack.getCount() > 1;
			}
		};
		ItemStack nearFull = DumplingStack.tail(mixed, 1);
		nearFull.setCount(nearFull.getMaxStackSize() - 1);
		box.setItem(1, nearFull);
		ItemStack source = mixed.copy();
		List<Slot> slots = List.of(first, new Slot(box, 1, 0, 0), new Slot(box, 2, 0, 0));
		require(DumplingStack.quickMove(slots, source, 0, 3, false) && source.isEmpty()
				&& box.getItem(0).isEmpty() && box.getItem(2).getCount() == 1, "quick move did not recheck empty slots");

		ItemStack carried = mixed.copy();
		ItemStack target = DumplingStack.tail(mixed, 1);
		for (ItemStack item : List.of(carried, target)) {
			item.set(DataComponents.CUSTOM_NAME, Component.literal("mixed"));
		}
		ItemStack result = DumplingStack.distributed(carried, target, 0, 2);
		require(KitchenData.seal(result).equals(KitchenData.seal(target)), "drag changed the destination seal");
		ItemStack denied = mixed.copy();
		denied.setCount(1);
		box.setItem(0, denied.copy());
		require(!DumplingStack.quickMove(slots, denied, 0, 1, false)
				&& denied.getCount() == 1 && box.getItem(0).getCount() == 1, "quick move ignored slot admission");
		box.setItem(2, ItemStack.EMPTY);
		require(DumplingStack.quickMove(slots, denied, 2, 3, false) && denied.isEmpty() && box.getItem(2).getCount() == 1, "quick move result disagrees");
		require(result.getCount() == 2 && result.getHoverName().getString().equals("mixed")
				&& KitchenData.seal(DumplingStack.tail(result, 1)).equals(KitchenData.seal(DumplingStack.tail(carried, 1))),
				"named outer shell rejected inner unit");
	}

	private static void checkRollback(ItemStack mixed) {
		SimpleContainer box = new SimpleContainer(1);
		box.setItem(0, mixed.copy());
		var handler = VanillaContainerWrapper.of(box);
		var resource = handler.getResource(0);
		ItemStack first = DumplingStack.units(mixed).get(0);
		ItemStack last = DumplingStack.tail(mixed, 1);
		require(handler.getAmountAsLong(0) == 1 && ItemStack.matches(resource.toStack(), last), "wrong visible unit");
		try (var transaction = Transaction.openRoot()) {
			require(handler.extract(0, resource, 2, transaction) == 1, "transaction did not limit to one key");
			require(KitchenData.contents(box.getItem(0)).size() == 1
					&& ItemStack.matches(handler.getResource(0).toStack(), first), "transaction retained the taken unit");
		}
		require(ItemStack.matches(box.getItem(0), mixed), "aborted transfer lost the original contents");
		try (var transaction = Transaction.openRoot()) {
			int taken = handler.extract(0, resource, 1, transaction);
			require(taken == 1 && ItemStack.matches(resource.toStack(taken), last), "wrong delivered tail");
			require(handler.extract(0, resource, 1, transaction) == 0, "stale resource extracted another unit");
			transaction.commit();
		}
		require(box.getItem(0).getCount() == 1 && KitchenData.contents(box.getItem(0)).size() == 1
				&& ItemStack.matches(DumplingStack.tail(box.getItem(0), 1), first), "wrong remaining unit");
		try (var transaction = Transaction.openRoot()) {
			var next = handler.getResource(0);
			int taken = handler.extract(0, next, 1, transaction);
			require(taken == 1 && ItemStack.matches(next.toStack(taken), first), "wrong second delivery");
			transaction.commit();
		}
		require(box.getItem(0).isEmpty(), "second transfer left a ghost item");
	}

	private static void checkValues(ItemStack mixed) {
		var type = YearEchoDataComponents.DUMPLING_CONTENTS.get();
		List<ItemStack> units = KitchenData.contents(mixed);
		ItemStack independent = mixed.copy();
		KitchenContents value = new KitchenContents(units);
		independent.set(type, value);
		require(value.equals(mixed.get(type)) && value.hashCode() == mixed.get(type).hashCode()
				&& ItemStack.matches(independent, mixed)
				&& ItemStack.hashItemAndComponents(independent) == ItemStack.hashItemAndComponents(mixed),
				"independent contents lost value equality");
		units.get(0).setCount(3);
		value.copies().get(1).setCount(4);
		require(value.copies().stream().allMatch(unit -> unit.getCount() == 1), "contents exposed a mutable unit");

		List<ItemStack> changed = value.copies();
		independent.set(type, new KitchenContents(List.of(changed.get(1), changed.get(0))));
		require(!ItemStack.matches(independent, mixed), "ignored order");
		KitchenData.mark(changed.get(0), KitchenData.person(changed.get(1)));
		independent.set(type, new KitchenContents(changed));
		require(!ItemStack.matches(independent, mixed), "ignored maker");
		changed = value.copies();
		KitchenData.pack(changed.get(0), KitchenData.contents(changed.get(0)));
		independent.set(type, new KitchenContents(changed));
		require(!ItemStack.matches(independent, mixed), "ignored seal");
	}

	private static void checkSplit(ItemStack mixed) {
		ItemStack temporary = mixed.copy();
		temporary.shrink(1);
		temporary.grow(1);
		require(ItemStack.matches(temporary, mixed), "temporary count rollback lost units");
		temporary.shrink(1);
		temporary.setCount(mixed.getCount());
		require(ItemStack.matches(temporary, mixed), "restored count changed order or author");
		ItemStack rest = mixed.copy();
		ItemStack single = rest.split(1);
		require(KitchenData.contents(rest).size() == 1, "split retained hidden tail");
		ItemStack regrown = rest.copy();
		regrown.grow(1);
		require(KitchenData.contents(regrown).size() == 1
				&& KitchenData.contents(regrown.split(1)).isEmpty(), "growth revived removed filling");
		ItemStack repeated = mixed.copy();
		String firstSeal = KitchenData.seal(repeated.split(1));
		require(KitchenData.contents(repeated).size() == 1 && !firstSeal.equals(KitchenData.seal(repeated.split(1)))
				&& repeated.isEmpty(), "consecutive split changed unit");

		require(!KitchenData.seal(single).equals(KitchenData.seal(DumplingStack.tail(rest, 1))), "split duplicated filling");
		String seal = KitchenData.seal(single);
		require(DumplingStack.move(single, rest, 1, 1) == 0 && seal.equals(KitchenData.seal(single)), "rejected move changed unit");
		ItemStack source = mixed.copy();
		require(DumplingStack.move(source, rest, 2, 2) == 1 && source.getCount() == 1, "partial acceptance");
		require(seal.equals(KitchenData.seal(rest.split(1))), "partial move changed filling");
		require(!seal.equals(KitchenData.seal(source.split(1))), "partial move duplicated filling");
	}

	private static void checkPlate(ServerLevel level, BlockPos pos, ServerPlayer diner, ServerPlayer maker, ItemStack mixed) {
		ItemStack old = diner.getMainHandItem();
		BlockHitResult hit = new BlockHitResult(pos.getCenter(), Direction.UP, pos, false);
		BlockState state = YearEchoBlocks.PORCELAIN_PLATE.get().defaultBlockState();
		level.setBlockAndUpdate(pos, state);
		PorcelainPlateBlockEntity plate = (PorcelainPlateBlockEntity) level.getBlockEntity(pos);
		try {
			ItemStack held = mixed.copy();
			maker.setItemInHand(InteractionHand.MAIN_HAND, held);
			state.useItemOn(held, level, maker, InteractionHand.MAIN_HAND, hit);
			require(!plate.isEmpty() && held.getCount() == 1, "raw display quantity");
			String seal = KitchenData.seal(held);
			state.useItemOn(held, level, maker, InteractionHand.MAIN_HAND, hit);
			require(held.getCount() == 1 && seal.equals(KitchenData.seal(held)), "occupied display rerolled");
			plate.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), plate.saveWithoutMetadata(level.registryAccess())));
			CompoundTag payload = plate.getUpdatePacket().getTag();
			String data = payload.toString();
			require(!data.contains("dumpling_contents") && !data.contains("yearecho:diner")
					&& !data.contains("copper_coin") && !data.contains("carrot") && !data.contains("yearecho:seal"), "plate leaked filling");
			diner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			state.useWithoutItem(level, diner, hit);
			require(plate.isEmpty() && !diner.getMainHandItem().isEmpty(), "other player could not take raw dumpling");
			ItemStack cooked = Dumplings.cook(diner.getMainHandItem(), level);
			ItemStack left = Dumplings.cook(DumplingStack.tail(held, 1), level);
			checkPair(merge(cooked, left), diner.getUUID(), maker.getUUID(), "display");
		} finally {
			diner.setItemInHand(InteractionHand.MAIN_HAND, old);
			maker.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			level.removeBlock(pos, false);
		}
	}

	private static void checkDrag(ServerPlayer diner, ServerPlayer maker, ItemStack vegetable, ItemStack mixed) {
		SimpleContainer chest = new SimpleContainer(27);
		ChestMenu first = ChestMenu.threeRows(71, maker.getInventory(), chest);
		ChestMenu second = ChestMenu.threeRows(72, diner.getInventory(), chest);
		for (int scenario = 0; scenario < 4; scenario++) {
			int mode = scenario % 2;
			// 后续阶段改报创造填满时，仍必须使用开始阶段已验证的真实模式。
			int reported = scenario >= 2 ? 2 : mode;
			ItemStack four = mixed.copy();
			require(DumplingStack.move(mixed.copy(), four, 4, 2) == 2, "cannot prepare four dumplings");
			first.setCarried(four);
			chest.setItem(0, vegetable.copy());
			chest.setItem(1, ItemStack.EMPTY);
			drag(first, maker, -999, 0, mode);
			drag(first, maker, 0, 1, reported);
			drag(first, maker, 1, 1, reported);
			drag(first, maker, -999, 2, reported);
			int added = mode == 0 ? 2 : 1;
			ItemStack left = second.getSlot(0).getItem();
			ItemStack right = second.getSlot(1).getItem();
			require(left.getCount() == added + 1 && right.getCount() == added
					&& first.getCarried().getCount() == 4 - 2 * added, "drag amount changed");
			ItemStack remainder = first.getCarried();
			require(remainder.isEmpty() || KitchenData.contents(remainder).size() == remainder.getCount(),
					"drag retained allocated units");
			checkUnits(diner, maker, left, right, remainder);
			first.setCarried(ItemStack.EMPTY);
		}

		first.setCarried(mixed.copy());
		drag(first, maker, -999, 0, 1);
		drag(first, maker, 2, 1, 1);
		drag(first, maker, -999, 0, 1);
		require(chest.getItem(2).isEmpty() && first.getCarried().getCount() == 2, "cancelled drag placed items");
		drag(first, maker, -999, 0, 1);
		drag(first, maker, 2, 1, 1);
		first.removed(maker);
		require(chest.getItem(2).isEmpty() && first.getCarried().isEmpty(), "close committed a drag");
		checkPair(maker.getInventory().removeItem(0, 2), diner.getUUID(), maker.getUUID(), "close");
		second.removed(diner);
	}

	private static void drag(ChestMenu menu, ServerPlayer player, int slot, int phase, int mode) {
		menu.clicked(slot, AbstractContainerMenu.getQuickcraftMask(phase, mode), ContainerInput.QUICK_CRAFT, player);
	}

	private static void checkUnits(ServerPlayer diner, ServerPlayer maker, ItemStack... stacks) {
		int carrots = 0;
		int coins = 0;
		for (ItemStack stack : stacks) {
			for (ItemStack unit : DumplingStack.units(stack)) {
				ItemStack filling = KitchenData.contents(unit).get(0);
				if (filling.is(Items.CARROT) && diner.getUUID().equals(KitchenData.person(unit))) {
					carrots++;
				}
				if (filling.is(YearEchoItems.COPPER_COIN.get()) && maker.getUUID().equals(KitchenData.person(unit))) {
					coins++;
				}
			}
		}
		require(carrots == 3 && coins == 2, "drag changed author or filling");
	}

	private static void checkPartialPickup(ServerLevel level, ServerPlayer maker, ItemStack vegetable, ItemStack mixed) {
		Inventory inventory = maker.getInventory();
		int capacity = vegetable.getMaxStackSize();
		for (int i = 0; i < 36; i++) {
			inventory.setItem(i, new ItemStack(Items.STONE, 64));
		}
		try {
			inventory.setItem(8, vegetable.copyWithCount(capacity - 1));
			ItemEntity ground = new ItemEntity(level, maker.getX(), maker.getY(), maker.getZ(), mixed.copy());
			ground.setNoPickUpDelay();
			ground.playerTouch(maker);
			ItemStack source = ground.getItem();
			require(source.getCount() == 1 && coins(source) == 0 && KitchenData.contents(source).size() == 1, "partial pickup source");
			ItemStack target = inventory.getItem(8);
			require(target.getCount() == capacity && coins(target) == 1, "partial pickup target");
			ground.playerTouch(maker);
			require(ground.getItem() == source && source.getCount() == 1, "full inventory consumed source");
			ground.discard();
		} finally {
			for (int i = 0; i < 36; i++) {
				inventory.setItem(i, ItemStack.EMPTY);
			}
		}
	}

	private static void checkPickup(Inventory inventory, ItemStack vegetable, ItemStack coin) {
		require(ItemEntity.areMergable(vegetable, coin), "dropped stacks incompatible");
		ItemStack incoming = coin.copy();
		ItemStack ground = ItemEntity.merge(vegetable, incoming, 64);
		require(incoming.isEmpty() && ground.getCount() == 2, "ground merge");
		inventory.setItem(8, vegetable.copy());
		require(inventory.add(ground) && ground.isEmpty(), "failed pickup");
		ItemStack stored = inventory.removeItem(8, 3);
		require(stored.getCount() == 3 && coins(stored) == 1, "pickup changed coin count");

		ItemStack direct = merge(vegetable, coin);
		String seal = KitchenData.seal(direct);
		ItemStack full = vegetable.copyWithCount(vegetable.getMaxStackSize() - 1);
		inventory.setItem(8, full);
		inventory.add(8, direct);
		require(direct.getCount() == 1 && KitchenData.contents(direct).size() == 1
				&& KitchenData.seal(direct).equals(seal) && coins(direct) == 0
				&& coins(inventory.getItem(8)) == 1, "direct slot insertion retained a transferred unit");
		inventory.setItem(8, ItemStack.EMPTY);
	}

	private static int coins(ItemStack stack) {
		return (int) DumplingStack.units(stack).stream().flatMap(item -> KitchenData.contents(item).stream())
				.filter(item -> item.is(YearEchoItems.COPPER_COIN.get())).count();
	}

	private static void checkHopper(ServerLevel level, BlockPos pos, ItemStack vegetable, ItemStack coin) {
		require(level.isEmptyBlock(pos) && level.isEmptyBlock(pos.above()), "occupied hopper test position");
		level.setBlockAndUpdate(pos, Blocks.HOPPER.defaultBlockState());
		level.setBlockAndUpdate(pos.below(), Blocks.BARREL.defaultBlockState());
		level.setBlockAndUpdate(pos.above(), Blocks.BARREL.defaultBlockState());
		HopperBlockEntity hopper = (HopperBlockEntity) level.getBlockEntity(pos);
		Container bottom = (Container) level.getBlockEntity(pos.below());
		Container top = (Container) level.getBlockEntity(pos.above());
		try {
			TransferResourceChecks.verify(hopper, merge(vegetable, coin));
			hopper.setItem(0, merge(vegetable, coin));
			bottom.setItem(0, vegetable.copy());
			top.setItem(0, coin.copy());
			HopperBlockEntity.pushItemsTick(level, pos, level.getBlockState(pos), hopper);
			require(bottom.getItem(0).getCount() == 2 && coins(bottom.getItem(0)) == 1, "hopper push changed payload");
			require(top.getItem(0).isEmpty() && hopper.getItem(0).getCount() == 2 && coins(hopper.getItem(0)) == 1,
					"hopper pull changed payload");
			for (int n = 0; n < hopper.getContainerSize(); n++) {
				hopper.setItem(n, new ItemStack(Items.STONE, 64));
			}
			top.setItem(0, merge(vegetable, coin));
			String before = KitchenData.seal(top.getItem(0));
			require(!HopperBlockEntity.suckInItems(level, hopper), "full hopper accepted item");
			require(before.equals(KitchenData.seal(top.getItem(0))) && top.getItem(0).getCount() == 2
					&& coins(top.getItem(0)) == 1, "failed pull rerolled or lost filling");
		} finally {
			top.clearContent();
			bottom.clearContent();
			hopper.clearContent();
			level.removeBlock(pos.above(), false);
			level.removeBlock(pos, false);
			level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
		}
	}

	private static void checkMeal(ServerLevel level, ServerPlayer diner, ServerPlayer maker, ItemStack own, ItemStack mixed) {
		int before = diner.getInventory().countItem(YearEchoItems.COPPER_COIN.get());
		Dumplings.cook(own, level).finishUsingItem(level, diner);
		require(!done(diner) && !done(maker), "own coin awarded shared achievement");
		List<ItemStack> raw = DumplingStack.units(mixed);
		ItemStack cooked = merge(Dumplings.cook(raw.get(0), level), Dumplings.cook(raw.get(1), level));
		checkPair(cooked, diner.getUUID(), maker.getUUID(), "cook");
		cooked.finishUsingItem(level, diner);
		cooked.finishUsingItem(level, diner);
		require(cooked.isEmpty() && diner.getInventory().countItem(YearEchoItems.COPPER_COIN.get()) == before + 2, "coin conservation");
		require(done(diner) && done(maker), "shared achievement not credited to both");
		for (int slot = 0; slot < 36; slot++) {
			diner.getInventory().setItem(slot, ItemStack.EMPTY);
		}
	}

	private static boolean done(ServerPlayer player) {
		AdvancementHolder advancement = player.level().getServer().getAdvancements()
				.get(YearEcho.id(FestivalCatalogue.entry(39).path()));
		return advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone();
	}

	private static ServerPlayer secondPlayer(GameTestHelper helper) {
		return FestivalGameTests.survivalPlayer(helper);
	}

	private static void require(boolean ok, String message) {
		if (!ok) throw new AssertionError(message);
	}
}
