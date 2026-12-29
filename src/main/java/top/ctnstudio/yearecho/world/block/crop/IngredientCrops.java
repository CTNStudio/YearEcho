package top.ctnstudio.yearecho.world.block.crop;

import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.bus.api.EventPriority;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.world.block.crop.IngredientCropBlock.Kind;

public class IngredientCrops {
	private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(YearEcho.MOD_ID);
	private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, YearEcho.MOD_ID);
	public static final DeferredBlock<IngredientCropBlock> RICE = crop("glutinous_rice_crop", Kind.RICE);
	public static final DeferredBlock<IngredientCropBlock> TEA = crop("tea_bush", Kind.TEA);
	public static final DeferredBlock<IngredientCropBlock> GARLIC = crop("garlic_crop", Kind.GARLIC);
	public static final DeferredBlock<IngredientCropBlock> CORN = crop("corn_crop", Kind.CORN);
	public static final DeferredBlock<IngredientCropBlock> GINGER = crop("ginger_crop", Kind.GINGER);

	public static void register(IEventBus modBus) {
		BLOCKS.register(modBus);
		FEATURES.register("ingredient_plants", IngredientFeature::new);
		FEATURES.register(modBus);
		NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, IngredientCrops::spruceDrops);
	}

	private static DeferredBlock<IngredientCropBlock> crop(String name, Kind kind) {
		return BLOCKS.register(name, id -> new IngredientCropBlock(kind, BlockBehaviour.Properties.of()
				.setId(ResourceKey.create(Registries.BLOCK, id)).noCollision().randomTicks().instabreak().sound(SoundType.CROP)
				.noLootTable().pushReaction(PushReaction.DESTROY)));
	}

	public static Item seed(Block plant, Item.Properties properties) {
		return new BlockItem(plant, properties.useItemDescriptionPrefix());
	}

	public static void spruceDrops(BlockDropsEvent event) {
		if (!event.getState().is(Blocks.SPRUCE_LEAVES) || !(event.getBreaker() instanceof ServerPlayer player)
				|| player.isCreative()) return;
		for (ItemEntity drop : event.getDrops()) {
			if (drop.getItem().is(Blocks.SPRUCE_LEAVES.asItem()) || drop.getItem().is(YearEchoItems.PINE_NUTS.get())) return;
		}

		if (player.getRandom().nextInt(20) != 0) return;
		BlockPos pos = event.getPos();
		event.getDrops().add(new ItemEntity(event.getLevel(), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
				new ItemStack(YearEchoItems.PINE_NUTS.get())));
	}
}
