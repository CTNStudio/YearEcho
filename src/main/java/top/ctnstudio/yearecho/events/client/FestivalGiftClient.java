package top.ctnstudio.yearecho.events.client;

import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.client.gui.RedEnvelopeScreen;
import top.ctnstudio.yearecho.client.render.geo.SimpleGeoModel;
import top.ctnstudio.yearecho.world.entity.festival.FestivalChild;
import top.ctnstudio.yearecho.world.item.festival.RedEnvelopeItem;
import top.ctnstudio.yearecho.common.resource.ModGeoResources;
import top.ctnstudio.yearecho.registry.EnvelopeMenus;
import top.ctnstudio.yearecho.client.firework.WorkbenchScreen;
import top.ctnstudio.yearecho.registry.YearEchoEntityTypes;
import top.ctnstudio.yearecho.registry.YearEchoItems;

public final class FestivalGiftClient {
	public static void setup(FMLClientSetupEvent event) {
		event.enqueueWork(() -> MenuScreens.register(EnvelopeMenus.RED_ENVELOPE.get(), RedEnvelopeScreen::new));
		event.enqueueWork(() -> MenuScreens.register(EnvelopeMenus.WORKBENCH.get(), WorkbenchScreen::new));
		event.enqueueWork(() -> ItemProperties.register(YearEchoItems.RED_ENVELOPE.get(), YearEcho.id("sealed"),
				(stack, level, entity, seed) -> RedEnvelopeItem.sealed(stack) ? 1 : 0));
	}

	public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
		event.registerEntityRenderer(YearEchoEntityTypes.FESTIVAL_CHILD.get(), context -> new GeoEntityRenderer<>(context,
				new SimpleGeoModel<FestivalChild>(ModGeoResources.model("festival_child"), ModGeoResources.texture("festival_child"),
						YearEcho.id("animations/entity/festival_child.animation.json"))));
	}
}
