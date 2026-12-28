package top.ctnstudio.yearecho.world.block.festival;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;

public class KitchenBlock extends TablewareBlock {
	private static final MapCodec<KitchenBlock> CODEC = simpleCodec(KitchenBlock::new);
	private static final VoxelShape BOWL = box(3, 0, 3, 13, 5, 13);
	private static final VoxelShape JAR = box(2, 0, 2, 14, 15, 14);
	private static final VoxelShape GRILL = box(1, 0, 1, 15, 8, 15);
	private static final VoxelShape FRYER = box(1, 0, 1, 15, 11.5, 16);
	private static final VoxelShape WOK = box(1, 0, 1, 15, 5, 16);
	private static final VoxelShape POT = box(1, 0, 1, 15, 12, 15);

	public KitchenBlock(Properties properties) {
		super(properties);
	}

	@Override
	public Item asItem() {
		return this == YearEchoBlocks.WOODEN_BOWL.get() ? Items.BOWL : super.asItem();
	}

	@Override
	public MapCodec<KitchenBlock> codec() {
		return CODEC;
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		if (state.is(YearEchoBlocks.PICKLING_JAR.get())) return JAR;
		if (state.is(YearEchoBlocks.GRILL.get())) return GRILL;
		if (state.is(YearEchoBlocks.DEEP_FRYER.get())) return FRYER;
		if (state.is(YearEchoBlocks.WOK.get())) return WOK;
		if (state.is(YearEchoBlocks.CLAY_POT.get())) return POT;
		return BOWL;
	}
}
