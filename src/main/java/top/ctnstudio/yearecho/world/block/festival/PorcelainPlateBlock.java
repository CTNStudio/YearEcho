package top.ctnstudio.yearecho.world.block.festival;

import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import top.ctnstudio.yearecho.food.DumplingStack;
import top.ctnstudio.yearecho.world.blockentity.festival.PorcelainPlateBlockEntity;

public class PorcelainPlateBlock extends TablewareBlock implements EntityBlock {
	private static final MapCodec<PorcelainPlateBlock> CODEC = simpleCodec(PorcelainPlateBlock::new);

	public PorcelainPlateBlock(Properties properties) {
		super(properties);
	}

	@Override
	public MapCodec<? extends PorcelainPlateBlock> codec() {
		return CODEC;
	}

	@Override
	public PorcelainPlateBlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new PorcelainPlateBlockEntity(pos, state);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
	                                          Player player, InteractionHand hand, BlockHitResult hit) {
		if (player.isSpectator() || stack.isEmpty() || !(level.getBlockEntity(pos) instanceof PorcelainPlateBlockEntity plate)) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		// 这里若返回 PASS，即使主手持有物品也会调用 useWithoutItem。
		if (this instanceof Bowl || !plate.isEmpty()) {
			return InteractionResult.PASS;
		}
		if (!level.mayInteract(player, pos)) return InteractionResult.PASS;
		if (!level.isClientSide()) {
			plate.display(DumplingStack.select(stack, player), player.getYRot());
			stack.consume(1, player);
			level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.6F, 1.1F);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (player.isSpectator()
				|| !(level.getBlockEntity(pos) instanceof PorcelainPlateBlockEntity plate) || plate.isEmpty()) {
			return InteractionResult.PASS;
		}
		if (!level.mayInteract(player, pos)) return InteractionResult.PASS;
		if (plate.isServed()) {
			return plate.eat(player) ? InteractionResult.SUCCESS : InteractionResult.PASS;
		}
		if (!level.isClientSide()) {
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
		return InteractionResult.SUCCESS;
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
		return level.getBlockEntity(pos) instanceof PorcelainPlateBlockEntity plate && !plate.isEmpty() ? 15 : 0;
	}

	@Override
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		// 拆桌时由现有移除路径掉落整道菜，避免再掉一件空餐具。
		if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof PorcelainPlateBlockEntity plate
				&& plate.isServed()) return new ArrayList<>();
		return super.getDrops(state, params);
	}

	public static final class Bowl extends PorcelainPlateBlock {
		private static final VoxelShape SHAPE = box(3, 0, 3, 13, 5, 13);

		public Bowl(Properties properties) {
			super(properties);
		}

		@Override
		public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
			return SHAPE;
		}

		@Override
		public MapCodec<Bowl> codec() {
			return simpleCodec(Bowl::new);
		}
	}
}
