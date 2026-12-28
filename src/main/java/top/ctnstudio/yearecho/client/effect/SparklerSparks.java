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

/** Keeps a single world emitter per visible hand or dropped stack. */
public class SparklerSparks {
	private static final Map<Source, ParticleEmitter> ACTIVE = new HashMap<>();
	private static final Map<Source, Long> TOUCHED = new HashMap<>();

	public static void follow(Player player, HumanoidArm arm, Vec3 tip) {
		update(new Source(player, arm), tip);
	}

	public static void followDrop(ItemEntity drop) {
		var now = drop.level().getGameTime();
		double remaining = (double) SparklerItem.remaining(drop.getItem(), now) / SparklerItem.BURN_DURATION;
		// Ground models use half scale. Vanilla raises their bottom above the bobbing origin.
		double bob = 0.1 + Math.sin(drop.tickCount / 10.0 + drop.bobOffs) * 0.1;
		double height = bob + 1.0 / 16 + (5 + 10 * remaining) / 32;
		update(new Source(drop, HumanoidArm.RIGHT), drop.position().add(0, height, 0));
	}

	private static void update(Source source, Vec3 tip) {
		var level = source.entity.level();
		var emitter = ACTIVE.get(source);
		if (emitter == null || emitter.isRemoved()) {
			emitter = new ParticleEmitter(level, tip, ModParticleEffects.SPARKLER);
			MolangParticleEngine.INSTANCE.addEmitter(emitter);
			ACTIVE.put(source, emitter);
		} else {
			emitter.setPos(tip);
		}
		TOUCHED.put(source, level.getGameTime());
	}

	public static void tick() {
		var client = Minecraft.getInstance();
		ACTIVE.entrySet().removeIf(entry -> {
			var source = entry.getKey();
			if (source.active(client) && source.entity.level().getGameTime() - TOUCHED.get(source) <= 2) return false;
			entry.getValue().remove();
			TOUCHED.remove(source);
			return true;
		});
	}

	public static void clear() {
		ACTIVE.values().forEach(ParticleEmitter::remove);
		ACTIVE.clear();
		TOUCHED.clear();
	}

	private record Source(Entity entity, HumanoidArm arm) {
		boolean active(Minecraft client) {
			if (entity.isRemoved() || entity.level() != client.level) return false;
			if (entity instanceof ItemEntity drop) return SparklerItem.isLit(drop.getItem());
			if (!(entity instanceof Player player)) return false;
			if (player == client.getCameraEntity() && client.options.getCameraType().isFirstPerson()) return false;
			return SparklerItem.isLit(arm == player.getMainArm() ? player.getMainHandItem() : player.getOffhandItem());
		}
	}
}
