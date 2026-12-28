package top.ctnstudio.yearecho.world.block.festival;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.entity.player.Player;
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
	private static final MapCodec<SauceDishBlock> CODEC = simpleCodec(SauceDishBlock::new);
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
	public MapCodec<SauceDishBlock> codec() {
		return CODEC;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return DISH;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		return InteractionResult.PASS;
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
	                                          Player player, InteractionHand hand, BlockHitResult hit) {
		if (stack.isEmpty() || player.isSpectator() || !level.mayInteract(player, pos)
				|| level.getBlockState(pos) != state || player.getItemInHand(hand) != stack) {
			return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
		}
		var result = dip(stack);
		if (result.isEmpty()) return ItemInteractionResult.FAIL;
		if (level.isClientSide()) return ItemInteractionResult.SUCCESS;
		int count = state.getValue(COUNT);
		var next = count == 1 ? YearEchoBlocks.SAUCE_DISH.get().defaultBlockState() : state.setValue(COUNT, count - 1);
		if (!level.setBlockAndUpdate(pos, next)) return ItemInteractionResult.FAIL;
		if (stack.getCount() == 1) {
			player.setItemInHand(hand, result);
		} else {
			stack.shrink(1);
			if (!player.getInventory().add(result)) {
				player.drop(result, false);
			}
		}
		return ItemInteractionResult.CONSUME;
	}

	private ItemStack dip(ItemStack stack) {
		if (this == YearEchoBlocks.SAUCE_DISH_WITH_VINEGAR.get()) {
			if (!stack.is(YearEchoItems.DUMPLING.get())
					|| stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getBoolean(DIPPED)) {
				return ItemStack.EMPTY;
			}
			var result = stack.copyWithCount(1);
			CustomData.update(DataComponents.CUSTOM_DATA, result, tag -> tag.putBoolean(DIPPED, true));
			result.set(DataComponents.ITEM_NAME, Component.translatable("item.yearecho.vinegar_dumpling"));
			return result;
		}
		if (stack.is(YearEchoItems.RICE_CAKE.get())) {
			return stack.transmuteCopy(YearEchoItems.RICE_CAKE_WITH_SAUCE.get(), 1);
		}
		if (stack.is(YearEchoItems.FRIED_RICE_CAKE.get())) {
			return stack.transmuteCopy(YearEchoItems.FRIED_RICE_CAKE_WITH_SAUCE.get(), 1);
		}
		return ItemStack.EMPTY;
	}

	public static final class Empty extends TablewareBlock {
		private static final MapCodec<Empty> CODEC = simpleCodec(Empty::new);

		public Empty(Properties properties) {
			super(properties);
		}

		@Override
		public MapCodec<Empty> codec() {
			return CODEC;
		}

		@Override
		protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
			return DISH;
		}
	}
}
