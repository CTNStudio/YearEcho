package top.ctnstudio.yearecho.common.gameplay.festival;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.jetbrains.annotations.Nullable;
import top.ctnstudio.yearecho.food.DumplingPlate;
import top.ctnstudio.yearecho.food.Meal;
import top.ctnstudio.yearecho.food.TableDish;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.world.block.festival.FeastBlock;
import top.ctnstudio.yearecho.world.blockentity.festival.PorcelainPlateBlockEntity;
import top.ctnstudio.yearecho.world.blockentity.festival.RuralHearthEntity;

public class KitchenInteraction {
	/** 按灶台、饺子盘、餐具交换和潜行摆放的顺序处理右键，已匹配的交换失败时不再尝试摆放。 */
	public static boolean use(PlayerInteractEvent.RightClickBlock event) {
		Player player = event.getEntity();
		if (player.isSpectator()) return false;

		Level level = event.getLevel();
		BlockPos pos = event.getPos();
		BlockState state = level.getBlockState(pos);
		ItemStack stack = event.getItemStack();
		if (state.is(YearEchoBlocks.RURAL_HEARTH.get()) && level.getBlockEntity(pos) instanceof RuralHearthEntity hearth) {
			return hearth.interact(player, event.getHand(), event.getFace() == state.getValue(BlockStateProperties.HORIZONTAL_FACING));
		}
		if (DumplingPlate.use(level, pos, player, stack)) return true;
		if (stack.is(YearEchoItems.VINEGAR.get()) && state.is(YearEchoBlocks.SAUCE_DISH.get())) {
			return addVinegar(event);
		}
		if (stack.is(YearEchoItems.PORCELAIN_BOWL.get()) && state.getBlock() instanceof FeastBlock dish) {
			ItemStack serving = tea(Meal.of(dish.asItem()));
			if (!serving.isEmpty()) return pourTea(event, state, dish, serving);
		}
		if (event.getFace() != Direction.UP || !player.isShiftKeyDown() || !player.mayBuild()) return false;

		Block target = placementTarget(stack, state);
		return target != null && place(level, pos, player, stack, target.defaultBlockState());
	}

	private static boolean addVinegar(PlayerInteractEvent.RightClickBlock event) {
		BlockState filled = YearEchoBlocks.SAUCE_DISH_WITH_VINEGAR.get().defaultBlockState();
		return exchange(event, filled, new ItemStack(Items.GLASS_BOTTLE));
	}

	private static boolean pourTea(PlayerInteractEvent.RightClickBlock event, BlockState state, FeastBlock dish, ItemStack serving) {
		int count = state.getValue(dish.portions());
		BlockState next = count == 1 ? YearEchoBlocks.TEA_POT.get().defaultBlockState()
				: state.setValue(dish.portions(), count - 1);
		return exchange(event, next, serving);
	}

	private static boolean exchange(PlayerInteractEvent.RightClickBlock event, BlockState next, ItemStack result) {
		Level level = event.getLevel();
		BlockPos pos = event.getPos();
		Player player = event.getEntity();
		if (!level.mayInteract(player, pos)) return false;
		if (!level.isClientSide() && level.setBlockAndUpdate(pos, next)) {
			player.setItemInHand(event.getHand(), ItemUtils.createFilledResult(event.getItemStack(), player, result));
		}
		return true;
	}

	private static @Nullable Block placementTarget(ItemStack stack, BlockState base) {
		TableDish dish = TableDish.of(stack.getItem());
		if (dish != null) return dish.vessel();
		if (stack.is(Items.BOWL)) return YearEchoBlocks.WOODEN_BOWL.get();
		if (stack.is(YearEchoItems.LABA_PORRIDGE.get())) return YearEchoBlocks.LABA_PORRIDGE.get();
		if (stack.is(YearEchoItems.LABA_GARLIC.get())) return YearEchoBlocks.LABA_GARLIC.get();
		if (!stack.is(YearEchoItems.KITCHEN_GOD_CANDY.get())) return null;
		if (base.is(Blocks.SMOKER) || base.is(YearEchoBlocks.KITCHEN_GOD_ALTAR.get())) return null;
		return YearEchoBlocks.KITCHEN_GOD_CANDY.get();
	}

	private static ItemStack tea(Meal meal) {
		if (meal == Meal.WANHUA_TEA) return new ItemStack(YearEchoItems.WANHUA_TEA.get());
		if (meal == Meal.BABAO_TEA) return new ItemStack(YearEchoItems.BABAO_TEA.get());
		if (meal == Meal.CHONG_TEA) return new ItemStack(YearEchoItems.CHONG_TEA.get());
		return ItemStack.EMPTY;
	}

	private static boolean place(Level level, BlockPos base, Player player, ItemStack stack, BlockState state) {
		BlockPos pos = base.above();
		if (!level.isInWorldBounds(pos) || !level.isEmptyBlock(pos) || !state.canSurvive(level, pos)) return false;
		if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos, Direction.UP, stack)
				|| !level.isUnobstructed(state, pos, CollisionContext.of(player))) return false;
		if (level.isClientSide()) return true;
		if (!level.setBlockAndUpdate(pos, state)) return false;
		state.getBlock().setPlacedBy(level, pos, state, player, stack);
		if (level.getBlockEntity(pos) instanceof PorcelainPlateBlockEntity plate && TableDish.of(stack.getItem()) != null) {
			plate.placeDish(stack, player.getYRot());
		}

		if (!player.getAbilities().instabuild) {
			stack.shrink(1);
		}
		level.gameEvent(player, GameEvent.BLOCK_PLACE, pos);
		level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.7F, 1.1F);
		return true;
	}

}
