package top.ctnstudio.yearecho.client.render.entity;

import net.minecraft.resources.ResourceLocation;
import top.ctnstudio.yearecho.common.firework.CrackerProgram;
import top.ctnstudio.yearecho.client.decoration.PaperPalette;
import top.ctnstudio.yearecho.client.render.geo.SimpleGeoModel;
import software.bernie.geckolib.animation.AnimationState;
import top.ctnstudio.yearecho.world.entity.firework.TwoStageFirecrackerEntity;

public class TwoStageFirecrackerModel extends SimpleGeoModel<TwoStageFirecrackerEntity> {
	public TwoStageFirecrackerModel() {
		super("firecracker_two_stage");
	}

	@Override
	public ResourceLocation getTextureResource(TwoStageFirecrackerEntity entity) {
		return PaperPalette.texture(super.getTextureResource(entity), CrackerProgram.tint(entity.recoveryStack()));
	}

	@Override
	public void setCustomAnimations(TwoStageFirecrackerEntity entity, long instanceId, AnimationState<TwoStageFirecrackerEntity> state) {
		getBone("fuse").orElseThrow().setHidden(entity.shouldHideFuse());
	}
}
