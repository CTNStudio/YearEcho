package top.ctnstudio.yearecho.client.decoration;

import com.mojang.blaze3d.systems.RenderSystem;
import org.joml.Matrix4fc;
import top.ctnstudio.yearecho.client.decoration.FirstPersonParticleEmitter.Effect;
import com.mojang.math.Axis;
import top.ctnstudio.yearecho.world.item.firework.LongFireworkTubeItem;
import org.joml.Quaternionf;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.CameraType;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import top.ctnstudio.yearecho.client.effect.firecracker.FirecrackerEffects;
import top.ctnstudio.yearecho.network.clientbound.FirecrackerBurstPayload.Style;
import top.ctnstudio.yearecho.network.clientbound.HeldTubeLaunchPayload;
import top.ctnstudio.yearecho.client.effect.IgnitionSparks;
import top.ctnstudio.yearecho.client.effect.SparklerSparks;
import top.ctnstudio.yearecho.world.item.decoration.IncenseItem;
import top.ctnstudio.yearecho.world.item.firecracker.FirecrackerItem;
import top.ctnstudio.yearecho.world.item.firecracker.SparklerItem;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.registry.YearEchoItems;

import java.util.Map;
import java.util.WeakHashMap;

public final class HeldEffects {
	private static final Map<Player, long[]> LAST_RECOIL = new WeakHashMap<>();
	private static final Map<Player, TubeMouth[]> TUBE_MOUTHS = new WeakHashMap<>();

	private static final Map<Player, long[]> LAST_EMISSION = new WeakHashMap<>();

	public static void pose(ModelPart arm, ItemStack stack, boolean left, float time, float pitch) {
		if (stack.is(YearEchoItems.FIRECRACKER_CHAIN.get())) {
			arm.xRot = (float) Math.toRadians(-90.0F + pitch * 0.25F);
			arm.yRot = 0;
			arm.zRot = 0;
			return;
		}
		if (stack.getItem() instanceof LongFireworkTubeItem) {
			arm.xRot = (float) Math.toRadians(pitch - 90.0F);
			arm.yRot = left ? -0.06F : 0.06F;
			arm.zRot = 0;
			return;
		}
		if (!(stack.getItem() instanceof SparklerItem) && !(stack.getItem() instanceof IncenseItem)) {
			return;
		}
		float wave = SparklerItem.isLit(stack) ? (float) Math.sin(time * 0.15F) : 0;
		arm.xRot = -1.25F + wave * 0.11F;
		arm.yRot = (left ? -1 : 1) * (0.12F + wave * 0.23F);
	}

	static boolean matchesView(CameraType camera, boolean localCamera, boolean firstPersonPass) {
		return firstPersonPass == (localCamera && camera.isFirstPerson());
	}

	static boolean matchesView(Minecraft minecraft, Player player, boolean firstPersonPass) {
		boolean localCamera = player == minecraft.player && minecraft.getCameraEntity() == player;
		return matchesView(minecraft.options.getCameraType(), localCamera, firstPersonPass);
	}

