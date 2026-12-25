package top.ctnstudio.yearecho.client.render.item;

import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.renderer.GeoItemRenderer;
import top.ctnstudio.yearecho.client.render.geo.SimpleGeoModel;
import top.ctnstudio.yearecho.world.item.firework.RocketChairItem;
import top.ctnstudio.yearecho.common.resource.ModGeoResources;

public class RocketChairItemRenderer implements GeoRenderProvider {
	private final boolean bamboo;
	private GeoItemRenderer<RocketChairItem> renderer;

	public RocketChairItemRenderer(boolean bamboo) {
		this.bamboo = bamboo;
	}

	@Override
	public GeoItemRenderer<RocketChairItem> getGeoItemRenderer() {
		if (renderer == null) {
			var model = new SimpleGeoModel<RocketChairItem>(ModGeoResources.model("rocket_chair"),
					ModGeoResources.texture(bamboo ? "bamboo_rocket_chair" : "oak_rocket_chair"), SimpleGeoModel.EMPTY_ANIMATION);
			renderer = new GeoItemRenderer<>(model);
		}
		return renderer;
	}
}
