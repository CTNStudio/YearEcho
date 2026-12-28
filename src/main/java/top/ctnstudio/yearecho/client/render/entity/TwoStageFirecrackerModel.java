package top.ctnstudio.yearecho.client.render.entity;

import top.ctnstudio.yearecho.common.firework.CrackerProgram;
import top.ctnstudio.yearecho.client.decoration.PaperPalette;
import software.bernie.geckolib.core.animation.AnimationState;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.client.decoration.PyroMotion;
import top.ctnstudio.yearecho.world.entity.firework.TwoStageFirecrackerEntity;
import top.ctnstudio.yearecho.common.resource.ModGeoResources;

public final class TwoStageFirecrackerModel extends GeoModel<TwoStageFirecrackerEntity> {
	private static final ResourceLocation MODEL = ModGeoResources.model("firecracker_two_stage");
	private static final ResourceLocation TEXTURE = ModGeoResources.texture("firecracker_two_stage");
	private static final ResourceLocation ANIMATION = YearEcho.id("animations/entity/firecracker/two_stage.animation.json");

	@Override
	public ResourceLocation getModelResource(TwoStageFirecrackerEntity animatable) {
		return MODEL;
	}

	@Override
	public ResourceLocation getTextureResource(TwoStageFirecrackerEntity animatable) {
		return PaperPalette.texture(TEXTURE, CrackerProgram.tint(animatable.recoveryStack()));
	}

	@Override
	public ResourceLocation getAnimationResource(TwoStageFirecrackerEntity animatable) {
		return ANIMATION;
	}

	@Override
	public void setCustomAnimations(TwoStageFirecrackerEntity entity, long instanceId, AnimationState<TwoStageFirecrackerEntity> state) {
		PyroGlowLayer.applyBurn(getBone("root").orElseThrow(), PyroMotion.sample(entity, state.getPartialTick()));
		getBone("fuse").orElseThrow().setHidden(entity.shouldHideFuse());
	}
}
