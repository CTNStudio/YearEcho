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
import java.util.EnumMap;
import java.util.List;

public class FirstPersonParticleManager {
	private static final EnumMap<HumanoidArm, FirstPersonParticleEmitter> HANDS = new EnumMap<>(HumanoidArm.class);
	private static final List<HandParticle> PARTICLES = new ArrayList<>();
	private static LocalPlayer owner;

	public static void reload(ResourceManager resources) {
		clear();
		FirstPersonParticleEmitter.reload(resources);
	}

	static void follow(HumanoidArm arm, Effect effect, Vector3f tip) {
		sync(arm, effect, HeldEffects.worldPoint(tip));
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
	}

	// Detached particles outlive their emitting hand. Draw once after both item poses have been submitted.
	public static void renderHandParticles(SubmitNodeCollector buffers, float partial) {
		var client = Minecraft.getInstance();
		if (PARTICLES.isEmpty() || owner == null || client.player != owner || !HeldEffects.matchesView(client, owner, true)) return;

		var camera = client.gameRenderer.getMainCamera();
		var origin = camera.position();
		var inverse = new Matrix4f(RenderSystem.getModelViewMatrix()).invert();
		for (var particle : PARTICLES) {
			var offset = particle.location(partial).subtract(origin).toVector3f();
			camera.rotation().transformInverse(offset);
			FirstPersonParticleRenderer.draw(buffers, inverse, offset, particle, partial);
		}
	}

	private static void clearParticles() {
		HANDS.clear();
		PARTICLES.clear();
		LighterHandAnimator.clear();
	}

	public static void clear() {
		clearParticles();
		owner = null;
		HeldEffects.clearHands();
	}
}
