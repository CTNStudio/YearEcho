package top.ctnstudio.yearecho.world.block.festival;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import top.ctnstudio.yearecho.registry.YearEchoBlockEntityTypes;
import top.ctnstudio.yearecho.world.blockentity.festival.RuralHearthEntity;

public class RuralHearthBlock extends Block implements EntityBlock {
	private static final MapCodec<RuralHearthBlock> CODEC = simpleCodec(RuralHearthBlock::new);
	public static final BooleanProperty LID = BooleanProperty.create("lid");
	private static final VoxelShape OPEN = Shapes.or(box(0, 0, 0, 16, 10, 16),
			box(0, 10, 0, 2, 16, 16), box(14, 10, 0, 16, 16, 16),
			box(2, 10, 0, 14, 16, 2), box(2, 10, 14, 14, 16, 16));
	private static final VoxelShape COVERED = Shapes.or(OPEN, box(1, 15, 1, 15, 16, 15),
			box(3, 16, 3, 13, 18, 13), box(6, 18, 7, 10, 20, 9));

	public RuralHearthBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
				.setValue(BlockStateProperties.LIT, false).setValue(LID, true));
	}

	@Override
	public MapCodec<RuralHearthBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(BlockStateProperties.HORIZONTAL_FACING, BlockStateProperties.LIT, LID);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(LID) ? COVERED : OPEN;
	}

	@Override
	public RuralHearthEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new RuralHearthEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		if (level.isClientSide() || type != YearEchoBlockEntityTypes.RURAL_HEARTH.get()) return null;
		return (world, pos, current, entity) -> ((RuralHearthEntity) entity).cook(current);
	}

	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
		if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof RuralHearthEntity hearth) {
			hearth.dropContents();
		}
		super.onRemove(state, level, pos, next, moving);
	}
}
