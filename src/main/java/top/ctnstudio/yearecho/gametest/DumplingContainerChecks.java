package top.ctnstudio.yearecho.gametest;

import net.minecraft.nbt.NbtOps;
import top.ctnstudio.yearecho.food.Dumplings;
import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import top.ctnstudio.yearecho.food.KitchenData;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.world.item.festival.LanternRiddleItem;
import top.ctnstudio.yearecho.world.item.festival.RedEnvelopeItem;

/** 真实陶罐交互、追踪包切换与嵌套物品流的守恒回归。 */
final class DumplingContainerChecks {
	static void verify(ServerLevel level, BlockPos pos, ServerPlayer player) {
		checkSingle(level, player);
		checkBundle(level);
		ItemStack nested = checkTracking(level);
		if (!level.isEmptyBlock(pos)) throw new AssertionError("Pot space occupied");
		BlockState state = Blocks.DECORATED_POT.defaultBlockState();
		level.setBlockAndUpdate(pos, state);
		DecoratedPotBlockEntity pot = (DecoratedPotBlockEntity) level.getBlockEntity(pos);
		try {
			checkDeposit(level, pos, player, pot);
			checkUpdate(level, pot, new DecoratedPotBlockEntity(pos, state), nested);
		} finally {
			pot.setTheItem(ItemStack.EMPTY);
			level.removeBlock(pos, false);
		}
	}

	private static void checkDeposit(ServerLevel level, BlockPos pos, ServerPlayer player, DecoratedPotBlockEntity pot) {
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
		BlockState state = level.getBlockState(pos);
		ItemStack source = VanillaDumplingChecks.pair();
		player.setItemInHand(InteractionHand.MAIN_HAND, source);
		pot.setTheItem(new ItemStack(Items.STONE));
		ItemStack before = source.copy();
		state.useItemOn(source, level, player, InteractionHand.MAIN_HAND, hit);
		if (!ItemStack.matches(before, source) || !pot.getTheItem().is(Items.STONE)) throw new AssertionError("Pot refusal");
		pot.setTheItem(ItemStack.EMPTY);
		state.useItemOn(source, level, player, InteractionHand.MAIN_HAND, hit);
		if (source.getCount() != 1 || pot.getTheItem().getCount() != 1) throw new AssertionError("Pot split");
		VanillaDumplingChecks.checkPair(level, "pot split", source, pot.getTheItem());
		state.useItemOn(source, level, player, InteractionHand.MAIN_HAND, hit);
		if (!source.isEmpty()) throw new AssertionError("Pot did not accept second dumpling");
		VanillaDumplingChecks.checkPair(level, "pot merge", pot.getTheItem());
		ItemStack first = pot.splitTheItem(1);
		VanillaDumplingChecks.checkPair(level, "pot withdrawal", first, pot.getTheItem());
	}