	public static boolean thirdPerson(Player player, ItemStack stack, HumanoidArm arm, PoseStack poses,
	                                  SubmitNodeCollector buffers, int light) {
		if (stack.is(YearEchoItems.FIRECRACKER_CHAIN.get())) {
			poses.translate(0.0, -0.1875, 0.09375);
			var tip = HeldChainModel.render(player, stack, arm, false, poses, buffers, light, Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true));
			emit(player, arm, stack, tip);
			return true;
		}
		if (stack.getItem() instanceof LongFireworkTubeItem) {
			int side = arm == HumanoidArm.LEFT ? -1 : 1;
			poses.translate(-side / 16.0, -2.0 / 16, 10.0 / 16);
			poses.mulPose(Axis.YP.rotationDegrees(-180));
			poses.mulPose(Axis.XP.rotationDegrees(90));
			shoulderTube(poses, side);
			SparklerModel.drawTube(stack, player.level().getGameTime(), Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true), poses, buffers, light);
			emit(player, arm, stack, SparklerModel.tubeMouth(poses));
			return true;
		}
		if (stack.getItem() instanceof SparklerItem || stack.getItem() instanceof IncenseItem) {
			poses.translate(0, 5.0F / 16, 1.0F / 16);
			poses.scale(0.85F, 0.85F, 0.85F);
			var tip = SparklerModel.render(stack, player.level().getGameTime(), poses, buffers, light);
			emit(player, arm, stack, tip);
			return true;
		}
		if (!(stack.getItem() instanceof FirecrackerItem || stack.is(YearEchoItems.FIRECRACKER_LARGE.get()))
				|| !stack.has(YearEchoDataComponents.FUSE.get())) return false;
		var tip = stack.is(YearEchoItems.FIRECRACKER_LARGE.get()) ? new Vector3f(0, 0.25F + 0.375F * 7 / 16, 0)
				: new Vector3f(0.55F * 4.5F / 16, (3 + 0.55F * 6.5F) / 16, 1.0F / 16);
		poses.last().pose().transformPosition(tip);
		emit(player, arm, stack, tip);
		return false;
	}

	public static void launchTube(HeldTubeLaunchPayload payload) {
		Minecraft client = Minecraft.getInstance();
		if (client.level == null || !(client.level.getEntity(payload.playerId()) instanceof Player player)) {
			return;
		}
		TubeMouth[] mouths = TUBE_MOUTHS.get(player);
		if (mouths == null) {
			return;
		}
		HumanoidArm arm = payload.offhand() ? player.getMainArm().getOpposite() : player.getMainArm();
		TubeMouth mouth = mouths[arm.ordinal()];
		if (mouth == null || client.level.getGameTime() - mouth.tick() > 2
				|| !matchesView(client, player, mouth.firstPerson())) {
			return;
		}
		if (mouth.firstPerson()) {
			LAST_RECOIL.computeIfAbsent(player, ignored -> new long[]{-10, -10})[arm.ordinal()] = player.tickCount;
			FirstPersonParticleManager.launch(arm, mouth.position());
			return;
		}
		FirecrackerEffects.burst(client.level, mouth.position(), Style.TUBE_LAUNCH);
	}

	static float recoil(Player player, HumanoidArm arm, float partialTick) {
		long[] last = LAST_RECOIL.get(player);
		if (last == null) {
			return 0;
		}
		float t = player.tickCount - last[arm.ordinal()] + partialTick;
		return PyroVisuals.handRecoil(t);
	}

	static void clearHands() {
		LAST_RECOIL.clear();
		TUBE_MOUTHS.clear();
		LAST_EMISSION.clear();
	}

	private static void shoulderTube(PoseStack poses, int side) {
		poses.translate(-side * 0.025, -0.34, -0.215);
		poses.scale(1.0F, 1.18F, 1.0F);
	}

	static Vec3 worldPoint(Vector3f tip) {
		var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
		Vector3f offset = toCameraOffset(tip, RenderSystem.getModelViewMatrix(), camera.rotation());
		return camera.position().add(offset.x, offset.y, offset.z);
	}

	static Vector3f toCameraOffset(Vector3f tip, Matrix4fc modelView, Quaternionf rotation) {
		return rotation.transform(modelView.transformPosition(new Vector3f(tip)));
	}

	static void tubeMouth(Player player, HumanoidArm arm, ItemStack stack, Vector3f tip) {
		var position = worldPoint(tip);
		var mouths = TUBE_MOUTHS.computeIfAbsent(player, ignored -> new TubeMouth[2]);
		mouths[arm.ordinal()] = new TubeMouth(position, player.level().getGameTime(), true);
		if (stack.has(YearEchoDataComponents.FUSE.get())) {
			FirstPersonParticleManager.sync(arm, Effect.LAUNCH, position);
		} else {
			FirstPersonParticleManager.stop(arm);
		}
	}

	private static void emit(Player player, HumanoidArm arm, ItemStack stack, Vector3f tip) {
		boolean tube = stack.getItem() instanceof LongFireworkTubeItem;
		boolean incense = stack.getItem() instanceof IncenseItem;
		boolean lit = incense ? IncenseItem.isLit(stack) : stack.has(YearEchoDataComponents.FUSE.get());
		if (!tube && !lit) return;
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.isPaused() || minecraft.level != player.level() || !matchesView(minecraft, player, false)) return;
		if (player == minecraft.player && minecraft.screen != null) return;
		var camera = minecraft.gameRenderer.getMainCamera();
		Vec3 position = camera.position().add(tip.x, tip.y, tip.z);
		if (player.distanceToSqr(position) > 16) return;
		long now = player.level().getGameTime();
		// The final launch packet can arrive after the stack has lost its fuse.
		if (tube) {
			TubeMouth[] mouths = TUBE_MOUTHS.computeIfAbsent(player, ignored -> new TubeMouth[2]);
			mouths[arm.ordinal()] = new TubeMouth(position, now, false);
			return;
		}
		long[] last = LAST_EMISSION.computeIfAbsent(player, ignored -> new long[]{-1, -1});
		if (last[arm.ordinal()] == now) return;
		last[arm.ordinal()] = now;
		if (incense) {
			emitIncense(minecraft, position, now);
			return;
		}
		if (stack.getItem() instanceof SparklerItem) {
			SparklerSparks.follow(player, arm, position);
			return;
		}
		if (now % 2 == 0) {
			IgnitionSparks.emit(player.level(), position, stack.is(YearEchoItems.FIRECRACKER_CHAIN.get()));
		}
	}

	private static void emitIncense(Minecraft minecraft, Vec3 position, long now) {
		var flame = minecraft.particleEngine.createParticle(ParticleTypes.FLAME, position.x, position.y, position.z, 0, 0, 0);
		if (flame != null) {
			flame.scale(0.75F);
		}
		if (now % 4 == 0) {
			var smoke = minecraft.particleEngine.createParticle(ParticleTypes.SMOKE, position.x, position.y, position.z, 0, 0.01, 0);
			if (smoke != null) {
				smoke.scale(0.5F);
			}
		}
	}

	private record TubeMouth(Vec3 position, long tick, boolean firstPerson) {}
}
