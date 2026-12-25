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
		profile = effect == Effect.INCENSE ? null : new Profile(effect, position);
	}

	static void reload(ResourceManager manager) {
		DEFINITIONS.clear();
		for (var effect : Effect.values()) {
			if (effect == Effect.INCENSE) continue;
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
		if (effect == Effect.INCENSE) {
			if (now % 6 == 0) {
				particles.add(HandParticle.incense(this, false));
			}
			if (now % 10 == 0) {
				particles.add(HandParticle.incense(this, true));
			}
			return;
		}
		if (effect == Effect.SPARKLER && now % 2 != 0 || effect == Effect.LAUNCH && !fresh) return;

		profile.context.setPos(pos);
		int count = emissionCount(fresh);
		for (int i = 0; i < count; i++) {
			particles.add(profile.create(this, random));
		}
	}

	private int emissionCount(boolean fresh) {
		float rate = profile.rate.calculate(profile.context);
		if (effect != Effect.LIGHTER) return Mth.clamp((int) rate, 0, 64);
		if (fresh) {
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
		SPARKLER("hand_ignition_spark", 0.64F),
		FUSE("firecracker_spark", 0.4F),
		LAUNCH("firework_launch_spark", 0.35F),
		LIGHTER("lighter_flame", 0.24F),
		INCENSE("incense_flame", 1);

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

		Profile(Effect effect, Vec3 position) {
			context = new ParticleEmitter(Minecraft.getInstance().level, position, YearEcho.id(effect.name));
			var parser = new MolangParser(context.getVars());
			var data = DEFINITIONS.get(effect);
			boolean steady = effect == Effect.LIGHTER;
			var emission = data.getAsJsonObject(steady ? "minecraft:emitter_rate_steady" : "minecraft:emitter_rate_instant");
			rate = expression(parser, emission.get(steady ? "spawn_rate" : "num_particles"));
			speed = expression(parser, data.get("minecraft:particle_initial_speed"));
			life = expression(parser, data.getAsJsonObject("minecraft:particle_lifetime_expression").get("max_lifetime"));
			var dir = data.getAsJsonObject("minecraft:emitter_shape_point").getAsJsonArray("direction");
			x = expression(parser, dir.get(0));
			y = expression(parser, dir.get(1));
			z = expression(parser, dir.get(2));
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
			var direction = new Vec3(x.calculate(context), y.calculate(context), z.calculate(context));
			var velocity = direction.normalize().scale(speed.calculate(context) * scale / 20);
			return new HandParticle(emitter, velocity, life.calculate(context) * 20, gravity * scale / 400,
					1 - drag / 20, random.nextFloat(), false);
		}
	}
}
