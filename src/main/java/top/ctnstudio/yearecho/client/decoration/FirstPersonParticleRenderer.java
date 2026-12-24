package top.ctnstudio.yearecho.client.decoration;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.joml.Vector3f;
import top.ctnstudio.yearecho.YearEcho;

/** Draws hand-local particles during the hand pass, after the world particle pass. */
final class FirstPersonParticleRenderer {
	private static final Identifier FIRE = YearEcho.identifier("textures/particle/fire.png");
	private static final Identifier LIGHTER = YearEcho.identifier("textures/particle/lighter_flame.png");

	private FirstPersonParticleRenderer() {}

	static void fire(PoseStack poses, SubmitNodeCollector buffers, Vector3f localPosition, float size, float alpha) {
		poses.pushPose();
		poses.translate(localPosition.x, localPosition.y, localPosition.z);
		int color = ((int) (Math.max(0.0F, Math.min(1.0F, alpha)) * 255.0F) << 24) | 0xFFFFFF;
		float half = size * 0.5F;
		buffers.submitCustomGeometry(poses, RenderTypes.entityTranslucent(LIGHTER),
				(pose, output) -> quad(output, pose, -half, -half, half, half, color));
		poses.popPose();
	}

	static void fireViewSpace(SubmitNodeCollector buffers, Vector3f viewPosition, float size, float alpha) {
		PoseStack poses = new PoseStack();
		poses.translate(viewPosition.x, viewPosition.y, viewPosition.z);
		int color = ((int) (Math.max(0.0F, Math.min(1.0F, alpha)) * 255.0F) << 24) | 0xFFFFFF;
		buffers.submitCustomGeometry(poses, RenderTypes.entityTranslucent(FIRE),
				(pose, output) -> quad(output, pose, -size * 0.5F, -size * 0.5F, size * 0.5F, size * 0.5F, color));
	}

	private static void quad(VertexConsumer output, PoseStack.Pose pose, float left, float bottom, float right, float top, int color) {
		output.addVertex(pose, left, bottom, 0).setColor(color).setUv(0, 1)
				.setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, 0, 0, 1);
		output.addVertex(pose, right, bottom, 0).setColor(color).setUv(1, 1)
				.setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, 0, 0, 1);
		output.addVertex(pose, right, top, 0).setColor(color).setUv(1, 0)
				.setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, 0, 0, 1);
		output.addVertex(pose, left, top, 0).setColor(color).setUv(0, 0)
				.setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, 0, 0, 1);
	}
}
