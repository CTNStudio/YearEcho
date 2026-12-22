package top.ctnstudio.yearecho.client.decoration;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;
import top.ctnstudio.yearecho.common.resource.ModGeoResources;

public final class LighterModel {
	private static FixtureMesh body;
	private static FixtureMesh lid;
	private static Vector3f flame;
	private static Vector3f pivot;

	private LighterModel() {}

	public static void reload(ResourceManager resources) {
		var geometry = FixtureMesh.geometry(resources, ModGeoResources.model("lighter"));
		ResourceLocation texture = ModGeoResources.texture("lighter");
		body = new FixtureMesh(texture);
		body.bake(geometry, "body", 0);
		lid = new FixtureMesh(texture);
		lid.bake(geometry, "lid", 0);
		flame = FixtureMesh.locator(geometry, "body", "flame");
		pivot = FixtureMesh.pivot(geometry, "lid");
	}

	static Vector3f render(PoseStack poses, MultiBufferSource buffers, int light, float open) {
		if (body == null) return new Vector3f();
		body.draw(poses, buffers, light);
		poses.pushPose();
		poses.translate(pivot.x, pivot.y, pivot.z);
		poses.mulPose(Axis.ZP.rotationDegrees(122.5F * Math.max(0.0F, Math.min(1.0F, open))));
		poses.translate(-pivot.x, -pivot.y, -pivot.z);
		lid.draw(poses, buffers, light);
		poses.popPose();
		return new Vector3f(flame);
	}

	static void renderFlame(PoseStack poses, MultiBufferSource buffers, float open) {
		if (open >= 0.72F && flame != null) {
			FirstPersonParticleRenderer.fire(poses, buffers, flame, 0.11F + open * 0.03F, 0.95F);
		}
	}
}
