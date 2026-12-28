package top.ctnstudio.yearecho.client.decoration;

import net.minecraft.client.particle.SpriteSet;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.particle.SimpleAnimatedParticle;
import top.ctnstudio.yearecho.client.firework.CompactSpark;

class SkyMonkeyChecks {
	static void run() {
		Spark normal = new Spark(Vec3.ZERO, false);
		Spark compact = new Spark(Vec3.ZERO, true);
		normal.setParticleSpeed(0.32, 0.75, -0.42);
		compact.setParticleSpeed(0.32, 0.75, -0.42);
		for (int tick = 0; tick < 48; tick++) {
			checkStep(normal, compact);
			if (tick % 2 == 0 && tick < 24) {
				Spark trail = new Spark(normal.position(), false);
				Spark smallTrail = new Spark(compact.position(), true);
				for (int age = 0; age < 24; age++) {
					checkStep(trail, smallTrail);
				}
			}
		}
	}

	private static void checkStep(Spark normal, Spark compact) {
		normal.tick();
		compact.tick();
		if (normal.position().distanceTo(compact.position().scale(3)) > 1.0E-8) {
			throw new AssertionError("Spark displacement mismatch " + normal.position() + " " + compact.position());
		}
	}

	// 直接运行原版 tick 与项目位移计算，无需世界、碰撞体或纹理图集。
	private static class Spark extends SimpleAnimatedParticle {
		private final boolean compact;

		Spark(Vec3 start, boolean compact) {
			super(null, start.x, start.y, start.z, null, 0.1F);
			hasPhysics = false;
			lifetime = 48;
			this.compact = compact;
		}

		@Override
		public void move(double x, double y, double z) {
			if (compact) {
				super.move(CompactSpark.displacement(x), CompactSpark.displacement(y), CompactSpark.displacement(z));
			} else {
				super.move(x, y, z);
			}
		}

		Vec3 position() {
			return new Vec3(x, y, z);
		}

		@Override
		public void setSpriteFromAge(SpriteSet sprites) {
			// 只核对运动，不提交纹理。
		}
	}
}
