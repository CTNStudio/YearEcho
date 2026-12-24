package top.ctnstudio.yearecho.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import top.ctnstudio.yearecho.world.entity.firework.RocketChairEntity;

public class RocketChairRenderer extends FestivalGeoRenderer<RocketChairEntity> {
	public RocketChairRenderer(EntityRendererProvider.Context context, String name) {
		super(context, name);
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
