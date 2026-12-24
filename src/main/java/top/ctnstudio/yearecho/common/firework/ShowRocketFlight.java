package top.ctnstudio.yearecho.common.firework;

import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.phys.Vec3;
import top.ctnstudio.yearecho.api.firework.FireworkProgram;

public final class ShowRocketFlight {
	public static int advance(FireworkRocketEntity rocket, FireworkProgram program, int life, int lifetime) {
		var shot = program.shot(0);
		if (life == 0) {
			lifetime = 10 * (shot.flight() + 1) + program.fuse() - 1;
			Vec3 initial = rocket.isShotAtAngle() ? rocket.getDeltaMovement() : new Vec3(0, 1, 0);
			rocket.setDeltaMovement(initial.normalize().scale(shot.speed() / 10.0));
		}
		int deadline = updateTrigger(rocket, shot.trigger(), life, lifetime);
		compensateAcceleration(rocket);
		return deadline;
	}

	private static int updateTrigger(FireworkRocketEntity rocket, FireworkProgram.Trigger trigger, int life, int lifetime) {
		Vec3 movement = rocket.getDeltaMovement();
		if (trigger == FireworkProgram.Trigger.APEX) {
			if (life > 0 && movement.y <= 0) {
				return life;
			}
			rocket.setDeltaMovement(movement.add(0, -0.05, 0));
			return 120;
		}
		if (trigger == FireworkProgram.Trigger.IMPACT) {
			if (life > 0) {
				rocket.setDeltaMovement(movement.add(0, -0.04, 0));
			}
			return 120;
		}
		return lifetime;
	}

	private static void compensateAcceleration(FireworkRocketEntity rocket) {
		if (!rocket.isShotAtAngle()) {
			Vec3 movement = rocket.getDeltaMovement();
			double factor = rocket.horizontalCollision ? 1.0 : 1.15;
			rocket.setDeltaMovement(movement.x / factor, movement.y - 0.04, movement.z / factor);
		}
	}
}
