package top.ctnstudio.yearecho.client.effect;

import top.ctnstudio.yearecho.client.decoration.BigRedModel;
import top.ctnstudio.yearecho.common.entity.firecracker.BigRedFirecracker;
import top.ctnstudio.yearecho.common.resource.FireworkLocators;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import top.ctnstudio.yearecho.common.entity.firework.FireworkTubeEntity;
import top.ctnstudio.yearecho.common.entity.firework.FireworkCarrierEntity;
import top.ctnstudio.yearecho.common.entity.firework.FirecrackerChainEntity;
import top.ctnstudio.yearecho.common.entity.firework.TwoStageFirecrackerEntity;
import top.ctnstudio.yearecho.common.entity.projectile.firecracker.ThrownFirecracker;
import top.ctnstudio.yearecho.common.resource.ModParticleEffects;
import top.ctnstudio.yearecho.util.collision.EntityContactBoxes;

public final class IgnitionSparks {
	public static final Vec3 FIRECRACKER_TIP = FireworkLocators.spark("firecracker_normal");

	public static void emit(Level level, Vec3 position) {
		if (!level.isClientSide()) return;
		FestivalParticles.emit(level, position, ModParticleEffects.TWO_STAGE_SPARK);
	}

	public static void emitSparkler(Level level, Vec3 position) {
		if (level.isClientSide()) FestivalParticles.emitSparkler(level, position);
	}

	public static void tick(Entity entity) {
		if (!entity.level().isClientSide()) return;

		boolean particles = (entity.tickCount + entity.getId()) % 2 == 0;
		if (entity instanceof BigRedFirecracker red) {
			tickSections(red, particles);
			return;
		}
		if (!particles) return;

		Vec3 tip;
		if (entity instanceof ThrownFirecracker cracker && cracker.isLit()) {
			Vec3 local = cracker.isLarge() ? FireworkLocators.spark("firecracker_large") : FIRECRACKER_TIP;
			tip = EntityContactBoxes.localToWorldPosition(cracker, local, 1.0F);
		} else if (entity instanceof FireworkCarrierEntity carrier && carrier.isIgnited() && carrier.getFuseTicks() > 0) {
			tip = carrierTip(carrier);
		} else if (entity instanceof FirecrackerChainEntity simple && simple.isBurning() && simple.getPoppedCount() == 0) {
			tip = EntityContactBoxes.localToWorldPosition(simple, FireworkLocators.CHAIN_SPARK, 1.0F);
		} else {
			return;
		}
		FuseSound.sustain(entity, tip, false);
		emit(entity.level(), tip);
	}

	private static Vec3 carrierTip(FireworkCarrierEntity carrier) {
		if (carrier instanceof TwoStageFirecrackerEntity twoStage) return twoStage.fuseTipWorldPosition(1.0F);

		String model = "firework_tube_large";
		if (carrier instanceof FireworkTubeEntity firework) {
			model = firework.isRocket() ? "firework_rocket" : firework.isLongTube() ? "firework_tube_long" : "firework_tube_normal";
		}
		return EntityContactBoxes.localToWorldPosition(carrier, FireworkLocators.spark(model), 1.0F);
	}

	private static void tickSections(BigRedFirecracker red, boolean particles) {
		for (int i = 0; i < red.size(); i++) {
			if (!red.section(i).burning()) continue;

			var spark = BigRedModel.spark(red, i);
			FuseSound.sustain(red.section(i), spark, false);
			if (particles) {
				emit(red.level(), spark);
			}
		}
	}
}
