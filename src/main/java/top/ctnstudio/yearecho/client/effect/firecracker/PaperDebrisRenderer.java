package top.ctnstudio.yearecho.client.effect.firecracker;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import top.ctnstudio.yearecho.YearEcho;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

import java.util.ArrayList;

public final class PaperDebrisRenderer {
	private static final Identifier WHITE = YearEcho.id("textures/particle/firecracker_confetti.png");

	private PaperDebrisRenderer() {}

	public static void render(SubmitCustomGeometryEvent event) {
		Minecraft client = Minecraft.getInstance();
		var scraps = PaperDebris.visibleIn(client.level);
		if (scraps.isEmpty()) return;
		float partial = client.getDeltaTracker().getGameTimeDeltaPartialTick(true);
		Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
		RenderType type = RenderTypes.entityTranslucent(WHITE, false);
		var visible = new ArrayList<FoldedScrap>();
		for (PaperScrap scrap : scraps) {
			if (PaperDebris.visible(scrap, camera)) {
				visible.add(new FoldedScrap(scrap, camera, partial));
			}
		}
		if (visible.isEmpty()) return;
		event.getSubmitNodeCollector().submitCustomGeometry(event.getPoseStack(), type, (pose, vertices) -> {
			for (FoldedScrap scrap : visible) { scrap.draw(pose, vertices); }
		});
	}

	private static class FoldedScrap {
		private final Vec3 center;
		private final double yaw, tilt, halfWidth, halfLength;
		private final float bend;
		private final int color, light;

		FoldedScrap(PaperScrap scrap, Vec3 camera, float partial) {
			center = scrap.previous.lerp(scrap.position, partial).subtract(camera).add(0, scrap.lift, 0);
			yaw = scrap.oldYaw + (scrap.yaw - scrap.oldYaw) * partial;
			tilt = scrap.oldTilt + (scrap.tilt - scrap.oldTilt) * partial;
			float scale = scrap.drawScale(partial);
			halfWidth = scrap.halfWidth * scale;
			halfLength = scrap.halfLength * scale;
			bend = scrap.bend();
			color = scrap.color;
			light = scrap.light;
		}

		void draw(PoseStack.Pose pose, VertexConsumer vertices) {
			double sin = Math.sin(yaw), cos = Math.cos(yaw);
			Vec3 length = new Vec3(cos * Math.cos(tilt), Math.sin(tilt), sin * Math.cos(tilt)).scale(halfLength);
			Vec3 width = new Vec3(sin, 0, -cos).scale(halfWidth);
			Vec3 normal = new Vec3(-cos * Math.sin(tilt), Math.cos(tilt), -sin * Math.sin(tilt));
			if (normal.y < 0) { normal = normal.scale(-1); }
			Vec3 end = center.add(length);
			Vec3 start = center.subtract(length);
			Vec3 fold = center.add(normal.scale(bend * length.length()));
			face(pose, vertices, start, fold, width, normal);
			face(pose, vertices, fold, end, width, normal);
		}

		private void face(PoseStack.Pose pose, VertexConsumer vertices, Vec3 start, Vec3 end, Vec3 width, Vec3 normal) {
			vertex(pose, vertices, start.subtract(width), normal);
			vertex(pose, vertices, end.subtract(width), normal);
			vertex(pose, vertices, end.add(width), normal);
			vertex(pose, vertices, start.add(width), normal);
		}

		private void vertex(PoseStack.Pose pose, VertexConsumer vertices, Vec3 point, Vec3 normal) {
			vertices.addVertex(pose, (float) point.x, (float) point.y, (float) point.z)
					.setColor(color >> 16, color >> 8 & 255, color & 255, 255)
					.setUv(0.5F, 0.5F)
					.setOverlay(OverlayTexture.NO_OVERLAY)
					.setLight(light)
					.setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
		}
	}
}
