package top.ctnstudio.yearecho.client.effect;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.mesdag.particlestorm.particle.MolangParticleEngine;
import org.mesdag.particlestorm.particle.ParticleEmitter;
import top.ctnstudio.yearecho.common.resource.ModParticleEffects;
import top.ctnstudio.yearecho.world.item.firecracker.SparklerItem;

import java.util.HashMap;
import java.util.Map;

/** World emitters follow a hand or a dropped stack. Emitted particles stay in world space. */
public class SparklerSparks {
	private static final Map<Source, Active> ACTIVE = new HashMap<>();

	public static void follow(Entity owner, HumanoidArm arm, Vec3 tip) {
		var source = new Source(owner, arm);
		var active = ACTIVE.get(source);
		if (active == null || active.emitter.isRemoved()) {
			var emitter = new ParticleEmitter(owner.level(), tip, ModParticleEffects.SPARKLER);
			MolangParticleEngine.INSTANCE.addEmitter(emitter);
			active = new Active(emitter);
			ACTIVE.put(source, active);
		}
		active.emitter.setPos(tip);
		active.lastTick = owner.level().getGameTime();
	}

	public static void tick() {
		var client = Minecraft.getInstance();
		if (client.isPaused()) return;

		ACTIVE.forEach((source, active) -> {
			if (!source.valid(client) || source.owner.level().getGameTime() - active.lastTick > 1) {
				active.emitter.remove();
			}
		});
		ACTIVE.values().removeIf(active -> active.emitter.isRemoved());
	}

	public static void clear() {
		ACTIVE.values().forEach(active -> active.emitter.remove());
		ACTIVE.clear();
	}

	private record Source(Entity owner, HumanoidArm arm) {
		boolean valid(Minecraft client) {
			if (owner.isRemoved() || owner.level() != client.level) return false;
			if (owner instanceof ItemEntity item) return SparklerItem.isLit(item.getItem());
			if (!(owner instanceof Player player)) return false;
			if (owner == client.getCameraEntity() && client.options.getCameraType().isFirstPerson()) return false;

			return SparklerItem.isLit(player.getMainArm() == arm ? player.getMainHandItem() : player.getOffhandItem());
		}
	}

	private static class Active {
		private final ParticleEmitter emitter;
		private long lastTick;

		Active(ParticleEmitter emitter) {
			this.emitter = emitter;
		}
	}
}
