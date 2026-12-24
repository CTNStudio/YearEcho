package top.ctnstudio.yearecho;

import top.ctnstudio.yearecho.gametest.PropPhysicsGameTests;
import top.ctnstudio.yearecho.registry.*;
import top.ctnstudio.yearecho.events.FestivalChildAttributes;
import top.ctnstudio.yearecho.network.serverbound.SealEnvelopePayload;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(YearEcho.MOD_ID)
public final class YearEcho {
	public static final String MOD_ID = "yearecho";

	public YearEcho(IEventBus modBus) {
		YearEchoDataComponents.SERIALIZERS.register(modBus);
		YearEchoDataComponents.COMPONENTS.register(modBus);
		YearEchoBlocks.BLOCKS.register(modBus);
		YearEchoItems.ITEMS.register(modBus);
		YearEchoSounds.SOUNDS.register(modBus);
		YearEchoBlockEntityTypes.BLOCK_ENTITIES.register(modBus);
		YearEchoEntityTypes.ENTITIES.register(modBus);
		EnvelopeMenus.MENUS.register(modBus);
		modBus.addListener(FestivalChildAttributes::register);
		modBus.addListener(SealEnvelopePayload::register);
		GuzhengMenus.MENUS.register(modBus);
		YearEchoCriteriaTriggers.TRIGGERS.register(modBus);
		YearEchoRecipeSerializers.SERIALIZERS.register(modBus);
		YearEchoCreativeModeTabs.register(modBus);
		PropPhysicsGameTests.register(modBus);
	}

	public static Identifier identifier(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
