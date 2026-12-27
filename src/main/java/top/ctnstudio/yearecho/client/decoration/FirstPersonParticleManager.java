package top.ctnstudio.yearecho.client.decoration;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import top.ctnstudio.yearecho.client.decoration.FirstPersonParticleEmitter.Effect;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;

public class FirstPersonParticleManager {
	private static final EnumMap<HumanoidArm, FirstPersonParticleEmitter> HANDS = new EnumMap<>(HumanoidArm.class);
	private static final List<HandParticle> PARTICLES = new ArrayList<>();
	private static final List<IncenseParticle> INCENSE = new ArrayList<>();
	private static final EnumMap<HumanoidArm, Vec3> TIPS = new EnumMap<>(HumanoidArm.class);
	private static final long[] LAST_TIP = {-1, -1};
	private static LocalPlayer owner;

	public static void reload(ResourceManager resources) {
		clear();
		FirstPersonParticleEmitter.reload(resources);
		IncenseParticle.reload(resources);
	}

	static void follow(HumanoidArm arm, Effect effect, Vector3f tip) {
		sync(arm, effect, HeldEffects.worldPoint(tip));
	}

	static void incense(HumanoidArm arm, Vector3f localTip) {
		var client = Minecraft.getInstance();
		if (client.player == null || client.level == null) return;

		bind(client.player);
		var tip = HeldEffects.worldPoint(localTip);
		TIPS.put(arm, tip);
		long now = client.level.getGameTime();
		if (client.isPaused() || LAST_TIP[arm.ordinal()] == now) return;

		LAST_TIP[arm.ordinal()] = now;
		if (now % 6 == 0 && INCENSE.stream().filter(p -> p.arm == arm && p.isFlame()).count() < 2) {
			INCENSE.add(new IncenseParticle(client.level, arm, tip, false));
		}
		if (now % 10 == 0) {
			INCENSE.add(new IncenseParticle(client.level, arm, tip, true));
		}
	}

	static void sync(HumanoidArm arm, Effect effect, Vec3 position) {
		var client = Minecraft.getInstance();
		if (client.player == null || client.isPaused()) return;

		bind(client.player);
		var emitter = HANDS.get(arm);
		if (emitter == null || emitter.effect != effect) {
			emitter = new FirstPersonParticleEmitter(effect, position);
			HANDS.put(arm, emitter);
		}
		emitter.follow(position, owner.level().getGameTime(), PARTICLES);
	}

	static void launch(HumanoidArm arm, Vec3 mouth) {
		stop(arm);
		sync(arm, Effect.LAUNCH, mouth);
		var source = HANDS.get(arm);
		if (source == null) return;

		// 筒口深度约一格，以投影间距衔接瞄准线。飞行尾迹仍由原版火箭绘制。
		Vec3 aim = owner.getEyePosition().add(owner.getLookAngle().scale(5));
		var random = owner.getRandom();
		for (int i = 1; i < 36; i++) {
			double progress = i / 36.0;
			Vec3 point = mouth.lerp(aim, progress / (5 - 4 * progress)).offsetRandom(random, 0.025F);
			PARTICLES.add(new HandParticle(source, point, Vec3.ZERO, 7 + random.nextInt(3), 0, 1, 0));
		}
	}

	static void stop(HumanoidArm arm) {
		HANDS.remove(arm);
	}

	private static void bind(LocalPlayer player) {
		if (owner != player) {
			if (owner != null) {
				clear();
			}
			owner = player;
		}
	}

	public static void tick() {
		var client = Minecraft.getInstance();
		if (client.player == null) {
			clear();
			return;
		}
		bind(client.player);
		if (!HeldEffects.matchesView(client, client.player, true) || client.options.hideGui) {
			clearParticles();
			return;
		}
		if (client.isPaused()) return;

		LighterHandAnimator.tick(owner);
		long now = owner.level().getGameTime();
		HANDS.values().removeIf(e -> now - e.lastTouched > 2);
		PARTICLES.removeIf(HandParticle::advance);
		INCENSE.removeIf(IncenseParticle::advance);
	}

	// Detached particles outlive their emitting hand. Draw once after both item poses have been submitted.
	public static void renderHandParticles(SubmitNodeCollector buffers, float partial) {
		var client = Minecraft.getInstance();
		if (owner == null || client.player != owner || !HeldEffects.matchesView(client, owner, true)) return;

		INCENSE.removeIf(p -> p.isFlame() && !TIPS.containsKey(p.arm));
		if (INCENSE.isEmpty() && PARTICLES.isEmpty()) {
			TIPS.clear();
			return;
		}

		var camera = client.gameRenderer.getMainCamera();
		var origin = camera.position();
		var inverse = new Matrix4f(RenderSystem.getModelViewMatrix()).invert();
		for (var particle : INCENSE) {
			var offset = particle.location(TIPS.get(particle.arm), partial).subtract(origin).toVector3f();
			camera.rotation().transformInverse(offset);
			FirstPersonParticleRenderer.draw(buffers, inverse, offset, particle, partial);
		}
		TIPS.clear();
		for (var particle : PARTICLES) {
			var offset = particle.location(partial).subtract(origin).toVector3f();
			camera.rotation().transformInverse(offset);
			FirstPersonParticleRenderer.draw(buffers, inverse, offset, particle, partial);
		}
	}

	private static void clearParticles() {
		HANDS.clear();
		PARTICLES.clear();
		INCENSE.clear();
		TIPS.clear();
		Arrays.fill(LAST_TIP, -1);
		LighterHandAnimator.clear();
	}

	public static void clear() {
		clearParticles();
		owner = null;
		HeldEffects.clearHands();
	}
}
