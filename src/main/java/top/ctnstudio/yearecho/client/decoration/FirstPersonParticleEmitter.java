package top.ctnstudio.yearecho.client.decoration;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.mesdag.particlestorm.data.molang.FloatMolangExp;
import org.mesdag.particlestorm.data.molang.compiler.MolangParser;
import org.mesdag.particlestorm.particle.ParticleEmitter;
import top.ctnstudio.yearecho.YearEcho;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.EnumMap;
import java.util.List;

class FirstPersonParticleEmitter {
	private static final float MAX_SLOPE = (float) Math.tan(0.55);
	private static final EnumMap<Effect, JsonObject> DEFINITIONS = new EnumMap<>(Effect.class);
	private final Vector3f drag = new Vector3f();
	private final Quaternionf tiltRotation = new Quaternionf();
	private final RandomSource random = RandomSource.create();
	private final Profile profile;
	final Effect effect;
	Vec3 pos;
	long lastTouched = Long.MIN_VALUE;
	private long lastFrame;
	private float carry;

	FirstPersonParticleEmitter(Effect effect, Vec3 position) {
		this.effect = effect;
		pos = position;
		profile = new Profile(effect, position);
	}

	static void reload(ResourceManager manager) {
		DEFINITIONS.clear();
		for (var effect : Effect.values()) {
			var path = YearEcho.id("particle_definitions/" + effect.name + ".json");
			try (var reader = manager.openAsReader(path)) {
				DEFINITIONS.put(effect, JsonParser.parseReader(reader).getAsJsonObject()
						.getAsJsonObject("particle_effect").getAsJsonObject("components"));
			} catch (IOException error) {
				throw new UncheckedIOException(error);
			}
		}
	}

	void follow(Vec3 tip, long now, List<HandParticle> particles) {
		if (effect == Effect.LIGHTER) {
			tilt(tip);
		}
		pos = tip;
		if (lastTouched == now) return;

		boolean fresh = lastTouched == Long.MIN_VALUE;
		lastTouched = now;
		if (effect == Effect.LAUNCH && !fresh) return;

		profile.context.setPos(pos);
		int count = emissionCount(fresh);
		if (effect == Effect.SPARKLER) {
			int active = 0;
			for (var particle : particles) {
				if (particle.from(this) && ++active >= profile.limit) return;
			}
			count = Math.min(count, profile.limit - active);
		}
		for (int i = 0; i < count; i++) {
			particles.add(profile.create(this, random));
		}
	}

	int sparkColor() {
		int color = 0;
		for (var channel : profile.rgb) {
			color = color << 8 | (int) (channel.calculate(profile.context) * 255);
		}
		return color;
	}

	Vec3 rebound(Vec3 velocity, Vec3 normal) {
		var impact = normal.scale(velocity.dot(normal));
		var tangent = velocity.subtract(impact);
		var drag = Math.min(profile.friction, tangent.length());
		return tangent.subtract(tangent.normalize().scale(drag)).subtract(impact.scale(profile.bounce));
	}

	private int emissionCount(boolean fresh) {
		float rate = profile.rate.calculate(profile.context);
		if (effect != Effect.LIGHTER && effect != Effect.SPARKLER) return Mth.clamp((int) rate, 0, 64);
		if (fresh && effect == Effect.LIGHTER) {
			carry = 1 - Math.min(1, rate / 20);
		}
		carry += rate / 20;
		int count = Mth.clamp((int) carry, 0, 64);
		carry -= count;
		return count;
	}

	Vec3 flamePosition(float height) {
		return pos.add(new Vec3(tiltRotation.transform(new Vector3f(0, height, 0))));
	}

	private Quaternionf tilt(Vec3 worldTip) {
		long now = Util.getNanos();
		float dt = Mth.clamp((now - lastFrame) * 1.0E-9F, 1F / 240, 0.1F);
		lastFrame = now;
		Vec3 delta = worldTip.subtract(pos);
		if (delta.lengthSqr() > 4) {
			drag.zero();
			return tiltRotation.identity();
		}
		var wind = delta.toVector3f().mul(-0.06F / dt);
		wind.y *= 0.5F;
		drag.lerp(wind, 1 - (float) Math.exp(-12 * dt));
		if (drag.lengthSquared() > 1) {
			drag.normalize();
		}
		// 垂直气流改变倾斜幅度，限制水平斜率，避免跳跃时翻转火苗。
		var direction = new Vector3f(drag.x, 0, drag.z);
		float up = Math.max(0.5F, 1 + drag.y);
		float limit = MAX_SLOPE * up;
		if (direction.lengthSquared() > limit * limit) {
			direction.normalize(limit);
		}
		direction.y = up;
		return tiltRotation.rotationTo(0, 1, 0, direction.x, direction.y, direction.z);
	}

