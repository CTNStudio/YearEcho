package top.ctnstudio.yearecho.events.client;

import top.ctnstudio.yearecho.client.gui.DecorationDialogScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import com.geckolib.renderer.GeoEntityRenderer;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.client.gui.RedEnvelopeScreen;
import top.ctnstudio.yearecho.client.render.geo.SimpleGeoModel;
import top.ctnstudio.yearecho.world.entity.festival.FestivalChild;
import top.ctnstudio.yearecho.common.resource.ModGeoResources;
import top.ctnstudio.yearecho.registry.EnvelopeMenus;
import top.ctnstudio.yearecho.client.firework.WorkbenchScreen;
import top.ctnstudio.yearecho.registry.YearEchoEntityTypes;

@EventBusSubscriber(modid = YearEcho.MOD_ID, value = Dist.CLIENT)
public final class FestivalGiftClient {
	@SubscribeEvent
	public static void register(RegisterMenuScreensEvent event) {
		event.register(EnvelopeMenus.RED_ENVELOPE.get(), RedEnvelopeScreen::new);
		event.register(EnvelopeMenus.DECORATION_DIALOG.get(), DecorationDialogScreen::new);
		event.register(EnvelopeMenus.WORKBENCH.get(), WorkbenchScreen::new);
	}

	public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
		event.registerEntityRenderer(YearEchoEntityTypes.FESTIVAL_CHILD.get(), context -> new GeoEntityRenderer<>(context,
				new SimpleGeoModel<FestivalChild>(ModGeoResources.model("festival_child"), ModGeoResources.texture("festival_child"),
						YearEcho.id("entity/festival_child"))));
	}
}
