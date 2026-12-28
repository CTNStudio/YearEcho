package top.ctnstudio.yearecho.world.block.firework;

import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.core.Direction;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import top.ctnstudio.yearecho.world.menu.WorkbenchMenu;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import top.ctnstudio.yearecho.common.firework.ShowItems;
import top.ctnstudio.yearecho.world.entity.firework.FireworkCarrierEntity;
import top.ctnstudio.yearecho.world.entity.firework.FireworkTubeEntity;
import top.ctnstudio.yearecho.common.gameplay.placement.PropPlacement;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.server.firecracker.PyroProgress;
import top.ctnstudio.yearecho.util.firecracker.FuseIgnitionUtil;
import top.ctnstudio.yearecho.world.item.firework.LongFireworkTubeItem;



public class ShowBlock extends Block {
	private static final MapCodec<ShowBlock> CODEC = simpleCodec(ShowBlock::new);
	private static final VoxelShape RACK = box(0, 0, 3, 16, 9, 13);
	private static final VoxelShape SIDE_RACK = box(3, 0, 0, 13, 9, 16);

	public ShowBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(BlockStateProperties.HORIZONTAL_FACING);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(BlockStateProperties.HORIZONTAL_FACING, rotation.rotate(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return rotate(state, mirror.getRotation(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
	}


	public static boolean interact(Level level, BlockPos pos, Player player, InteractionHand hand) {
		if (player.isSpectator() || !player.mayBuild() || player.distanceToSqr(pos.getCenter()) > 36) {
			return false;
		}
		var stack = player.getItemInHand(hand);
		if (level.getBlockState(pos).is(YearEchoBlocks.FIREWORK_WORKBENCH.get())) {
			if (hand != InteractionHand.MAIN_HAND) return false;

			if (level instanceof ServerLevel) {
				player.openMenu(new SimpleMenuProvider((id, inventory, owner) -> new WorkbenchMenu(id, inventory, pos),
						Component.translatable("block.yearecho.firework_workbench")));
			}
			return true;
		}
		if (!level.getBlockState(pos).is(YearEchoBlocks.FIREWORK_RACK.get())) {
			return false;
		}
		if (!(level instanceof ServerLevel server)) {
			return true;
		}
		for (var holder : server.getEntitiesOfClass(FireworkCarrierEntity.class, new AABB(pos).inflate(2))) {
			if (holder.onRack(pos)) {
				if (!player.isShiftKeyDown() && hand == InteractionHand.MAIN_HAND && stack.isEmpty() && FuseIgnitionUtil.isIgniter(player.getOffhandItem())) {
					holder.interact(player, InteractionHand.OFF_HAND);
				} else {
					holder.interact(player, hand);
				}
				return true;
			}
		}
		if (ShowItems.count(stack) == 0) {
			player.displayClientMessage(Component.translatable("show.yearecho.mount"), true);
			return true;
		}
		if (PropPlacement.create(level, stack, player) instanceof FireworkCarrierEntity holder) {
			holder.mount(pos, new Vec3(0, 1, 0));
			var fuse = stack.getItem() instanceof LongFireworkTubeItem ? stack.get(YearEchoDataComponents.FUSE.get()) : null;
			if (fuse != null && holder instanceof FireworkTubeEntity tube) {
				tube.ignite(fuse.owner());
			}
			if (server.noCollision(holder, holder.getBoundingBox()) && server.addFreshEntity(holder) && !holder.isRemoved()) {
				if (fuse != null) {
					PyroProgress.transferred(server, holder, fuse);
				}
				if (!player.getAbilities().instabuild || fuse != null) {
					stack.shrink(1);
				}
				server.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
			}
		}
		return true;
	}

	@Override
	protected MapCodec<? extends Block> codec() {
		return CODEC;
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		if (!state.is(YearEchoBlocks.FIREWORK_RACK.get())) return super.getShape(state, level, pos, context);
		return state.getValue(BlockStateProperties.HORIZONTAL_FACING).getAxis() == Direction.Axis.X ? SIDE_RACK : RACK;
	}
}
