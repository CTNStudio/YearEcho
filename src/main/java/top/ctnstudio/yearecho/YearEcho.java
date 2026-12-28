package top.ctnstudio.yearecho;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStoppedEvent;
import top.ctnstudio.yearecho.network.instrument.ModNetwork;
import top.ctnstudio.yearecho.network.instrument.VillagerInstruments;
import top.ctnstudio.yearecho.network.instrument.EnsembleSession;
import net.minecraft.core.Position;
import net.minecraft.core.dispenser.AbstractProjectileDispenseBehavior;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
import top.ctnstudio.yearecho.common.gameplay.festival.NianHarvestModifier;
import top.ctnstudio.yearecho.events.client.GrainClient;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import top.ctnstudio.yearecho.events.FirecrackerPayloadEvents;
import top.ctnstudio.yearecho.registry.EnvelopeMenus;
import top.ctnstudio.yearecho.registry.GuzhengMenus;
import top.ctnstudio.yearecho.registry.YearEchoBlockEntityTypes;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;
import top.ctnstudio.yearecho.registry.YearEchoCreativeModeTabs;
import top.ctnstudio.yearecho.registry.YearEchoCriteriaTriggers;
import top.ctnstudio.yearecho.registry.YearEchoEntityTypes;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.registry.HearthRecipes;
import top.ctnstudio.yearecho.registry.YearEchoRecipeSerializers;
import top.ctnstudio.yearecho.registry.YearEchoSounds;
import top.ctnstudio.yearecho.events.FestivalChildAttributes;
import top.ctnstudio.yearecho.network.serverbound.SealEnvelopePayload;

@Mod(YearEcho.MOD_ID)
public final class YearEcho {
	public static final String MOD_ID = "yearecho";

	public YearEcho() {
		IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
		if (FMLEnvironment.dist == Dist.CLIENT) { GrainClient.register(modBus); }
		YearEchoBlocks.BLOCKS.register(modBus);
		YearEchoItems.ITEMS.register(modBus);
		top.ctnstudio.yearecho.food.MealBuff.TYPES.register(modBus);
		YearEchoSounds.SOUNDS.register(modBus);
		YearEchoBlockEntityTypes.BLOCK_ENTITIES.register(modBus);
		YearEchoEntityTypes.ENTITIES.register(modBus);
		GuzhengMenus.MENUS.register(modBus);
		EnvelopeMenus.MENUS.register(modBus);
		modBus.addListener(FestivalChildAttributes::register);
		SealEnvelopePayload.register();
		ModNetwork.register();
		MinecraftForge.EVENT_BUS.addListener(VillagerInstruments::interactAt);
		MinecraftForge.EVENT_BUS.addListener(VillagerInstruments::interact);
		MinecraftForge.EVENT_BUS.addListener(EnsembleSession::tick);
		MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> EnsembleSession.clear(event.getServer()));
		modBus.addListener(YearEcho::commonSetup);
		FirecrackerPayloadEvents.register();
		HearthRecipes.TYPES.register(modBus);
		HearthRecipes.PUBLIC_TYPES.register(modBus);
		HearthRecipes.PUBLIC_SERIALIZERS.register(modBus);
		YearEchoRecipeSerializers.SERIALIZERS.register(modBus);
		NianHarvestModifier.SERIALIZERS.register(modBus);
		YearEchoCreativeModeTabs.register(modBus);
	}

	private static void commonSetup(FMLCommonSetupEvent event) {
		event.enqueueWork(() -> {
			YearEchoCriteriaTriggers.register();
			var item = YearEchoItems.FIRECRACKER_SNAP.get();
			DispenserBlock.registerBehavior(item, new AbstractProjectileDispenseBehavior() {
				@Override
				protected Projectile getProjectile(Level level, Position position, ItemStack stack) {
					return item.asProjectile(level, position, stack);
				}
			});
		});
	}

	public static ResourceLocation id(String path) {
		return id(MOD_ID, path);
	}

	public static ResourceLocation id(String namespace, String path) {
		return ResourceLocation.fromNamespaceAndPath(namespace, path);
	}
}