	private static void checkUpdate(ServerLevel level, DecoratedPotBlockEntity pot, DecoratedPotBlockEntity view, ItemStack nested) {
		for (ItemStack stack : List.of(new ItemStack(Items.APPLE), nested, new ItemStack(Items.STONE), VanillaDumplingChecks.pair())) {
			pot.setTheItem(stack);
			CompoundTag saved = pot.saveWithoutMetadata(level.registryAccess());
			CompoundTag update = pot.getUpdatePacket().getTag();
			view.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), update));
			if (stack.is(Items.APPLE) || stack.is(Items.STONE)) {
				if (!ItemStack.matches(stack, view.getTheItem())) throw new AssertionError("Ordinary pot item lost");
			} else {
				if (!view.getTheItem().isEmpty() || update.contains("item")) {
					throw new AssertionError("Pot leaked contents or retained previous item");
				}
			}
			if (!saved.equals(pot.saveWithoutMetadata(level.registryAccess()))) throw new AssertionError("Pot persistence changed");
			pot.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
			if (!saved.equals(pot.saveWithoutMetadata(level.registryAccess()))) throw new AssertionError("Pot reload changed stack");
			if (stack.is(YearEchoItems.RAW_DUMPLING.get())) {
				VanillaDumplingChecks.checkPair(level, "pot reload", pot.getTheItem());
			}
		}
	}

	private static void checkSingle(ServerLevel level, ServerPlayer player) {
		ItemStack raw = new ItemStack(YearEchoItems.RAW_DUMPLING.get());
		KitchenData.pack(raw, List.of(new ItemStack(Items.CARROT)));
		KitchenData.mark(raw, player.getUUID());
		for (ItemStack unit : List.of(raw, Dumplings.cook(raw, level))) {
			ItemStack old = unit.copy();
			old.remove(YearEchoDataComponents.DUMPLING_MAKER.get());
			CustomData.update(DataComponents.CUSTOM_DATA, old, tag -> tag.putString("yearecho:diner", player.getUUID().toString()));
			for (ItemStack source : List.of(unit, old)) {
				ItemStack stored = ItemStack.CODEC.parse(level.registryAccess().createSerializationContext(NbtOps.INSTANCE),
						ItemStack.CODEC.encodeStart(level.registryAccess().createSerializationContext(NbtOps.INSTANCE), source).getOrThrow()).getOrThrow();
				ItemStack remote = transmit(level, stored);
				if (!player.getUUID().equals(KitchenData.person(stored)) || KitchenData.contents(stored).size() != 1
						|| KitchenData.person(remote) != null || !KitchenData.contents(remote).isEmpty()
						|| remote.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).contains("yearecho:diner")) {
					throw new AssertionError("Single dumpling persistence or privacy failure");
				}
			}
		}
	}

	private static void checkBundle(ServerLevel level) {
		BundleContents.Mutable contents = new BundleContents.Mutable(BundleContents.EMPTY);
		contents.tryInsert(new ItemStack(Items.STONE, 63));
		ItemStack source = VanillaDumplingChecks.pair();
		if (contents.tryInsert(source) != 1 || source.getCount() != 1) throw new AssertionError("Bundle partial insertion");
		ItemStack left = source.copy();
		if (contents.tryInsert(source) != 0 || !ItemStack.matches(left, source)) throw new AssertionError("Bundle refusal");
		ItemStack received = contents.toImmutable().itemCopyStream().filter(item -> item.is(YearEchoItems.RAW_DUMPLING.get()))
				.findFirst().orElseThrow();
		VanillaDumplingChecks.checkPair(level, "bundle", source, received);
	}

	private static ItemStack checkTracking(ServerLevel level) {
		ItemStack bundle = new ItemStack(Items.BUNDLE);
		BundleContents.Mutable contents = new BundleContents.Mutable(BundleContents.EMPTY);
		contents.tryInsert(VanillaDumplingChecks.pair());
		bundle.set(DataComponents.BUNDLE_CONTENTS, contents.toImmutable());
		ItemStack letter = RedEnvelopeItem.seal(new ItemStack(YearEchoItems.RED_ENVELOPE.get()), new ItemStack(Items.EMERALD), "gift");
		ItemStack paper = new ItemStack(YearEchoItems.LANTERN_RIDDLE.get());
		CustomData.update(YearEchoDataComponents.PRIVATE_PAPER.get(), paper, tag -> tag.putString("yearecho_riddle", "answer"));
		ItemStack box = new ItemStack(Items.SHULKER_BOX);
		box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(bundle, letter, paper)));
		ItemStack original = box.copy();
		ItemContainerContents visible = transmit(level, box).get(DataComponents.CONTAINER);
		List<ItemStack> items = visible.allItemsCopyStream().toList();
		ItemStack food = items.get(0).get(DataComponents.BUNDLE_CONTENTS).itemCopyStream().findFirst().orElseThrow();
		if (food.getCount() != 2 || !KitchenData.contents(food).isEmpty() || !RedEnvelopeItem.sealed(items.get(1))
				|| !RedEnvelopeItem.gift(items.get(1)).isEmpty() || !LanternRiddleItem.written(items.get(2))
				|| !items.get(2).get(YearEchoDataComponents.PRIVATE_PAPER.get()).copyTag().isEmpty()) {
			throw new AssertionError("Nested item privacy or public appearance changed");
		}
		if (!ItemStack.matches(original, box)) throw new AssertionError("Tracking changed server box");
		ItemStack normal = new ItemStack(Items.SHULKER_BOX);
		normal.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.APPLE, 3))));
		if (!ItemStack.matches(normal, transmit(level, normal))) throw new AssertionError("Normal box changed");
		return box;
	}

	private static ItemStack transmit(ServerLevel level, ItemStack stack) {
		RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
		try {
			ItemStack.STREAM_CODEC.encode(buffer, stack);
			return ItemStack.STREAM_CODEC.decode(buffer);
		} finally {
			buffer.release();
		}
	}
}
