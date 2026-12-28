package top.ctnstudio.yearecho.client.decoration;

import com.mojang.math.Axis;
import org.joml.Matrix4f;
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
	private static final Identifier SPARK = YearEcho.id("textures/particle/firecracker_spark.png");
	private static final Identifier IGNITION = YearEcho.id("textures/particle/two_stage_spark.png");
	private static final Identifier LIGHTER = YearEcho.id("textures/particle/lighter_flame.png");

	private FirstPersonParticleRenderer() {}

	static void draw(SubmitNodeCollector buffers, Matrix4f inverse, Vector3f viewPosition, HandParticle particle, float partial) {
		var texture = switch (particle.effect()) {
			case SPARKLER -> IGNITION;
			case LIGHTER -> LIGHTER;
			case LAUNCH, CHAIN, FUSE -> SPARK;
		};
		float progress = particle.progress(partial);
		float half = particle.size(progress) * 0.5F;
		int color = particle.color(progress);
		var poses = new PoseStack();
		poses.mulPose(inverse);
		poses.translate(viewPosition.x, viewPosition.y, viewPosition.z);
		poses.mulPose(Axis.ZP.rotation(particle.rotation()));
		var layer = particle.effect() == FirstPersonParticleEmitter.Effect.SPARKLER
				? RenderTypes.eyes(texture) : RenderTypes.entityTranslucent(texture);
		buffers.submitCustomGeometry(poses, layer,
				(pose, output) -> quad(output, pose, -half, -half, half, half, color, 0xF000F0));
	}

	static void draw(SubmitNodeCollector buffers, Matrix4f inverse, Vector3f viewPosition, IncenseParticle particle, float partial) {
		var sprite = particle.sprite();
		int color = particle.color();
		int light = particle.light(partial);
		float half = particle.halfSize(partial);
		var poses = new PoseStack();
		poses.mulPose(inverse);
		poses.translate(viewPosition.x, viewPosition.y, viewPosition.z);
		buffers.submitCustomGeometry(poses, RenderTypes.entityCutout(sprite.atlasLocation()),
				(pose, output) -> quad(sprite.wrap(output), pose, -half, -half, half, half, color, light));
	}

	private static void quad(VertexConsumer output, PoseStack.Pose pose, float left, float bottom, float right, float top, int color, int light) {
		output.addVertex(pose, left, bottom, 0).setColor(color).setUv(0, 1)
				.setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
		output.addVertex(pose, right, bottom, 0).setColor(color).setUv(1, 1)
				.setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
		output.addVertex(pose, right, top, 0).setColor(color).setUv(1, 0)
				.setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
		output.addVertex(pose, left, top, 0).setColor(color).setUv(0, 0)
				.setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
	}
}
