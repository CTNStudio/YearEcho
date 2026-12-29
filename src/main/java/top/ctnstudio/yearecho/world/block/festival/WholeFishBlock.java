package top.ctnstudio.yearecho.world.block.festival;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import top.ctnstudio.yearecho.world.blockentity.festival.WholeFishBlockEntity;

public class WholeFishBlock extends FeastBlock implements EntityBlock {
	public static final IntegerProperty ROTATION = IntegerProperty.create("rotation", 0, 7);
	private static final MapCodec<WholeFishBlock> CODEC = simpleCodec(WholeFishBlock::new);

	public WholeFishBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(ROTATION, 0));
	}

	@Override
	public MapCodec<WholeFishBlock> codec() {
		return CODEC;
	}

	@Override
	public int capacity() {
		return 1;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(ROTATION);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(ROTATION, Math.round(context.getRotation() / 45F) & 7);
	}

	@Override
	public BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(ROTATION, rotation.rotate(state.getValue(ROTATION), 8));
	}

	@Override
	public BlockState mirror(BlockState state, Mirror mirror) {
		return state.setValue(ROTATION, mirror.mirror(state.getValue(ROTATION), 8));
	}

	@Override
	public WholeFishBlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new WholeFishBlockEntity(pos, state);
	}
}
