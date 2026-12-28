package top.ctnstudio.yearecho.client.decoration;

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

/** 每只手或掉落实体独立持有世界发射器，已产生的火星不跟随棒尖。 */
public class SparklerSparks {
	// 低帧率时客户端会补跑多个逻辑刻，容许一次补帧，熄灭和换手仍逐刻检查。
	private static final int RENDER_TIMEOUT = 12;
	private static final Map<Source, ParticleEmitter> ACTIVE = new HashMap<>();
	private static final Map<Source, Long> LAST_FRAME = new HashMap<>();

	static boolean burning(Player player, HumanoidArm arm) {
		return SparklerItem.isLit(arm == player.getMainArm() ? player.getMainHandItem() : player.getOffhandItem());
	}

	static void follow(Entity entity, HumanoidArm arm, Vec3 tip) {
		Source source = new Source(entity, arm);
		ParticleEmitter emitter = ACTIVE.get(source);
		if (emitter == null || emitter.isRemoved()) {
			emitter = new ParticleEmitter(entity.level(), tip, ModParticleEffects.SPARKLER);
			ACTIVE.put(source, emitter);
			MolangParticleEngine.INSTANCE.addEmitter(emitter);
		}
		emitter.posO = tip;
		emitter.setPos(tip);
		LAST_FRAME.put(source, entity.level().getGameTime());
	}

	/** 切视角、熄灭、拾取或停止渲染后关闭循环发射。 */
	public static void tick() {
		Minecraft minecraft = Minecraft.getInstance();
		ACTIVE.entrySet().removeIf(entry -> {
			Source source = entry.getKey();
			if (source.active(minecraft) && minecraft.level.getGameTime() - LAST_FRAME.get(source) <= RENDER_TIMEOUT) return false;

			entry.getValue().remove();
			LAST_FRAME.remove(source);
			return true;
		});
	}

	static void clear() {
		ACTIVE.values().forEach(ParticleEmitter::remove);
		ACTIVE.clear();
		LAST_FRAME.clear();
	}

	private record Source(Entity entity, HumanoidArm arm) {
		boolean active(Minecraft minecraft) {
			if (entity.isRemoved() || entity.level() != minecraft.level) return false;
			if (entity instanceof ItemEntity drop) return SparklerItem.isLit(drop.getItem());

			return entity instanceof Player player && HeldEffects.matchesView(minecraft, player, false) && burning(player, arm);
		}
	}
}
