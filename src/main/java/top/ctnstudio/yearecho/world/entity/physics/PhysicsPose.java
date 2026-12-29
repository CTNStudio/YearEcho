package top.ctnstudio.yearecho.world.entity.physics;

import org.joml.Quaternionf;

final class PhysicsPose {
	private PhysicsPose() {}

	static Quaternionf normalize(Quaternionf rotation) {
		float norm = rotation.lengthSquared();
		if (norm > 1E-8F && Float.isFinite(norm)) {
			rotation.normalize();
		} else {
			rotation.identity();
		}
		return rotation;
	}

	static boolean finiteSpin(float x, float y, float z) {
		return Float.isFinite(x * x + y * y + z * z);
	}
}
