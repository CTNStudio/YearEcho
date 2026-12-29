package top.ctnstudio.yearecho.world.block.crop;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.StructureTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.Structure;

public class IngredientFeature extends Feature<NoneFeatureConfiguration> {
	public IngredientFeature() {
		super(NoneFeatureConfiguration.CODEC);
	}

	@Override
	public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
		WorldGenLevel level = context.level();
		BlockPos origin = context.origin();
		RandomSource random = context.random();
		boolean placed = hasVillage(level, origin) && plantFields(level, origin, random);
		for (int i = 0; i < 12; i++) {
			BlockPos pos = surface(level, origin.offset(random.nextInt(16), 0, random.nextInt(16)));
			if (!level.isEmptyBlock(pos) || !level.getBlockState(pos.below()).is(BlockTags.DIRT)) continue;
			Holder<Biome> biome = level.getBiome(pos);
			if (onRiverbank(level, pos)) {
				placed |= plant(level, pos, IngredientCrops.RICE.get());
				continue;
			}
			if ((biome.is(BiomeTags.IS_MOUNTAIN) || biome.is(BiomeTags.IS_HILL)) && random.nextInt(12) == 0) {
				placed |= plant(level, pos, IngredientCrops.TEA.get());
				continue;
			}
			if ((biome.is(BiomeTags.IS_FOREST) || biome.is(BiomeTags.IS_TAIGA)) && random.nextInt(4) == 0 && underLeaves(level, pos)) {
				placed |= plant(level, pos, IngredientCrops.GINGER.get());
			}
		}
		return placed;
	}

	private static BlockPos surface(WorldGenLevel level, BlockPos column) {
		return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
	}

	private static boolean hasVillage(WorldGenLevel level, BlockPos origin) {
		Registry<Structure> structures = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		for (Structure structure : level.getChunk(origin).getAllReferences().keySet()) {
			if (structures.wrapAsHolder(structure).is(StructureTags.VILLAGE)) return true;
		}
		return false;
	}

	// Only swap one in four vanilla crops in new village fields. Vary the first crop for small plots.
	private static boolean plantFields(WorldGenLevel level, BlockPos origin, RandomSource random) {
		int candidates = 0;
		int planted = 0;
		boolean garlic = random.nextBoolean();
		int start = random.nextInt(256);
		for (int i = 0; i < 256; i++) {
			int index = (start + i) & 255;
			BlockPos pos = surface(level, origin.offset(index & 15, 0, index >> 4));
			if (!level.getBlockState(pos.below()).is(Blocks.FARMLAND)) continue;
			BlockState state = level.getBlockState(pos);
			if (!state.is(Blocks.WHEAT) && !state.is(Blocks.BEETROOTS) && !state.is(Blocks.CARROTS) && !state.is(Blocks.POTATOES)) continue;
			if (candidates++ % 4 != 0) continue;
			if (plant(level, pos, garlic ? IngredientCrops.GARLIC.get() : IngredientCrops.CORN.get())) {
				planted++;
				garlic = !garlic;
			}
		}
		return planted > 0;
	}

	private static boolean onRiverbank(WorldGenLevel level, BlockPos pos) {
		for (BlockPos bank : BlockPos.betweenClosed(pos.offset(-3, -2, -3), pos.offset(3, -1, 3))) {
			if (level.getFluidState(bank).is(FluidTags.WATER) && level.getBiome(bank).is(BiomeTags.IS_RIVER)) return true;
		}
		return false;
	}

	private static boolean underLeaves(WorldGenLevel level, BlockPos pos) {
		for (int height = 1; height <= 12; height++) {
			if (level.getBlockState(pos.above(height)).is(BlockTags.LEAVES)) return true;
		}
		return false;
	}

	private static boolean plant(WorldGenLevel level, BlockPos pos, IngredientCropBlock plant) {
		return level.setBlock(pos, plant.getStateForAge(plant.getMaxAge()), Block.UPDATE_CLIENTS);
	}
}
