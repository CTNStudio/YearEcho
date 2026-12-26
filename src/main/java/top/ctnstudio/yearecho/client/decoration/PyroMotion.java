package top.ctnstudio.yearecho.client.decoration;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import top.ctnstudio.yearecho.world.entity.projectile.firecracker.ThrownFirecracker;
import top.ctnstudio.yearecho.world.entity.firework.FireworkCarrierEntity;
import top.ctnstudio.yearecho.world.entity.firework.RocketChairEntity;

/** Values of the common pyro body and root animation, sampled for this render pass. */
public record PyroMotion(float x, float z, float pitch, float roll, float scale, float kick, PyroVisuals.Frame glow) {
	private static final PyroMotion IDLE = new PyroMotion(0, 0, 0, 0, 1, 0, PyroVisuals.OFF);

	public static PyroMotion sample(Entity entity, float partial) {
		String key = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath();
		if (entity instanceof ThrownFirecracker cracker) {
			if (!cracker.isLit() || cracker.shouldHideFuse()) return IDLE;
			return frame(cracker, cracker.isMatchCracker() ? "firecracker_match" : key, partial,
					cracker.remainingFuseTicks(partial), cracker.fuseRemainingRatio(partial), 0);
		}
		if (entity instanceof FireworkCarrierEntity tube) {
			long shot = tube.lastShotTime();
			float recoil = shot == Long.MIN_VALUE ? 0 : PyroVisuals.recoil(key, tube.level().getGameTime() - shot + partial);
			return frame(tube, key, partial, tube.remainingFuseTicks(partial), tube.fuseRemainingRatio(partial), recoil);
		}
		if (entity instanceof RocketChairEntity chair && chair.heat() > 50) {
			return frame(chair, key, partial, Math.max(1, 100 - chair.heat()), 1 - chair.heat() / 100, 0);
		}
		return IDLE;
	}

	private static PyroMotion frame(Entity entity, String key, float partial, float remaining, float ratio, float recoil) {
		return frame(key, entity.tickCount + (double) partial, remaining, ratio, recoil, entity.isInvisible());
	}

	static PyroMotion frame(String key, double ticks, float remaining, float ratio, float recoil, boolean invisible) {
		if (remaining <= 0 && recoil <= 0) return IDLE;
		double seconds = ticks / 20;
		float urgency = PyroVisuals.urgency(key, remaining);
		float amplitude = remaining > 0 ? 0.18F + 0.82F * urgency : 0;
		float pulse = (float) Math.sin(Math.toRadians(seconds * 1260 + (1 - ratio) * 360));
		float shake = (float) Math.sin(Math.toRadians(seconds * 3250));
		float size = remaining > 0 ? 1 + 0.006F * pulse + urgency * (0.067F + 0.012F * shake) : 1;
		float kick = recoil * (float) Math.cos((1 - recoil) * Math.PI * 2);
		var glow = invisible ? PyroVisuals.OFF : PyroVisuals.evaluate(key, remaining, ticks);
		return new PyroMotion(amplitude * (0.12F * pulse + 0.1F * urgency * shake),
				amplitude * 0.11F * (float) Math.cos(Math.toRadians(seconds * 2170)),
				(float) Math.toRadians(1.7F * amplitude * shake), (float) Math.toRadians(2.2F * amplitude * pulse),
				size, kick, glow);
	}
}
