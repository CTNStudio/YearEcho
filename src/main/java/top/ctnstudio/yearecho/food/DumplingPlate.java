package top.ctnstudio.yearecho.food;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.world.block.festival.FeastBlock;
import top.ctnstudio.yearecho.world.blockentity.festival.PorcelainPlateBlockEntity;
import top.ctnstudio.yearecho.world.blockentity.festival.ServingBlockEntity;

public final class DumplingPlate {
	public static final int LIMIT = 20;

	private DumplingPlate() {}

	public static boolean accepts(ItemStack held) {
		return held.is(YearEchoItems.PORCELAIN_PLATE.get())
				|| held.is(YearEchoItems.DUMPLING_PLATE.get()) && KitchenData.servings(held, LIMIT) < LIMIT;
	}

	public static List<ItemStack> portions(ItemStack stack, int count) {
		List<ItemStack> items = new ArrayList<ItemStack>();
		for (ItemStack item : KitchenData.contents(stack)) {
			if (item.is(YearEchoItems.DUMPLING.get()) && items.size() < count) {
				items.add(item);
			}
		}
		while (items.size() < count) {
			items.add(new ItemStack(YearEchoItems.DUMPLING.get()));
		}
		return items;
	}

	public static ItemStack plate(List<ItemStack> items) {
		ItemStack plate = new ItemStack(YearEchoItems.DUMPLING_PLATE.get());
		KitchenData.pack(plate, items);
		KitchenData.portions(plate, items.size());
		return plate;
	}

	public static void fill(ServerPlayer player, InteractionHand hand, ItemStack held, List<ItemStack> batch) {
		int count = held.is(YearEchoItems.DUMPLING_PLATE.get()) ? KitchenData.servings(held, LIMIT) : 0;
		List<ItemStack> items = portions(held, count);
		while (!batch.isEmpty() && batch.get(0).is(YearEchoItems.DUMPLING.get()) && items.size() < LIMIT) {
			ItemStack stack = batch.get(0);
			items.add(stack.split(1));
			if (stack.isEmpty()) {
				batch.remove(0);
			}
		}
		if (held.getCount() == 1) {
			player.setItemInHand(hand, plate(items));
		} else {
			held.shrink(1);
			player.getInventory().placeItemBackInInventory(plate(items));
		}
	}

	public static boolean use(Level level, BlockPos pos, Player player, ItemStack held) {
		BlockState state = level.getBlockState(pos);
		boolean adding = held.is(YearEchoItems.DUMPLING.get());
		if (!level.mayInteract(player, pos) || player.isSpectator()) return false;
		if (state.is(YearEchoBlocks.PORCELAIN_PLATE.get()) && adding
				&& level.getBlockEntity(pos) instanceof PorcelainPlateBlockEntity plate && plate.isEmpty()) {
			if (level.isClientSide()) return true;
			return start(level, pos, held, player);
		}
		if (!state.is(YearEchoBlocks.DUMPLING_PLATE.get()) || !(state.getBlock() instanceof FeastBlock dish)) return false;
		if (!adding && !held.isEmpty()) return false;
		if (level.isClientSide()) return true;
		if (!(level.getBlockEntity(pos) instanceof ServingBlockEntity entity)) return false;
		int count = state.getValue(dish.portions());
		List<ItemStack> items = portions(entity.serving(), count);
		if (adding) {
			if (count == LIMIT) return true;
			if (!level.setBlockAndUpdate(pos, state.setValue(dish.portions(), count + 1))) return true;
			items.add(DumplingStack.take(held, player));
			entity.remember(plate(items));
			return true;
		}
		BlockState next = count > 1 ? state.setValue(dish.portions(), count - 1) : YearEchoBlocks.PORCELAIN_PLATE.get().defaultBlockState();
		if (!level.setBlockAndUpdate(pos, next)) return true;
		ItemStack selected = items.remove(player.getRandom().nextInt(count));
		if (!items.isEmpty()) {
			entity.remember(plate(items));
		}
		if (player.isShiftKeyDown()) {
			player.getInventory().placeItemBackInInventory(selected);
		} else {
			selected.finishUsingItem(level, player);
		}
		return true;
	}

	private static boolean start(Level level, BlockPos pos, ItemStack held, Player player) {
		FeastBlock dish = (FeastBlock) YearEchoBlocks.DUMPLING_PLATE.get();
		BlockState state = dish.defaultBlockState().setValue(dish.portions(), 1);
		if (!level.setBlockAndUpdate(pos, state)) return true;
		if (level.getBlockEntity(pos) instanceof ServingBlockEntity entity) {
			entity.remember(plate(List.of(DumplingStack.take(held, player))));
		}
		return true;
	}
}
