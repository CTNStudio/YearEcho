package top.ctnstudio.yearecho.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.particle.Particle;
import top.ctnstudio.yearecho.client.firework.CompactSpark;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.FireworkParticles;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ctnstudio.yearecho.client.effect.firework.FireworkEffects;

@Mixin(FireworkParticles.Starter.class)
public abstract class FireworkStarterMixin {
	@ModifyExpressionValue(method = "createParticle", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/particle/ParticleEngine;createParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)Lnet/minecraft/client/particle/Particle;"))
	private Particle yearEcho$markSpark(Particle particle) {
		if ((Object) this instanceof FireworkEffects.VisualStarter starter && starter.compact()
				&& particle instanceof CompactSpark spark) {
			spark.yearEcho$compact();
		}
		return particle;
	}

	// The first call plays the blast. The second plays the optional twinkle.
	@WrapOperation(method = "tick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/multiplayer/ClientLevel;playLocalSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V"))
	private void yearEcho$playSound(ClientLevel level, double x, double y, double z, SoundEvent sound,
	                               SoundSource source, float volume, float pitch, boolean delay, Operation<Void> original) {
		if ((Object) this instanceof FireworkEffects.VisualStarter) { return; }
		// Vanilla samples use 16 blocks per unit of volume for both calls.
		original.call(level, x, y, z, sound, source, 1.875F, pitch, delay);
	}
}
