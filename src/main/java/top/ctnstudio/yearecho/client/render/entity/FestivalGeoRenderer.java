package top.ctnstudio.yearecho.client.render.entity;

import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import top.ctnstudio.yearecho.client.render.geo.SimpleGeoModel;
import top.ctnstudio.yearecho.world.entity.firework.FestivalGeoEntity;

public class FestivalGeoRenderer<T extends FestivalGeoEntity, State extends EntityRenderState & GeoRenderState>
		extends GeoEntityRenderer<T, State> {
	public FestivalGeoRenderer(EntityRendererProvider.Context context, String name) {
		this(context, new SimpleGeoModel<>(name));
	}

	protected FestivalGeoRenderer(EntityRendererProvider.Context context, SimpleGeoModel<T> model) {
		super(context, model);
	}
}
