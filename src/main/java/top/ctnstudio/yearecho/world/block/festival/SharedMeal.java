package top.ctnstudio.yearecho.world.block.festival;

import net.minecraft.world.level.block.Blocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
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
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (player.isSpectator() || !player.getMainHandItem().isEmpty() || level.getBlockState(pos) != state) {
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

		@Override
		public MapCodec<Count1> codec() {
			return simpleCodec(Count1::new);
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

		@Override
		public MapCodec<Count6> codec() {
			return simpleCodec(Count6::new);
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

		@Override
		public MapCodec<Count8> codec() {
			return simpleCodec(Count8::new);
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

		@Override
		public MapCodec<Count12> codec() {
			return simpleCodec(Count12::new);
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

		@Override
		public MapCodec<Count18> codec() {
			return simpleCodec(Count18::new);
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

		@Override
		public MapCodec<Count20> codec() {
			return simpleCodec(Count20::new);
		}
	}
}
