package top.ctnstudio.yearecho.world.block.festival;

import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;
import net.minecraft.world.item.Item;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import top.ctnstudio.yearecho.world.blockentity.festival.ServingBlockEntity;

public class ServingBlock extends FeastBlock implements EntityBlock {
	private static final MapCodec<ServingBlock> CODEC = simpleCodec(ServingBlock::new);

	public ServingBlock(Properties properties) {
		super(properties);
	}

	@Override
	public Item asItem() {
		if (this == YearEchoBlocks.LABA_PORRIDGE.get()) return YearEchoItems.LABA_PORRIDGE.get();
		if (this == YearEchoBlocks.LABA_GARLIC.get()) return YearEchoItems.LABA_GARLIC.get();
		if (this == YearEchoBlocks.KITCHEN_GOD_CANDY.get()) return YearEchoItems.KITCHEN_GOD_CANDY.get();
		return super.asItem();
	}

	@Override
	public ServingBlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new ServingBlockEntity(pos, state);
	}

	@Override
	public MapCodec<? extends ServingBlock> codec() {
		return CODEC;
	}

	public static class Five extends ServingBlock {
		private static final IntegerProperty COUNT = IntegerProperty.create("servings", 1, 5);

		private static final MapCodec<Five> CODEC = simpleCodec(Five::new);

		public Five(Properties properties) {
			super(properties);
		}

		@Override
		public IntegerProperty portions() {
			return COUNT;
		}

		@Override
		public int capacity() {
			return 5;
		}

		@Override
		public MapCodec<Five> codec() {
			return CODEC;
		}
	}

	public static class Two extends ServingBlock {
		private static final IntegerProperty COUNT = IntegerProperty.create("servings", 1, 2);

		private static final MapCodec<Two> CODEC = simpleCodec(Two::new);

		public Two(Properties properties) {
			super(properties);
		}

		@Override
		public IntegerProperty portions() {
			return COUNT;
		}

		@Override
		public int capacity() {
			return 2;
		}

		@Override
		public MapCodec<Two> codec() {
			return CODEC;
		}
	}
}
