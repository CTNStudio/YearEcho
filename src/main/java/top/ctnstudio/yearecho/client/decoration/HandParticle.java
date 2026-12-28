package top.ctnstudio.yearecho.client.decoration;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import top.ctnstudio.yearecho.client.decoration.FirstPersonParticleEmitter.Effect;

class HandParticle {
	private final FirstPersonParticleEmitter source;
	private final int rgb;
	private final float lifetime;
	private final float gravity;
	private final float retention;
	private final float variation;
	private Vec3 velocity;
	private Vec3 previous;
	private Vec3 position;
	private int age;

	HandParticle(FirstPersonParticleEmitter source, Vec3 origin, Vec3 velocity, float lifetime, float gravity,
			float retention, float variation) {
		this.source = source;
		rgb = source.effect == Effect.SPARKLER ? source.sparkColor() : 0;
		this.velocity = velocity;
		this.lifetime = Math.max(1, lifetime);
		this.gravity = gravity;
		this.retention = retention;
		this.variation = variation;
		previous = position = origin;
	}

	boolean from(FirstPersonParticleEmitter emitter) {
		return source == emitter;
	}

	Effect effect() {
		return source.effect;
	}

	boolean advance() {
		if (++age >= lifetime) return true;

		previous = position;
		if (effect() == Effect.SPARKLER) {
			moveSpark();
		} else {
			position = position.add(velocity);
		}
		velocity = velocity.scale(retention).add(0, gravity, 0);
		return false;
	}

	private void moveSpark() {
		var level = Minecraft.getInstance().level;
		if (level == null) return;

		var bounds = AABB.ofSize(position, 0.001, 0.001, 0.001);
		var move = Entity.collideBoundingBox(null, velocity, bounds, level, List.of());
		position = position.add(move);
		if (!move.equals(velocity)) {
			velocity = velocity.multiply(move.x == velocity.x ? 0.5 : -0.3,
					move.y == velocity.y ? 0.5 : -0.3, move.z == velocity.z ? 0.5 : -0.3);
		}
	}

	Vec3 location(float partial) {
		if (effect() == Effect.LIGHTER) return source.flamePosition((float) velocity.y * (age + partial));
		return previous.lerp(position, partial);
	}

	float progress(float partial) {
		return Mth.clamp((age + partial) / lifetime, 0, 1);
	}

	float size(float progress) {
		return switch (effect()) {
			case SPARKLER -> Math.max(0, 0.3F - progress * (0.2F + variation));
			case LIGHTER -> 0.4F * (1 - progress) * effect().scale;
			case LAUNCH -> 0.08F * effect().scale;
			case CHAIN -> 0.03F * effect().scale;
			case FUSE -> 0.09F * effect().scale;
		};
	}

	float rotation() {
		return effect() == Effect.LIGHTER ? (variation - 0.5F) * Mth.TWO_PI : 0;
	}

	int color(float progress) {
		float left = 1 - progress;
		if (effect() == Effect.SPARKLER) return (int) ((0.1F + left * 0.9F) * 255) << 24 | rgb;
		if (effect() == Effect.LIGHTER) {
			return argb(0.1F + left * 0.9F, 0.5F + 0.5F * left, left * left, 0);
		}

		float fade = Math.max(0, (progress - 0.6F) / 0.4F);
		float warm = Math.min(1, progress / 0.6F);
		return argb(1 - fade, 1, (255 - warm * 39 - fade * 109) / 255, (255 - warm * 100 - fade * 112) / 255);
	}

	private static int argb(float alpha, float red, float green, float blue) {
		return (int) (255 * alpha) << 24 | (int) (255 * red) << 16 | (int) (255 * green) << 8 | (int) (255 * blue);
	}
}
