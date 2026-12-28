package top.ctnstudio.yearecho.world.block.festival;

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
import top.ctnstudio.yearecho.registry.YearEchoItems;

public abstract class BowlMealBlock extends ServingBlock {
	private static final VoxelShape BOWL = box(3, 0, 3, 13, 6, 13);

	protected BowlMealBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return BOWL;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (player.isSpectator() || !player.getMainHandItem().isEmpty() || level.getBlockState(pos) != state) {
			return InteractionResult.PASS;
		}
		if (!level.mayInteract(player, pos)) return InteractionResult.PASS;
		if (level.isClientSide()) return InteractionResult.SUCCESS;
		boolean dates = this == YearEchoBlocks.DRIED_RED_DATE.get();
		var bowl = dates ? YearEchoBlocks.WOODEN_BOWL.get() : YearEchoBlocks.PORCELAIN_BOWL.get();
		int count = state.getValue(portions());
		var next = count == 1 ? bowl.defaultBlockState() : state.setValue(portions(), count - 1);
		if (!level.setBlockAndUpdate(pos, next)) return InteractionResult.PASS;
		var food = dates ? YearEchoItems.RED_DATE.get() : YearEchoItems.DUMPLING.get();
		new ItemStack(food).finishUsingItem(level, player);
		return InteractionResult.CONSUME;
	}

	public static final class Dates extends BowlMealBlock {
		private static final IntegerProperty COUNT = IntegerProperty.create("servings", 1, 8);
		private static final MapCodec<Dates> CODEC = simpleCodec(Dates::new);

		public Dates(Properties properties) {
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
		public MapCodec<Dates> codec() {
			return CODEC;
		}
	}

	public static final class Dumplings extends BowlMealBlock {
		private static final IntegerProperty COUNT = IntegerProperty.create("servings", 1, 3);
		private static final MapCodec<Dumplings> CODEC = simpleCodec(Dumplings::new);

		public Dumplings(Properties properties) {
			super(properties);
		}

		@Override
		public IntegerProperty portions() {
			return COUNT;
		}

		@Override
		public int capacity() {
			return 3;
		}

		@Override
		public MapCodec<Dumplings> codec() {
			return CODEC;
		}
	}
}
