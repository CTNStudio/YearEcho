package top.ctnstudio.yearecho.world.block.festival;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;
import top.ctnstudio.yearecho.registry.YearEchoItems;

public final class SauceDishBlock extends ServingBlock {
	private static final IntegerProperty COUNT = IntegerProperty.create("servings", 1, 10);
	private static final VoxelShape DISH = box(3, 0, 3, 13, 3, 13);
	private static final String DIPPED = "yearecho:vinegar_dipped";

	public SauceDishBlock(Properties properties) {
		super(properties);
	}

	@Override
	public IntegerProperty portions() {
		return COUNT;
	}

	@Override
	public int capacity() {
		return 10;
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return DISH;
	}

	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		var stack = player.getItemInHand(hand);
		if (stack.isEmpty() || player.isSpectator() || !level.mayInteract(player, pos)
				|| level.getBlockState(pos) != state) {
			return InteractionResult.PASS;
		}
		var result = dip(stack);
		if (result.isEmpty()) return InteractionResult.FAIL;
		if (level.isClientSide()) return InteractionResult.SUCCESS;
		int count = state.getValue(COUNT);
		var next = count == 1 ? YearEchoBlocks.SAUCE_DISH.get().defaultBlockState() : state.setValue(COUNT, count - 1);
		if (!level.setBlockAndUpdate(pos, next)) return InteractionResult.FAIL;
		if (stack.getCount() == 1) {
			player.setItemInHand(hand, result);
		} else {
			stack.shrink(1);
			if (!player.getInventory().add(result)) {
				player.drop(result, false);
			}
		}
		return InteractionResult.CONSUME;
	}

	private ItemStack dip(ItemStack stack) {
		if (this == YearEchoBlocks.SAUCE_DISH_WITH_VINEGAR.get()) {
			if (!stack.is(YearEchoItems.DUMPLING.get())
					|| stack.hasTag() && stack.getTag().getBoolean(DIPPED)) {
				return ItemStack.EMPTY;
			}
			var result = stack.copyWithCount(1);
			result.getOrCreateTag().putBoolean(DIPPED, true);
			if (!result.hasCustomHoverName()) {
				result.setHoverName(Component.translatable("item.yearecho.vinegar_dumpling"));
			}
			return result;
		}
		if (stack.is(YearEchoItems.RICE_CAKE.get())) {
			return coated(stack, YearEchoItems.RICE_CAKE_WITH_SAUCE.get());
		}
		if (stack.is(YearEchoItems.FRIED_RICE_CAKE.get())) {
			return coated(stack, YearEchoItems.FRIED_RICE_CAKE_WITH_SAUCE.get());
		}
		return ItemStack.EMPTY;
	}

	private static ItemStack coated(ItemStack stack, Item item) {
		var result = new ItemStack(item);
		if (stack.hasTag()) {
			result.setTag(stack.getTag().copy());
		}
		return result;
	}

	public static final class Empty extends TablewareBlock {

		public Empty(Properties properties) {
			super(properties);
		}

		@Override
		public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
			return DISH;
		}
	}
}
