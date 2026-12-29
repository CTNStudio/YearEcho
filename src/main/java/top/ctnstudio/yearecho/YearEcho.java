package top.ctnstudio.yearecho;

import top.ctnstudio.yearecho.world.block.crop.IngredientCrops;
import top.ctnstudio.yearecho.network.serverbound.WriteRiddlePayload;
import top.ctnstudio.yearecho.world.blockentity.festival.HearthAccess;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import top.ctnstudio.yearecho.network.instrument.ModNetwork;
import top.ctnstudio.yearecho.network.instrument.VillagerInstruments;
import top.ctnstudio.yearecho.network.instrument.EnsembleSession;
import top.ctnstudio.yearecho.gametest.PropPhysicsGameTests;
import top.ctnstudio.yearecho.registry.EnvelopeMenus;
import top.ctnstudio.yearecho.registry.GuzhengMenus;
import top.ctnstudio.yearecho.registry.YearEchoBlockEntityTypes;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;
import top.ctnstudio.yearecho.registry.YearEchoCreativeModeTabs;
import top.ctnstudio.yearecho.registry.YearEchoCriteriaTriggers;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.registry.YearEchoEntityTypes;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.registry.HearthRecipes;
import top.ctnstudio.yearecho.registry.YearEchoRecipeSerializers;
import top.ctnstudio.yearecho.registry.YearEchoSounds;
import top.ctnstudio.yearecho.events.FestivalChildAttributes;
import top.ctnstudio.yearecho.network.serverbound.SealEnvelopePayload;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.block.DispenserBlock;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(YearEcho.MOD_ID)
public final class YearEcho {
	public static final String MOD_ID = "yearecho";

	public YearEcho(IEventBus modBus) {
		YearEchoDataComponents.SERIALIZERS.register(modBus);
		YearEchoDataComponents.COMPONENTS.register(modBus);
		YearEchoBlocks.BLOCKS.register(modBus);
		IngredientCrops.register(modBus);
		YearEchoItems.ITEMS.register(modBus);
		top.ctnstudio.yearecho.food.MealBuff.TYPES.register(modBus);
		YearEchoSounds.SOUNDS.register(modBus);
		YearEchoBlockEntityTypes.BLOCK_ENTITIES.register(modBus);
		YearEchoEntityTypes.ENTITIES.register(modBus);
		EnvelopeMenus.MENUS.register(modBus);
		modBus.addListener(YearEcho::equipBucket);
		modBus.addListener(ModNetwork::register);
		NeoForge.EVENT_BUS.addListener(VillagerInstruments::interactAt);
		NeoForge.EVENT_BUS.addListener(VillagerInstruments::interact);
		NeoForge.EVENT_BUS.addListener(EnsembleSession::tick);
		NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> EnsembleSession.clear(event.getServer()));
		modBus.addListener(YearEcho::commonSetup);
		modBus.addListener((RegisterCapabilitiesEvent event) -> HearthAccess.register(event));
		modBus.addListener(FestivalChildAttributes::register);
		modBus.addListener(SealEnvelopePayload::register);
		modBus.addListener(WriteRiddlePayload::register);
		GuzhengMenus.MENUS.register(modBus);
		YearEchoCriteriaTriggers.TRIGGERS.register(modBus);
		HearthRecipes.TYPES.register(modBus);
		HearthRecipes.PUBLIC_TYPES.register(modBus);
		HearthRecipes.PUBLIC_SERIALIZERS.register(modBus);
		YearEchoRecipeSerializers.SERIALIZERS.register(modBus);
		YearEchoCreativeModeTabs.register(modBus);
		PropPhysicsGameTests.register(modBus);
	}

	private static void commonSetup(FMLCommonSetupEvent event) {
		event.enqueueWork(() -> DispenserBlock.registerProjectileBehavior(YearEchoItems.FIRECRACKER_SNAP.get()));
	}

	private static void equipBucket(ModifyDefaultComponentsEvent event) {
		event.modify(Items.BUCKET, components -> components.set(DataComponents.EQUIPPABLE,
				Equippable.builder(EquipmentSlot.HEAD).setSwappable(false).build()));
	}

	public static Identifier id(String path) {
		return id(MOD_ID, path);
	}

	public static Identifier id(String namespace, String path) {
		return Identifier.fromNamespaceAndPath(namespace, path);
	}
}
