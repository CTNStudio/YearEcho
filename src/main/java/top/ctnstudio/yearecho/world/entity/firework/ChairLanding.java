package top.ctnstudio.yearecho.world.entity.firework;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

class ChairLanding {
	private static final double HARD_IMPACT = 0.7;

	static boolean deflect(RocketChairEntity chair, Vec3 motion) {
		Vec3 after = chair.getDeltaMovement();
		Vec3 normal = motion.subtract(after);
		if (normal.length() > HARD_IMPACT) return false;
		chair.setDeltaMovement(after.subtract(normal.scale(0.48)));
		chair.kickOnLanding();
		return true;
	}

	static void handle(RocketChairEntity chair, Vec3 motion) {
		Vec3 after = chair.getDeltaMovement();
		if (chair.verticalCollision) { chair.setDeltaMovement(after.x, 0, after.z); }
		if (chair.isInWater()) {
			return;
		}

		double impact = rebound(chair, motion, after);
		if (chair.level() instanceof ServerLevel server) {
			applyImpact(chair, server, motion, impact);
		}
	}

	private static double rebound(RocketChairEntity chair, Vec3 motion, Vec3 after) {
		double wall = chair.horizontalCollision ? motion.subtract(after).horizontalDistance() : 0;
		double impact = Math.max(wall, chair.verticalCollision ? Math.abs(motion.y) : 0);
		if (impact > HARD_IMPACT) {
			chair.setDeltaMovement(after.x * 0.7 - (motion.x - after.x) * 0.48, Math.min(0.42, impact * 0.28),
					after.z * 0.7 - (motion.z - after.z) * 0.48);
		}
		return impact;
	}

	private static void applyImpact(RocketChairEntity chair, ServerLevel server, Vec3 motion, double impact) {
		if (chair.onGround() && motion.y < -0.12) {
			chair.kickOnLanding();
		}
		boolean hard = impact > HARD_IMPACT;
		if (hard) {
			server.broadcastEntityEvent(chair, (byte) 61);
			if (chair.horizontalCollision && chair.isVehicle()) {
				chair.getFirstPassenger().hurt(chair.damageSources().flyIntoWall(), (float) ((impact - 0.55) * (chair.bamboo() ? 5 : 4)));
			}
		}
		if (hard || chair.onGround() && motion.horizontalDistance() > 0.28) {
			chair.impactEffects(server, hard);
		}
	}
}
