package top.ctnstudio.yearecho.client.render;

import top.ctnstudio.yearecho.world.entity.physics.PhysicsPropEntity;
import top.ctnstudio.yearecho.world.entity.projectile.firecracker.ThrownSnapCracker;
import top.ctnstudio.yearecho.util.collision.EntityContactBoxes;
import top.ctnstudio.yearecho.common.collision.OrientedBox;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class ContactBoxRenderer {
	public static void render(Entity entity, float partialTick) {
		if (!(entity instanceof PhysicsPropEntity) && !(entity instanceof ThrownSnapCracker)) {
			return;
		}

		Vec3 origin = entity.getPosition(partialTick);
		for (OrientedBox part : EntityContactBoxes.at(entity, origin, partialTick).parts()) {
			drawPart(part);
		}
	}

	private static void drawPart(OrientedBox obb) {
		Vec3 center = obb.center();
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

		for (int index = 0; index < corners.length; index++) {
			for (int bit = 1; bit <= 4; bit <<= 1) {
				if ((index & bit) == 0) { Gizmos.line(corners[index], corners[index | bit], 0xFF00F2FF); }
			}
		}
	}
}
