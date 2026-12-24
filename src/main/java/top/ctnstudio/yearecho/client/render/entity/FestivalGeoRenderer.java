package top.ctnstudio.yearecho.client.render.entity;

import software.bernie.geckolib.renderer.GeoEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import top.ctnstudio.yearecho.client.render.geo.SimpleGeoModel;
import top.ctnstudio.yearecho.world.entity.firework.FestivalGeoEntity;

public class FestivalGeoRenderer<T extends FestivalGeoEntity>
		extends GeoEntityRenderer<T> {
	public FestivalGeoRenderer(EntityRendererProvider.Context context, String name) {
		this(context, new SimpleGeoModel<>(name));
	}

	protected FestivalGeoRenderer(EntityRendererProvider.Context context, SimpleGeoModel<T> model) {
		super(context, model);
	}
}
