package top.ctnstudio.yearecho.common.block.festival;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import top.ctnstudio.yearecho.common.blockentity.festival.PorcelainPlateBlockEntity;

public class PorcelainPlateBlock extends TablewareBlock implements EntityBlock {

	public PorcelainPlateBlock(Properties properties) {
		super(properties);
	}

	@Override
	public PorcelainPlateBlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new PorcelainPlateBlockEntity(pos, state);
	}

	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		ItemStack stack = player.getItemInHand(hand);
		if (stack.isEmpty()) return take(level, pos, player);

		if (player.isSpectator() || stack.isEmpty() || !(level.getBlockEntity(pos) instanceof PorcelainPlateBlockEntity plate)) {
			return InteractionResult.PASS;
		}
		if (!plate.isEmpty()) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide) {
			plate.display(stack.copyWithCount(1), player.getYRot());
			if (!player.isCreative()) { stack.shrink(1); }
			level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.6F, 1.1F);
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	private InteractionResult take(Level level, BlockPos pos, Player player) {
		if (player.isSpectator()
				|| !(level.getBlockEntity(pos) instanceof PorcelainPlateBlockEntity plate) || plate.isEmpty()) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide) {
			ItemStack taken = plate.takeItem();
			if (player.getMainHandItem().isEmpty()) {
				player.setItemInHand(InteractionHand.MAIN_HAND, taken);
			} else {
				if (!player.getInventory().add(taken)) {
					Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, taken);
				}
			}
			level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.6F, 1.1F);
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
		if (!level.isClientSide && !state.is(next.getBlock())
				&& level.getBlockEntity(pos) instanceof PorcelainPlateBlockEntity plate && !plate.isEmpty()) {
			Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, plate.takeItem());
		}
		super.onRemove(state, level, pos, next, moving);
	}

	@Override
	public boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		return level.getBlockEntity(pos) instanceof PorcelainPlateBlockEntity plate && !plate.isEmpty() ? 15 : 0;
	}
}
