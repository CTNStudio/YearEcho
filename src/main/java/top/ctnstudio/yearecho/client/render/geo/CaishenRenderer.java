package top.ctnstudio.yearecho.client.render.geo;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.world.entity.festival.Caishen;
import top.ctnstudio.yearecho.common.resource.ModGeoResources;
import top.ctnstudio.yearecho.registry.YearEchoEntityTypes;

public final class CaishenRenderer<State extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<Caishen, State> {
	public CaishenRenderer(EntityRendererProvider.Context context) {
		super(context, new SimpleGeoModel<>(ModGeoResources.model("caishen"), ModGeoResources.texture("caishen"),
				YearEcho.identifier("entity/caishen")));
	}

	public static void register(EntityRenderersEvent.RegisterRenderers event) {
		event.registerEntityRenderer(YearEchoEntityTypes.CAISHEN.get(), CaishenRenderer::new);
		event.registerEntityRenderer(YearEchoEntityTypes.CAISHEN_PROJECTILE.get(), context -> new ThrownItemRenderer<>(context, 1.5F, true));
	}
}
