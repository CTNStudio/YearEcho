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
	static final Identifier FIRE = YearEcho.id("textures/particle/fire.png");
	static final Identifier SPARK = YearEcho.id("textures/particle/firecracker_spark.png");
	static final Identifier STAR = YearEcho.id("textures/particle/sparkler_star.png");
	private static final Identifier LIGHTER = YearEcho.id("textures/particle/lighter_flame.png");

	private FirstPersonParticleRenderer() {}

	static void fire(PoseStack poses, SubmitNodeCollector buffers, Vector3f localPosition, float size, float alpha) {
		var tip = poses.last().pose().transformPosition(new Vector3f(localPosition));
		fireViewSpace(buffers, tip, size, alpha, LIGHTER, 0xffffff);
	}

	static void fireViewSpace(SubmitNodeCollector buffers, Vector3f viewPosition, float size, float alpha,
			Identifier texture, int rgb) {
		PoseStack poses = new PoseStack();
		poses.translate(viewPosition.x, viewPosition.y, viewPosition.z);
		int color = ((int) (Math.max(0.0F, Math.min(1.0F, alpha)) * 255.0F) << 24) | rgb;
		buffers.submitCustomGeometry(poses, RenderTypes.entityTranslucent(texture),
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
