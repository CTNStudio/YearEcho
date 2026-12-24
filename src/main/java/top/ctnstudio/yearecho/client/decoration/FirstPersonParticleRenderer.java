package top.ctnstudio.yearecho.client.decoration;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;
import top.ctnstudio.yearecho.YearEcho;

/** Draws hand-local particles during the hand pass, after the world particle pass. */
final class FirstPersonParticleRenderer {
	private static final ResourceLocation FIRE = YearEcho.identifier("textures/particle/fire.png");
	private static final ResourceLocation LIGHTER = YearEcho.identifier("textures/particle/lighter_flame.png");

	private FirstPersonParticleRenderer() {}

	static void fire(PoseStack poses, MultiBufferSource buffers, Vector3f localPosition, float size, float alpha) {
		poses.pushPose();
		poses.translate(localPosition.x, localPosition.y, localPosition.z);
		VertexConsumer output = buffers.getBuffer(RenderType.entityTranslucent(LIGHTER));
		int color = ((int) (Math.max(0.0F, Math.min(1.0F, alpha)) * 255.0F) << 24) | 0xFFFFFF;
		float half = size * 0.5F;
		var pose = poses.last();
		quad(output, pose, -half, -half, half, half, color);
		poses.popPose();
	}

	static void fireViewSpace(MultiBufferSource buffers, Vector3f viewPosition, float size, float alpha) {
		PoseStack poses = new PoseStack();
		poses.translate(viewPosition.x, viewPosition.y, viewPosition.z);
		VertexConsumer output = buffers.getBuffer(RenderType.entityTranslucent(FIRE));
		int color = ((int) (Math.max(0.0F, Math.min(1.0F, alpha)) * 255.0F) << 24) | 0xFFFFFF;
		quad(output, poses.last(), -size * 0.5F, -size * 0.5F, size * 0.5F, size * 0.5F, color);
	}

	private static void quad(VertexConsumer output, PoseStack.Pose pose, float left, float bottom, float right, float top, int color) {
		vertex(output, pose, left, bottom, 0, 0, 1, color);
		vertex(output, pose, right, bottom, 1, 1, 1, color);
		vertex(output, pose, right, top, 1, 0, 1, color);
		vertex(output, pose, left, top, 0, 0, 1, color);
	}

	private static void vertex(VertexConsumer output, PoseStack.Pose pose, float x, float y,
	                           float u, float v, float normalZ, int color) {
		output.vertex(pose.pose(), x, y, 0).color(color).uv(u, v)
				.overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0)
				.normal(pose.normal(), 0, 0, normalZ).endVertex();
	}
}
