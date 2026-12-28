package top.ctnstudio.yearecho.client.effect;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4x3f;
import org.joml.Quaternionf;
import org.mesdag.particlestorm.particle.MolangParticleEngine;
import org.mesdag.particlestorm.particle.ParticleEmitter;
import top.ctnstudio.yearecho.common.resource.ModParticleEffects;

public final class FestivalParticles {
	private static final boolean STORM_LOADED = ModList.get().isLoaded("particlestorm");

	public static void emit(Level level, Vec3 position, ResourceLocation effect) {
		emit(level, position, effect, null);
	}

	public static void emit(Level level, Vec3 position, ResourceLocation effect, @Nullable Quaternionf orientation) {
		if (STORM_LOADED) {
			Storm.emit(level, position, effect, orientation);
			return;
		}
		if (effect.equals(ModParticleEffects.CHAIN_SPARK) || effect.equals(ModParticleEffects.CHAIN_IGNITION)
				|| effect.equals(ModParticleEffects.CHAIN_FLASH)) {
			emitFallbackSpark(position, 1.0F / 3.0F);
			return;
		}
		var fallback = effect.equals(ModParticleEffects.TWO_STAGE_SMOKE) ? ParticleTypes.SMOKE : ParticleTypes.FIREWORK;
		level.addParticle(fallback, position.x, position.y, position.z, 0.0, 0.025, 0.0);
	}

	private static void emitFallbackSpark(Vec3 position, float scale) {
		var spark = Minecraft.getInstance().particleEngine.createParticle(ParticleTypes.FIREWORK,
				position.x, position.y, position.z, 0, 0.025, 0);
		if (spark != null) {
			spark.scale(scale);
		}
	}

	private static final class Storm {
		static void emit(Level level, Vec3 position, ResourceLocation effect, @Nullable Quaternionf orientation) {
			ParticleEmitter emitter = new ParticleEmitter(level, position, effect);
			if (orientation != null) {
				emitter.getVars().setValue("variable.yearecho_fuse_size_bonus", instance -> 0.045F);
				emitter.setLocalSpace(new Matrix4x3f().rotation(orientation), false);
			}
			MolangParticleEngine.INSTANCE.addEmitter(emitter);
		}
	}
}
