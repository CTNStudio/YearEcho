package top.ctnstudio.yearecho.world.block.festival;

import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;
import net.minecraft.world.item.Item;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import top.ctnstudio.yearecho.world.blockentity.festival.ServingBlockEntity;

public class ServingBlock extends FeastBlock implements EntityBlock {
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

	public static class Five extends ServingBlock {
		private static final IntegerProperty COUNT = IntegerProperty.create("servings", 1, 5);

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
	}

	public static class Two extends ServingBlock {
		private static final IntegerProperty COUNT = IntegerProperty.create("servings", 1, 2);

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
	}
}
