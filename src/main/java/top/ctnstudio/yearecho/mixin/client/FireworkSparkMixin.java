package top.ctnstudio.yearecho.mixin.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SimpleAnimatedParticle;
import net.minecraft.client.particle.SpriteSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import top.ctnstudio.yearecho.client.firework.CompactSpark;

@Mixin(targets = "net.minecraft.client.particle.FireworkParticles$SparkParticle")
public abstract class FireworkSparkMixin extends SimpleAnimatedParticle implements CompactSpark {
	@Unique
	private boolean yearEcho$compact;

	protected FireworkSparkMixin(ClientLevel level, double x, double y, double z, SpriteSet sprites, float gravity) {
		super(level, x, y, z, sprites, gravity);
	}

	@Override
	public void yearEcho$compact() {
		yearEcho$compact = true;
	}

	// 每次实际位移都包括重力和阻力。尾迹从已缩放的位置出生，只缩放其后续位移。
	@Override
	public void move(double x, double y, double z) {
		if (yearEcho$compact) {
			super.move(CompactSpark.displacement(x), CompactSpark.displacement(y), CompactSpark.displacement(z));
		} else {
			super.move(x, y, z);
		}
	}

	@ModifyArg(method = "tick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/particle/ParticleEngine;add(Lnet/minecraft/client/particle/Particle;)V"))
	private Particle yearEcho$inheritScale(Particle child) {
		if (yearEcho$compact && child instanceof CompactSpark spark) {
			spark.yearEcho$compact();
		}
		return child;
	}
}
