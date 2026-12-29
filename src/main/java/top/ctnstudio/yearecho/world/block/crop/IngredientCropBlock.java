package top.ctnstudio.yearecho.world.block.crop;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;
import top.ctnstudio.yearecho.registry.YearEchoItems;

import java.util.List;
import java.util.Locale;

public class IngredientCropBlock extends CropBlock {
	public static final MapCodec<IngredientCropBlock> CODEC = RecordCodecBuilder.mapCodec(builder -> builder.group(
			StringRepresentable.fromEnum(Kind::values).fieldOf("kind").forGetter(IngredientCropBlock::kind),
			propertiesCodec()).apply(builder, IngredientCropBlock::new));
	private final Kind kind;

	public IngredientCropBlock(Kind kind, Properties properties) {
		super(properties);
		this.kind = kind;
	}

	@Override
	public MapCodec<IngredientCropBlock> codec() {
		return CODEC;
	}

	private Kind kind() {
		return kind;
	}

	@Override
	protected ItemLike getBaseSeedId() {
		return asItem();
	}

	@Override
	@Nullable
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		if (kind == Kind.RICE) {
			BlockPos pos = context.getClickedPos();
			if (!context.getLevel().getBlockState(pos.below()).is(Blocks.FARMLAND) || !nearWater(context.getLevel(), pos)) return null;
		}
		return super.getStateForPlacement(context);
	}

	@Override
	public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		BlockState soil = level.getBlockState(pos.below());
		return switch (kind) {
			case TEA, GINGER -> soil.is(BlockTags.DIRT) || soil.is(Blocks.FARMLAND);
			case RICE -> soil.is(Blocks.FARMLAND) || isMaxAge(state) && soil.is(BlockTags.DIRT);
			case GARLIC, CORN -> soil.is(Blocks.FARMLAND);
		};
	}

	// Like farmland, check the soil layer and one layer above within four blocks.
	static boolean nearWater(LevelReader level, BlockPos pos) {
		for (BlockPos offset : BlockPos.betweenClosed(pos.offset(-4, -1, -4), pos.offset(4, 0, 4))) {
			if (level.getFluidState(offset).is(FluidTags.WATER)) return true;
		}
		return false;
	}

	@Override
	public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (kind != Kind.RICE || nearWater(level, pos)) {
			super.randomTick(state, level, pos, random);
		}
	}

	@Override
	public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
		return !isMaxAge(state) && (kind != Kind.RICE || nearWater(level, pos));
	}

	@Override
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		if (!isMaxAge(state)) return List.of(new ItemStack(asItem()));
		ItemStack produce = new ItemStack(asItem(), 2 + params.getLevel().getRandom().nextInt(3));
		return switch (kind) {
			case GARLIC -> List.of(produce, new ItemStack(YearEchoItems.GARLIC_SCAPES.get()));
			case TEA -> List.of(new ItemStack(asItem()), new ItemStack(YearEchoItems.TEA_LEAF.get(), 2));
			default -> List.of(produce);
		};
	}

	@Override
	public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (kind != Kind.TEA || !isMaxAge(state)) return InteractionResult.PASS;
		if (!level.isClientSide()) {
			if (!level.getBlockState(pos).equals(state) || !level.setBlockAndUpdate(pos, getStateForAge(3))) return InteractionResult.PASS;
			popResource(level, pos, new ItemStack(YearEchoItems.TEA_LEAF.get(), 2));
			popResource(level, pos, new ItemStack(asItem()));
			level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1, 1);
			level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
		}
		return InteractionResult.SUCCESS;
	}

	public enum Kind implements StringRepresentable {
		RICE, TEA, GARLIC, CORN, GINGER;

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}
}
