package top.ctnstudio.yearecho.client.decoration;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import top.ctnstudio.yearecho.client.decoration.FirstPersonParticleEmitter.Effect;

class HandParticle {
	private final FirstPersonParticleEmitter source;
	private final float lifetime;
	private final float gravity;
	private final float retention;
	private final float variation;
	final boolean smoke;
	private Vec3 velocity;
	private Vec3 previous;
	private Vec3 position;
	private int age;

	HandParticle(FirstPersonParticleEmitter source, Vec3 velocity, float lifetime, float gravity,
			float retention, float variation, boolean smoke) {
		this.source = source;
		this.velocity = velocity;
		this.lifetime = Math.max(1, lifetime);
		this.gravity = gravity;
		this.retention = retention;
		this.variation = variation;
		this.smoke = smoke;
		previous = position = source.pos;
	}

	static HandParticle incense(FirstPersonParticleEmitter source, boolean smoke) {
		return new HandParticle(source, new Vec3(0, smoke ? 0.012 : 0, 0), smoke ? 13 : 10, 0, 1, 0, smoke);
	}

	Effect effect() {
		return source.effect;
	}

	boolean advance() {
		if (++age >= lifetime) return true;

		previous = position;
		position = position.add(velocity);
		velocity = velocity.scale(retention).add(0, gravity, 0);
		return false;
	}

	Vec3 location(float partial) {
		if (effect() == Effect.LIGHTER) return source.flamePosition((float) velocity.y * (age + partial));
		if (effect() == Effect.INCENSE && !smoke) return source.pos;
		return previous.lerp(position, partial);
	}

	float progress(float partial) {
		return Mth.clamp((age + partial) / lifetime, 0, 1);
	}

	float size(float progress) {
		return switch (effect()) {
			case SPARKLER -> (0.22F - progress * (0.14F + variation * 0.06F)) * effect().scale;
			case LIGHTER -> 0.4F * (1 - progress) * effect().scale;
			case LAUNCH -> 0.08F * effect().scale;
			case FUSE -> 0.09F * effect().scale;
			case INCENSE -> smoke ? 0.036F + progress * 0.04F : 0.028F;
		};
	}

	float rotation() {
		return effect() == Effect.LIGHTER ? (variation - 0.5F) * Mth.TWO_PI : 0;
	}

	int color(float progress) {
		float left = 1 - progress;
		if (effect() == Effect.SPARKLER || effect() == Effect.LIGHTER) {
			return argb(0.1F + left * 0.9F, 0.5F + 0.5F * left, left * left, 0);
		}
		if (effect() == Effect.INCENSE) return smoke ? argb(left * 0.45F, 0.6F, 0.6F, 0.6F) : 0xf2ffffff;

		float fade = Math.max(0, (progress - 0.6F) / 0.4F);
		float warm = Math.min(1, progress / 0.6F);
		return argb(1 - fade, 1, (255 - warm * 39 - fade * 109) / 255, (255 - warm * 100 - fade * 112) / 255);
	}

	private static int argb(float alpha, float red, float green, float blue) {
		return (int) (255 * alpha) << 24 | (int) (255 * red) << 16 | (int) (255 * green) << 8 | (int) (255 * blue);
	}
}
