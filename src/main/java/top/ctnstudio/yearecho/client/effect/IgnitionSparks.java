package top.ctnstudio.yearecho.client.effect;

import top.ctnstudio.yearecho.client.decoration.BigRedModel;
import top.ctnstudio.yearecho.world.entity.firecracker.BigRedFirecracker;
import top.ctnstudio.yearecho.common.resource.FireworkLocators;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import top.ctnstudio.yearecho.world.entity.firework.FireworkTubeEntity;
import top.ctnstudio.yearecho.world.entity.firework.FireworkCarrierEntity;
import top.ctnstudio.yearecho.world.entity.firework.FirecrackerChainEntity;
import top.ctnstudio.yearecho.world.entity.firework.TwoStageFirecrackerEntity;
import top.ctnstudio.yearecho.world.entity.projectile.firecracker.ThrownFirecracker;
import top.ctnstudio.yearecho.common.resource.ModParticleEffects;
import top.ctnstudio.yearecho.util.collision.EntityContactBoxes;

public final class IgnitionSparks {
	private static final double[] CHARGE = {0, 0.2, -0.3, 0.45, -0.55, 0.7, -0.85, 1, -1.2, 1.4, -1.6};


	public static void emit(Level level, Vec3 position) {
		emit(level, position, false);
	}

	public static void emit(Level level, Vec3 position, boolean chain) {
		if (!level.isClientSide()) return;

		FestivalParticles.emit(level, position, chain ? ModParticleEffects.CHAIN_IGNITION : ModParticleEffects.TWO_STAGE_SPARK);
	}

	public static void emitSparkler(Level level, Vec3 position) {
		if (level.isClientSide()) { FestivalParticles.emitSparkler(level, position); }
	}

	public static void tick(Entity entity) {
		if (!entity.level().isClientSide()) return;

		boolean particles = (entity.tickCount + entity.getId()) % 2 == 0;
		if (entity instanceof BigRedFirecracker red) {
			tickSections(red, particles);
			return;
		}
		Vec3 tip = burningTip(entity);
		if (tip == null) return;

		FuseSound.sustain(entity, tip, false);
		if (particles) {
			emit(entity.level(), tip, entity instanceof FirecrackerChainEntity);
		}
	}

	private static Vec3 burningTip(Entity entity) {
		if (entity instanceof ThrownFirecracker cracker && cracker.isLit() && !cracker.shouldHideFuse()) {
			String model = cracker.isLarge() ? "firecracker_large" : "firecracker_normal";
			Vec3 local = FireworkLocators.fuseTip(model, cracker.fuseRemainingRatio(1));
			return EntityContactBoxes.localToWorldPosition(cracker, local, 1.0F);
		}
		if (entity instanceof FirecrackerChainEntity chain && chain.isBurning() && chain.getPoppedCount() == 0) {
			return chain.sparkPosition();
		}
		if (!(entity instanceof FireworkCarrierEntity carrier) || !carrier.isIgnited() || carrier.shouldHideFuse()) return null;
		if (carrier instanceof TwoStageFirecrackerEntity twoStage) return twoStage.fuseTipWorldPosition(1.0F);

		String model = "firework_tube_large";
		if (carrier instanceof FireworkTubeEntity tube) {
			if (tube.isSkyMonkey()) {
				int tick = Math.clamp(10 - tube.getFuseTicks(), 0, 10);
				var local = new Vec3(2.15 / 16, 8.15 / 16, 0).zRot((float) Math.toRadians(CHARGE[tick]));
				return EntityContactBoxes.localToWorldPosition(tube, local, 1.0F);
			}
			model = tube.isRocket() ? "firework_rocket" : tube.isLongTube() ? "firework_tube_long" : "firework_tube_normal";
		}
		Vec3 local = FireworkLocators.fuseTip(model, carrier.fuseRemainingRatio(1));
		return EntityContactBoxes.localToWorldPosition(carrier, local, 1.0F);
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
