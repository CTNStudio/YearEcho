package top.ctnstudio.yearecho.client.decoration;

import com.mojang.math.Axis;
import org.joml.Matrix4f;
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
	private static final ResourceLocation SPARK = YearEcho.id("textures/particle/firecracker_spark.png");
	private static final ResourceLocation IGNITION = YearEcho.id("textures/particle/two_stage_spark.png");
	private static final ResourceLocation LIGHTER = YearEcho.id("textures/particle/lighter_flame.png");

	private FirstPersonParticleRenderer() {}

	static void draw(MultiBufferSource buffers, Matrix4f inverse, Vector3f viewPosition, HandParticle particle, float partial) {
		var texture = switch (particle.effect()) {
			case SPARKLER -> IGNITION;
			case LIGHTER -> LIGHTER;
			case LAUNCH, CHAIN, FUSE -> SPARK;
		};
		float progress = particle.progress(partial);
		float half = particle.size(progress) * 0.5F;
		int color = particle.color(progress);
		var poses = new PoseStack();
		poses.mulPoseMatrix(inverse);
		poses.translate(viewPosition.x, viewPosition.y, viewPosition.z);
		poses.mulPose(Axis.ZP.rotation(particle.rotation()));
		var output = buffers.getBuffer(particle.effect() == FirstPersonParticleEmitter.Effect.SPARKLER
				? RenderType.eyes(texture) : RenderType.entityTranslucent(texture));
		quad(output, poses.last(), -half, -half, half, half, color, 0xF000F0);
	}

	static void draw(MultiBufferSource buffers, Matrix4f inverse, Vector3f viewPosition, IncenseParticle particle, float partial) {
		var sprite = particle.sprite();
		int color = particle.color();
		int light = particle.light(partial);
		float half = particle.halfSize(partial);
		var poses = new PoseStack();
		poses.mulPoseMatrix(inverse);
		poses.translate(viewPosition.x, viewPosition.y, viewPosition.z);
		var output = sprite.wrap(buffers.getBuffer(RenderType.entityCutoutNoCull(sprite.atlasLocation())));
		quad(output, poses.last(), -half, -half, half, half, color, light);
	}

	private static void quad(VertexConsumer output, PoseStack.Pose pose, float left, float bottom, float right, float top, int color, int light) {
		vertex(output, pose, left, bottom, 0, 0, 1, color, light);
		vertex(output, pose, right, bottom, 1, 1, 1, color, light);
		vertex(output, pose, right, top, 1, 0, 1, color, light);
		vertex(output, pose, left, top, 0, 0, 1, color, light);
	}

	private static void vertex(VertexConsumer output, PoseStack.Pose pose, float x, float y,
	                           float u, float v, float normalZ, int color, int light) {
		output.vertex(pose.pose(), x, y, 0).color(color).uv(u, v)
				.overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
				.normal(pose.normal(), 0, 0, normalZ).endVertex();
	}
}
