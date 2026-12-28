package top.ctnstudio.yearecho.mixin.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.FireworkParticles;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import top.ctnstudio.yearecho.client.firework.CompactSpark;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import top.ctnstudio.yearecho.client.firework.BloomEffects;

@Mixin(FireworkParticles.Starter.class)
public abstract class FireworkStarterMixin {
	@Redirect(method = "createParticle", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/particle/ParticleEngine;createParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)Lnet/minecraft/client/particle/Particle;"))
	private Particle yearEcho$star(ParticleEngine engine, ParticleOptions options, double x, double y, double z,
	                               double dx, double dy, double dz) {
		Particle particle = engine.createParticle(options, x, y, z, dx, dy, dz);
		if ((Object) this instanceof BloomEffects.VisualStarter starter && starter.compact() && particle instanceof CompactSpark spark) {
			spark.yearEcho$compact();
		}
		return particle;
	}

	@Redirect(method = "tick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/multiplayer/ClientLevel;playLocalSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V"))
	private void yearEcho$playSound(ClientLevel level, double x, double y, double z, SoundEvent sound,
	                               SoundSource source, float volume, float pitch, boolean delay) {
		if ((Object) this instanceof BloomEffects.VisualStarter) return;

		level.playLocalSound(x, y, z, sound, source, 1.875F, pitch, delay);
	}
}
