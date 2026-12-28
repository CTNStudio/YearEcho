package top.ctnstudio.yearecho.mixin.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SimpleAnimatedParticle;
import net.minecraft.client.particle.SpriteSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import top.ctnstudio.yearecho.client.firework.BloomEffects;

@Mixin(targets = "net.minecraft.client.particle.FireworkParticles$SparkParticle")
public abstract class FireworkSparkMixin extends SimpleAnimatedParticle implements BloomEffects.CompactSpark {
	@Unique
	private boolean yearEcho$small;

	protected FireworkSparkMixin(ClientLevel level, double x, double y, double z, SpriteSet sprites, float gravity) {
		super(level, x, y, z, sprites, gravity);
	}

	@Override
	public void yearEcho$compact() {
		yearEcho$small = true;
		xd /= 3;
		yd /= 3;
		zd /= 3;
		gravity /= 3;
	}

	@ModifyArg(method = "tick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/particle/ParticleEngine;add(Lnet/minecraft/client/particle/Particle;)V"), index = 0)
	private Particle yearEcho$trail(Particle trail) {
		if (yearEcho$small && trail instanceof BloomEffects.CompactSpark spark) {
			spark.yearEcho$compact();
		}
		return trail;
	}
}
