package top.ctnstudio.yearecho.client.render.entity;

import net.minecraft.resources.ResourceLocation;
import top.ctnstudio.yearecho.client.render.geo.SimpleGeoModel;
import top.ctnstudio.yearecho.common.resource.ModGeoResources;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import top.ctnstudio.yearecho.world.entity.firework.RocketChairEntity;

public class RocketChairRenderer extends FestivalGeoRenderer<RocketChairEntity> {
	private static final ResourceLocation OAK = ModGeoResources.texture("oak_rocket_chair");
	private static final ResourceLocation BAMBOO = ModGeoResources.texture("bamboo_rocket_chair");

	public RocketChairRenderer(EntityRendererProvider.Context context) {
		super(context, new SimpleGeoModel<RocketChairEntity>("rocket_chair") {
			@Override
			public ResourceLocation getTextureResource(RocketChairEntity chair) {
				return chair.bamboo() ? BAMBOO : OAK;
			}
		});
		addRenderLayer(new PyroGlowLayer<>(this));
		shadowRadius = 0.55F;
	}

	@Override
	public void render(RocketChairEntity chair, float yaw, float partial, PoseStack poses, MultiBufferSource buffers, int light) {
		var client = Minecraft.getInstance();
		if (client.player != null && client.options.getCameraType().isFirstPerson() && client.getCameraEntity() == client.player
				&& chair.getFirstPassenger() == client.player) return;

		super.render(chair, yaw, partial, poses, buffers, light);
	}

	@Override
	protected void applyRotations(RocketChairEntity chair, PoseStack poses, float age, float yaw, float partial) {
		poses.translate(0, RocketChairEntity.SEAT, 0);
		poses.mulPose(chair.attitude(partial).rotateY(Mth.PI));
		poses.translate(0, -RocketChairEntity.SEAT, 0);
	}
}
