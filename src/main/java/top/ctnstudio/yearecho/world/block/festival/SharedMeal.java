package top.ctnstudio.yearecho.world.block.festival;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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
import top.ctnstudio.yearecho.food.Meal;

public abstract class SharedMeal extends ServingBlock {
	protected SharedMeal(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (hand != InteractionHand.MAIN_HAND || player.isSpectator() || !player.getMainHandItem().isEmpty() || level.getBlockState(pos) != state) {
			return InteractionResult.PASS;
		}
		if (!level.mayInteract(player, pos)) return InteractionResult.PASS;
		if (level.isClientSide()) return InteractionResult.SUCCESS;
		Meal meal = Meal.of(asItem());
		if (meal == null) return InteractionResult.PASS;
		int count = state.getValue(portions());
		var next = count == 1 ? meal.empty().defaultBlockState() : state.setValue(portions(), count - 1);
		if (!level.setBlockAndUpdate(pos, next)) return InteractionResult.PASS;
		meal.serve(player);
		return InteractionResult.CONSUME;
	}

	public static final class Count1 extends SharedMeal {
		private static final IntegerProperty COUNT = IntegerProperty.create("servings", 1, 2);

		public Count1(Properties properties) {
			super(properties);
		}

		@Override
		public IntegerProperty portions() {
			return COUNT;
		}

		@Override
		public int capacity() {
			return 1;
		}
	}

	public static final class Count6 extends SharedMeal {
		private static final IntegerProperty COUNT = IntegerProperty.create("servings", 1, 6);

		public Count6(Properties properties) {
			super(properties);
		}

		@Override
		public IntegerProperty portions() {
			return COUNT;
		}

		@Override
		public int capacity() {
			return 6;
		}
	}

	public static final class Count8 extends SharedMeal {
		private static final IntegerProperty COUNT = IntegerProperty.create("servings", 1, 8);

		public Count8(Properties properties) {
			super(properties);
		}

		@Override
		public IntegerProperty portions() {
			return COUNT;
		}

		@Override
		public int capacity() {
			return 8;
		}
	}

	public static final class Count12 extends SharedMeal {
		private static final IntegerProperty COUNT = IntegerProperty.create("servings", 1, 12);

		public Count12(Properties properties) {
			super(properties);
		}

		@Override
		public IntegerProperty portions() {
			return COUNT;
		}

		@Override
		public int capacity() {
			return 12;
		}
	}

	public static final class Count18 extends SharedMeal {
		private static final IntegerProperty COUNT = IntegerProperty.create("servings", 1, 18);

		public Count18(Properties properties) {
			super(properties);
		}

		@Override
		public IntegerProperty portions() {
			return COUNT;
		}

		@Override
		public int capacity() {
			return 18;
		}
	}

	public static final class Count20 extends SharedMeal {
		private static final IntegerProperty COUNT = IntegerProperty.create("servings", 1, 20);

		public Count20(Properties properties) {
			super(properties);
		}

		@Override
		public IntegerProperty portions() {
			return COUNT;
		}

		@Override
		public int capacity() {
			return 20;
		}
	}
}
