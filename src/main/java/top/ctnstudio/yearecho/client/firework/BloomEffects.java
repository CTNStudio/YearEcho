package top.ctnstudio.yearecho.client.firework;

import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.FireworkParticles;
import top.ctnstudio.yearecho.registry.YearEchoSounds;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import java.util.List;
import top.ctnstudio.yearecho.api.firework.FireworkProgram;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.Entity;
import net.minecraft.client.particle.SimpleAnimatedParticle;
import top.ctnstudio.yearecho.client.effect.firecracker.FirecrackerEffects;
import top.ctnstudio.yearecho.common.firework.ShowItems;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.api.firework.BloomPattern;
import top.ctnstudio.yearecho.api.firework.FireworkProgram.Shot;

import java.util.ArrayDeque;
import java.util.Deque;

@EventBusSubscriber(modid = YearEcho.MOD_ID, value = Dist.CLIENT)
public final class BloomEffects {
	private static final Deque<BloomEffects> ACTIVE = new ArrayDeque<>();
	private final Level world;
	private final Vec3 center;
	private final Vec3 right;
	private final Vec3 forward;
	private final Vec3 up;
	private final Shot shot;
	private int age;
	private boolean compact;

	private BloomEffects(Level world, Vec3 center, Shot shot) {
		this.world = world;
		this.center = center;
		this.shot = shot;
		var eye = Minecraft.getInstance().gameRenderer.getMainCamera().position();
		var delta = eye.subtract(center);
		forward = delta.horizontalDistanceSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : new Vec3(delta.x, 0, delta.z).normalize();
		right = new Vec3(forward.z, 0, -forward.x);
		up = shot.canvas().size() == 0 || delta.lengthSqr() < 1.0E-6
				? new Vec3(0, 1, 0) : delta.normalize().cross(right).normalize();
	}

	public static void physical(Entity rocket, ItemStack stack) {
		var payload = ShowItems.inherited(stack);
		if (payload != null && !payload.explosions().isEmpty()) {
			FirecrackerEffects.rocketBurst(rocket.level(), rocket.position());
		}
		rocket.level().playLocalSound(rocket.getX(), rocket.getY(), rocket.getZ(),
				YearEchoSounds.burst(ShowItems.soundCue(stack)), SoundSource.AMBIENT, 1, 1, true);
		if (payload == null || payload.explosions().isEmpty()) return;
		var program = FireworkProgram.decode(ShowItems.data(stack));
		if (program != null && !program.shot(0).usesVanillaBloom()) {
			start(rocket, stack, program.shot(0));
			return;
		}
		var fireworks = ShowItems.inherited(stack);
		var movement = rocket.getDeltaMovement();
		var explosions = fireworks == null ? List.<FireworkExplosion>of() : fireworks.explosions();
		boolean compact = stack.is(YearEchoItems.SKY_MONKEY.get());
		stars((ClientLevel) rocket.level(), rocket.position(), movement, explosions, compact);
	}

	public static void start(Level level, Vec3 center, Shot shot) {
		if (ACTIVE.size() >= 32) {
			ACTIVE.removeFirst();
		}
		ACTIVE.addLast(new BloomEffects(level, center, shot));
	}

	public static void start(Entity rocket, ItemStack stack, Shot shot) {
		var inherited = ShowItems.inherited(stack);
		if (inherited != null && inherited.explosions().size() > 1) {
			var extra = inherited.explosions().subList(1, inherited.explosions().size());
			var movement = rocket.getDeltaMovement();
			stars((ClientLevel) rocket.level(), rocket.position(), movement, extra, stack.is(YearEchoItems.SKY_MONKEY.get()));
		}
		start(rocket.level(), rocket.position(), shot);
		ACTIVE.getLast().compact = stack.is(YearEchoItems.SKY_MONKEY.get());
	}

	@SubscribeEvent
	public static void tick(ClientTickEvent.Post event) {
		Minecraft client = Minecraft.getInstance();
		if (ACTIVE.isEmpty()) return;
		if (client.level == null) {
			ACTIVE.clear();
			return;
		}
		if (client.isPaused()) return;
		int budget = 960 / ACTIVE.size();
		ACTIVE.removeIf(bloom -> bloom.world != client.level || bloom.draw(budget));
	}

	private boolean draw(int budget) {
		double time = (double)++age / shot.duration();
		int samples = Math.max(shot.density(), shot.canvas().size());
		int stride = Math.max(1, (samples + budget - 1) / budget);
		for (int index = age % stride; index < samples; index += stride) {
			if (!BloomPattern.visible(shot, index, time)) continue;
			Vec3 point = BloomPattern.point(shot, index, time);
			if (compact) { point = point.scale(1.0 / 3); }
			Vec3 pos = center.add(right.scale(point.x)).add(up.scale(point.y)).add(forward.scale(point.z));
			int color = BloomPattern.color(shot, index, time);
			var spark = Minecraft.getInstance().particleEngine.createParticle(ParticleTypes.FIREWORK, pos.x, pos.y, pos.z, 0, 0, 0);
			if (compact && spark instanceof CompactSpark particle) { particle.yearEcho$compact(); }
			if (spark instanceof SimpleAnimatedParticle star) {
				star.setColor(color);
				star.setLifetime(shot.trail() ? 8 : 3);
			}
		}
		return age >= shot.duration();
	}

	public static void stars(ClientLevel level, Vec3 center, Vec3 motion, List<FireworkExplosion> stars) {
		stars(level, center, motion, stars, false);
	}

	private static void stars(ClientLevel level, Vec3 center, Vec3 motion, List<FireworkExplosion> stars, boolean compact) {
		if (stars.isEmpty()) {
			level.createFireworks(center.x, center.y, center.z, motion.x, motion.y, motion.z, stars);
			return;
		}

		Minecraft.getInstance().particleEngine.add(new VisualStarter(level, center, motion, stars, compact));
	}

	public interface CompactSpark {
		void yearEcho$compact();
	}

	public static class VisualStarter extends FireworkParticles.Starter {
		public final boolean compact;

		private VisualStarter(ClientLevel level, Vec3 center, Vec3 motion, List<FireworkExplosion> stars, boolean compact) {
			super(level, center.x, center.y, center.z,
					motion.x, motion.y, motion.z, Minecraft.getInstance().particleEngine, stars);
			this.compact = compact;
		}
	}
}
