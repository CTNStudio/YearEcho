package top.ctnstudio.yearecho.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import top.ctnstudio.yearecho.world.entity.physics.PhysicsPropEntity;
import top.ctnstudio.yearecho.world.entity.firework.ChainBodyPhysics;
import top.ctnstudio.yearecho.world.entity.firework.FirecrackerChainEntity;
import top.ctnstudio.yearecho.world.entity.projectile.firecracker.ThrownSnapCracker;
import top.ctnstudio.yearecho.util.collision.EntityContactBoxes;
import top.ctnstudio.yearecho.common.collision.OrientedBox;

public final class ContactBoxRenderer {
	private static final float OBB_RED = 0.0F;
	private static final float OBB_GREEN = 0.95F;
	private static final float OBB_BLUE = 1.0F;
	private static final float OBB_ALPHA = 1.0F;

	public static void render(PoseStack poseStack, VertexConsumer buffer, Entity entity, float partialTick) {
		if (!(entity instanceof PhysicsPropEntity) && !(entity instanceof ThrownSnapCracker)) {
			return;
		}

		double originX = Mth.lerp(partialTick, entity.xOld, entity.getX());
		double originY = Mth.lerp(partialTick, entity.yOld, entity.getY());
		double originZ = Mth.lerp(partialTick, entity.zOld, entity.getZ());

		Vec3 origin = new Vec3(originX, originY, originZ);
		PoseStack.Pose pose = poseStack.last();
		if (entity instanceof FirecrackerChainEntity chain) {
			drawString(pose, buffer, chain, origin, partialTick);
			return;
		}
		for (OrientedBox part : EntityContactBoxes.at(entity, origin, partialTick).parts()) {
			drawPart(pose, buffer, part, origin);
		}
	}

	private static void drawString(PoseStack.Pose pose, VertexConsumer buffer, FirecrackerChainEntity chain, Vec3 origin, float partialTick) {
		var links = chain.links().pose(origin, chain.getPhysicsRotation(partialTick), partialTick);
		int spent = chain.getPoppedCount() / FirecrackerChainEntity.PER_SECTION;
		for (int i = 0; i <= ChainBodyPhysics.TAIL; i++) {
			var box = links.collisionBox(i, spent);
			if (ChainBodyPhysics.TAIL - i < spent) {
				drawPart(pose, buffer, box, origin);
				continue;
			}
			Vec3 center = box.center().subtract(origin);
			drawCircle(pose, buffer, center, box.axisX(), box.axisY());
			drawCircle(pose, buffer, center, box.axisY(), box.axisZ());
			drawCircle(pose, buffer, center, box.axisZ(), box.axisX());
		}
	}

	private static void drawCircle(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center, Vec3 u, Vec3 v) {
		double radius = ChainBodyPhysics.CONTACT_RADIUS;
		Vec3 last = center.add(u.scale(radius));
		for (int i = 1; i <= 16; i++) {
			double angle = i * Math.PI / 8;
			Vec3 point = center.add(u.scale(Math.cos(angle) * radius)).add(v.scale(Math.sin(angle) * radius));
			drawEdge(pose, buffer, last, point, point.subtract(last).normalize());
			last = point;
		}
	}

	private static void drawPart(PoseStack.Pose pose, VertexConsumer buffer, OrientedBox obb, Vec3 origin) {
		Vec3 center = obb.center().subtract(origin);
		Vec3 axisX = obb.axisX();
		Vec3 axisY = obb.axisY();
		Vec3 axisZ = obb.axisZ();
		Vec3 halfX = axisX.scale(obb.halfExtents().x);
		Vec3 halfY = axisY.scale(obb.halfExtents().y);
		Vec3 halfZ = axisZ.scale(obb.halfExtents().z);

		Vec3[] corners = {
				center.subtract(halfX).subtract(halfY).subtract(halfZ),
				center.add(halfX).subtract(halfY).subtract(halfZ),
				center.subtract(halfX).add(halfY).subtract(halfZ),
				center.add(halfX).add(halfY).subtract(halfZ),
				center.subtract(halfX).subtract(halfY).add(halfZ),
				center.add(halfX).subtract(halfY).add(halfZ),
				center.subtract(halfX).add(halfY).add(halfZ),
				center.add(halfX).add(halfY).add(halfZ)
		};

		drawEdge(pose, buffer, corners[0], corners[1], axisX);
		drawEdge(pose, buffer, corners[2], corners[3], axisX);
		drawEdge(pose, buffer, corners[4], corners[5], axisX);
		drawEdge(pose, buffer, corners[6], corners[7], axisX);

		drawEdge(pose, buffer, corners[0], corners[2], axisY);
		drawEdge(pose, buffer, corners[1], corners[3], axisY);
		drawEdge(pose, buffer, corners[4], corners[6], axisY);
		drawEdge(pose, buffer, corners[5], corners[7], axisY);

		drawEdge(pose, buffer, corners[0], corners[4], axisZ);
		drawEdge(pose, buffer, corners[1], corners[5], axisZ);
		drawEdge(pose, buffer, corners[2], corners[6], axisZ);
		drawEdge(pose, buffer, corners[3], corners[7], axisZ);
	}

	private static void drawEdge(
			PoseStack.Pose pose, VertexConsumer buffer, Vec3 start, Vec3 end, Vec3 normal) {
		float normalX = (float) normal.x;
		float normalY = (float) normal.y;
		float normalZ = (float) normal.z;
		buffer.vertex(pose.pose(), (float) start.x, (float) start.y, (float) start.z)
				.color(OBB_RED, OBB_GREEN, OBB_BLUE, OBB_ALPHA)
				.normal(pose.normal(), normalX, normalY, normalZ).endVertex();
		buffer.vertex(pose.pose(), (float) end.x, (float) end.y, (float) end.z)
				.color(OBB_RED, OBB_GREEN, OBB_BLUE, OBB_ALPHA)
				.normal(pose.normal(), normalX, normalY, normalZ).endVertex();
	}
}
