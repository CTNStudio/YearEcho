package top.ctnstudio.yearecho.common.firework;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import top.ctnstudio.yearecho.api.firework.FireworkProgram;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;

import java.lang.ref.WeakReference;

public final class ShowRocketFlight {
	// Impact and sound events run synchronously on the ticking thread. A rocket can leave the level
	// on its first impact before vanilla dispatches its launch sound.
	private static final ThreadLocal<FlightTick> CURRENT = new ThreadLocal<>();

	public static void begin(FireworkRocketEntity rocket, @Nullable FireworkProgram program, int life, boolean attached) {
		boolean customSound = life == 0 && !rocket.isSilent() && (program != null || rocket.getItem().has(YearEchoDataComponents.TUBE_LAUNCH.get()));
		boolean skipBlock = !attached && program != null && program.shot(0).trigger() != FireworkProgram.Trigger.IMPACT;
		if (!customSound && !skipBlock) {
			CURRENT.remove();
			return;
		}

		CURRENT.set(new FlightTick(new WeakReference<>(rocket), rocket.level().getGameTime(), customSound, skipBlock));
	}

	public static boolean ignoresBlock(FireworkRocketEntity rocket) {
		var tick = CURRENT.get();
		return tick != null && tick.skipBlock && tick.rocket.get() == rocket && tick.time == rocket.level().getGameTime();
	}

	public static boolean takeLaunch(ServerLevel level, Vec3 origin) {
		var tick = CURRENT.get();
		if (tick == null || !tick.customSound || tick.time != level.getGameTime()) return false;

		var rocket = tick.rocket.get();
		if (rocket == null || rocket.level() != level || !rocket.position().equals(origin)) return false;

		CURRENT.remove();
		return true;
	}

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
			rocket.setDeltaMovement(movement.x / 1.15, movement.y - 0.04, movement.z / 1.15);
		}
	}

	private record FlightTick(WeakReference<FireworkRocketEntity> rocket, long time, boolean customSound, boolean skipBlock) {}
}
