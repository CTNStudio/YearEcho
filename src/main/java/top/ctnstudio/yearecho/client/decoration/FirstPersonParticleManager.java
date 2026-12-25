package top.ctnstudio.yearecho.client.decoration;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import org.joml.Vector3f;

import java.util.EnumMap;

public class FirstPersonParticleManager {
	private static final EnumMap<HumanoidArm, FirstPersonParticleEmitter> HANDS = new EnumMap<>(HumanoidArm.class);

	static void render(HumanoidArm arm, Item item, Vector3f tip, MultiBufferSource buffers, float size, boolean sparkler, boolean incense) {
		var emitter = HANDS.get(arm);
		if (emitter == null || emitter.item != item) {
			emitter = new FirstPersonParticleEmitter(item);
			HANDS.put(arm, emitter);
		}
		emitter.render(buffers, tip, size, sparkler, incense);
	}

	static void launch(HumanoidArm arm, Item item) {
		HANDS.put(arm, new FirstPersonParticleEmitter(item));
	}

	static void renderLaunch(HumanoidArm arm, Item item, Vector3f tip, MultiBufferSource buffers) {
		var emitter = HANDS.get(arm);
		if (emitter != null && (emitter.item != item || !emitter.renderLaunch(buffers, tip))) {
			stop(arm);
		}
	}

	static void stop(HumanoidArm arm) {
		HANDS.remove(arm);
	}

	public static void tick() {
		var client = Minecraft.getInstance();
		if (client.player == null || !client.options.getCameraType().isFirstPerson() || client.options.hideGui) {
			clear();
			return;
		}
		if (client.isPaused()) return;

		LighterHandAnimator.tick(client.player);
		HANDS.values().removeIf(FirstPersonParticleEmitter::tick);
	}

	public static void clear() {
		HANDS.clear();
		LighterHandAnimator.clear();
		HeldEffects.clearHands();
	}
}
