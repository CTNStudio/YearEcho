package top.ctnstudio.yearecho.world.block.festival;

import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import top.ctnstudio.yearecho.food.KitchenData;
import top.ctnstudio.yearecho.food.MealServing;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;
import top.ctnstudio.yearecho.world.blockentity.festival.ServingBlockEntity;

public class FeastBlock extends TablewareBlock {
	public static final IntegerProperty SERVINGS = IntegerProperty.create("servings", 1, 4);
	private static final MapCodec<FeastBlock> CODEC = simpleCodec(FeastBlock::new);
	private static final VoxelShape FISH = box(2, 0, 2, 14, 3, 14);
	private static final VoxelShape POT = box(1.75, 0, 1.75, 14.25, 5.5, 14.25);
	private static final VoxelShape CAKE = box(1, 0, 2, 15, 4.25, 14);

	public FeastBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(portions(), capacity()));
	}

	public IntegerProperty portions() {
		return SERVINGS;
	}

	public int capacity() {
		return 4;
	}

	@Override
	public MapCodec<? extends FeastBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(portions());
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		if (state.is(YearEchoBlocks.WHOLE_FISH.get())) {
			return FISH;
		}
		return state.is(YearEchoBlocks.POON_CHOI.get()) ? POT : CAKE;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (player.isSpectator() || level.getBlockState(pos) != state) {
			return InteractionResult.PASS;
		}
		if (!player.getMainHandItem().isEmpty() || !level.mayInteract(player, pos)) return InteractionResult.PASS;
		if (level.isClientSide()) return InteractionResult.SUCCESS;

		int remaining = state.getValue(portions()) - 1;
		if (!level.setBlockAndUpdate(pos, afterServing(state, remaining))) return InteractionResult.PASS;
		MealServing.serve(player, asItem());
		level.gameEvent(player, GameEvent.EAT, pos);
		level.playSound(null, pos, SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, 0.45F, 1.2F);
		return InteractionResult.SUCCESS;
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (level.isClientSide()) return;
		int count = KitchenData.servings(stack, capacity());
		if (state.getValue(portions()) != count) {
			level.setBlockAndUpdate(pos, state.setValue(portions(), count));
		}
		if (level.getBlockEntity(pos) instanceof ServingBlockEntity entity) {
			entity.remember(stack);
		}
	}

	@Override
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		List<ItemStack> drops = super.getDrops(state, params);
		int count = state.getValue(portions());
		ItemStack stored = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof ServingBlockEntity entity
				? entity.serving() : ItemStack.EMPTY;
		if (count == capacity() && (stored.isEmpty() || drops.isEmpty())) return drops;
		ItemStack result = stored.is(asItem()) ? stored : new ItemStack(asItem());
		if (count < capacity()) {
			KitchenData.portions(result, count);
		}
		return new ArrayList<>(List.of(result));
	}

	private BlockState afterServing(BlockState state, int remaining) {
		if (remaining > 0) return state.setValue(portions(), remaining);
		if (state.is(YearEchoBlocks.LABA_PORRIDGE.get()) || state.is(YearEchoBlocks.LABA_GARLIC.get())) {
			return YearEchoBlocks.PORCELAIN_BOWL.get().defaultBlockState();
		}
		return state.is(YearEchoBlocks.POON_CHOI.get()) || state.getBlock() instanceof ServingBlock || state.is(YearEchoBlocks.WHOLE_FISH.get())
				? YearEchoBlocks.PORCELAIN_PLATE.get().defaultBlockState() : Blocks.AIR.defaultBlockState();
	}
}