	enum Effect {
		SPARKLER("sparkler", 1.0F),
		FUSE("firecracker_spark", 0.4F),
		CHAIN("chain_spark", 0.4F),
		LAUNCH("firework_launch_spark", 0.35F),
		LIGHTER("lighter_flame", 0.24F);

		final String name;
		final float scale;

		Effect(String name, float scale) {
			this.name = name;
			this.scale = scale;
		}
	}

	// Use ParticleStorm for the resource expressions, never register a second world emitter.
	private static class Profile {
		final ParticleEmitter context;
		final FloatMolangExp rate;
		final FloatMolangExp speed;
		final FloatMolangExp life;
		final FloatMolangExp x;
		final FloatMolangExp y;
		final FloatMolangExp z;
		final float gravity;
		final float drag;
		final FloatMolangExp[] rgb = new FloatMolangExp[3];
		float bounce;
		float friction;
		int limit;

		Profile(Effect effect, Vec3 position) {
			context = new ParticleEmitter(Minecraft.getInstance().level, position, YearEcho.id(effect.name));
			var parser = new MolangParser(context.getVars());
			var data = DEFINITIONS.get(effect);
			boolean steady = effect == Effect.LIGHTER || effect == Effect.SPARKLER;
			var emission = data.getAsJsonObject(steady ? "minecraft:emitter_rate_steady" : "minecraft:emitter_rate_instant");
			rate = expression(parser, emission.get(steady ? "spawn_rate" : "num_particles"));
			speed = expression(parser, data.get("minecraft:particle_initial_speed"));
			life = expression(parser, data.getAsJsonObject("minecraft:particle_lifetime_expression").get("max_lifetime"));
			var dir = data.getAsJsonObject("minecraft:emitter_shape_point").getAsJsonArray("direction");
			x = dir == null ? null : expression(parser, dir.get(0));
			y = dir == null ? null : expression(parser, dir.get(1));
			z = dir == null ? null : expression(parser, dir.get(2));
			if (effect == Effect.SPARKLER) {
				var tint = data.getAsJsonObject("minecraft:particle_appearance_tinting").getAsJsonArray("color");
				for (int i = 0; i < rgb.length; i++) {
					rgb[i] = expression(parser, tint.get(i));
				}
				var collision = data.getAsJsonObject("minecraft:particle_motion_collision");
				bounce = collision.get("coefficient_of_restitution").getAsFloat();
				friction = collision.get("collision_drag").getAsFloat() / 20;
				limit = emission.get("max_particles").getAsInt();
			}
			var motion = data.getAsJsonObject("minecraft:particle_motion_dynamic");
			gravity = motion.has("linear_acceleration") ? motion.getAsJsonArray("linear_acceleration").get(1).getAsFloat() : 0;
			drag = motion.has("linear_drag_coefficient") ? motion.get("linear_drag_coefficient").getAsFloat() : 0;
		}

		private static FloatMolangExp expression(MolangParser parser, JsonElement value) {
			if (value.getAsJsonPrimitive().isNumber()) return FloatMolangExp.ofConstant(value.getAsFloat());

			var exp = FloatMolangExp.ofExpression(value.getAsString());
			exp.compile(parser);
			return exp;
		}

		HandParticle create(FirstPersonParticleEmitter emitter, RandomSource random) {
			float scale = emitter.effect.scale;
			var direction = x == null ? new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian())
					: new Vec3(x.calculate(context), y.calculate(context), z.calculate(context));
			var velocity = direction.normalize().scale(speed.calculate(context) * scale / 20);
			return new HandParticle(emitter, emitter.pos, velocity, life.calculate(context) * 20, gravity * scale / 400,
					1 - drag / 20, random.nextFloat());
		}
	}
}
