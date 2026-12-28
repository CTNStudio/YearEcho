package top.ctnstudio.yearecho.client.render.entity;

import com.geckolib.constant.dataticket.DataTicket;
import top.ctnstudio.yearecho.client.decoration.PaperPalette;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.world.entity.firework.TwoStageFirecrackerEntity;
import top.ctnstudio.yearecho.common.resource.ModGeoResources;
import net.minecraft.resources.Identifier;

public final class TwoStageFirecrackerModel extends GeoModel<TwoStageFirecrackerEntity> {
	static final DataTicket<Integer> PAPER = DataTicket.create("yearecho:two_stage_wrapper", Integer.class);
	private static final Identifier MODEL = ModGeoResources.model("firecracker_two_stage");
	private static final Identifier TEXTURE = ModGeoResources.texture("firecracker_two_stage");
	private static final Identifier ANIMATION = YearEcho.id("entity/firecracker/two_stage");

	@Override
	public Identifier getModelResource(GeoRenderState state) {
		return MODEL;
	}

	@Override
	public Identifier getTextureResource(GeoRenderState state) {
		return PaperPalette.texture(TEXTURE, state.getOrDefaultGeckolibData(PAPER, -1));
	}

	@Override
	public Identifier getAnimationResource(TwoStageFirecrackerEntity animatable) {
		return ANIMATION;
	}
}
