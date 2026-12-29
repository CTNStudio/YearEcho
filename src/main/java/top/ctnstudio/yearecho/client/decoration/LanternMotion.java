package top.ctnstudio.yearecho.client.decoration;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.level.block.state.BlockState;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.world.item.festival.LanternRiddleItem;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import top.ctnstudio.yearecho.world.block.decoration.FestivalFixture;

/** 用客户端已收到的爆响位置计算衰减回摆，跨世界互不影响。 */
public class LanternMotion {
	private static final Map<Level, Deque<Pulse>> PULSES = new WeakHashMap<>();
	private static final int DURATION = 60;

	/** 沿用灯体变换，客户端只接收是否挂题的标记。 */
	static void drawPaper(BlockState state, PoseStack poses, SubmitNodeCollector buffers, int light, int color) {
		if (!state.hasProperty(LanternRiddleItem.HANGING) || !state.getValue(LanternRiddleItem.HANGING)) return;
		poses.pushPose();
		poses.translate(0, -0.12, 0.015);
		poses.scale(0.32F, 0.48F, 1);
		PaperRenderer.layer(poses, buffers, YearEcho.id("textures/item/lantern_riddle.png"),
				state.getValue(FestivalFixture.LIT) ? 0xF000F0 : light, color, false);
		poses.popPose();
	}

	public static void burst(Level level, Vec3 origin) {
		Deque<Pulse> pulses = PULSES.computeIfAbsent(level, ignored -> new ArrayDeque<>());
		if (pulses.size() >= 48) {
			pulses.removeFirst();
		}
		pulses.addLast(new Pulse(level.getGameTime(), origin));
	}

	public static float angle(FestivalFixture.Display display, float partialTick) {
		Level level = display.getLevel();
		if (level == null) return 0;
		long now = level.getGameTime();
		double time = now + partialTick + (display.getBlockPos().asLong() & 255);
		double sway = Math.sin(time * 0.065) * 4 + Math.sin(time * 0.031) * 1.5;
		Deque<Pulse> pulses = PULSES.get(level);
		if (pulses == null || pulses.isEmpty()) return (float) sway;
		Vec3 center = display.getBlockPos().getCenter();
		double impulse = 0;
		for (Pulse pulse : pulses) {
			double elapsed = now - pulse.tick + partialTick;
			if (elapsed < 0 || elapsed >= DURATION) continue;
			double distance = pulse.origin.distanceTo(center);
			if (distance >= 12) continue;
			double decay = (1 - elapsed / DURATION) * (1 - distance / 12);
			impulse += Math.sin(elapsed * 0.32) * 18 * decay * decay;
		}
		return (float) (sway + Math.max(-24, Math.min(24, impulse)));
	}

	private record Pulse(long tick, Vec3 origin) {
	}
}
