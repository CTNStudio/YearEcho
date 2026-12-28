package top.ctnstudio.yearecho.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import top.ctnstudio.yearecho.world.entity.firework.FireworkTubeEntity;
import top.ctnstudio.yearecho.util.collision.EntityContactBoxes;

public class FireworkTubeRenderer extends GeoEntityRenderer<FireworkTubeEntity> {
	public FireworkTubeRenderer(EntityRendererProvider.Context context) {
		this(context, "firework_tube_normal");
	}

	public FireworkTubeRenderer(EntityRendererProvider.Context context, String model) {
		super(context, model.equals("sky_rocket")
				? new SkyRocketModel()
				: new FuseGeoModel<>(model));
		if (!model.equals("sky_rocket")) {
			addRenderLayer(new PyroGlowLayer<>(this));
		}
		this.shadowRadius = 0.25F;
	}

	@Override
	protected void applyRotations(
			FireworkTubeEntity animatable,
			PoseStack poseStack,
			float ageInTicks,
			float rotationYaw,
			float partialTick) {
		double pivot = EntityContactBoxes.pivotY(animatable);
		poseStack.translate(0.0, pivot, 0.0);
		poseStack.mulPose(EntityContactBoxes.rotation(animatable, partialTick));
		poseStack.translate(0.0, -pivot, 0.0);
	}
}
