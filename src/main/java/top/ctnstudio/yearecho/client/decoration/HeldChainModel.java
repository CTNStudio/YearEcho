package top.ctnstudio.yearecho.client.decoration;

import top.ctnstudio.yearecho.common.firework.CrackerProgram;
import net.minecraft.client.Minecraft;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.world.item.firecracker.FirecrackerChainItem;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.common.resource.FireworkLocators;
import top.ctnstudio.yearecho.common.resource.ModGeoResources;
import top.ctnstudio.yearecho.world.entity.firework.ChainBodyPhysics;
import top.ctnstudio.yearecho.world.entity.firework.ChainSwing;
import top.ctnstudio.yearecho.world.entity.firework.FirecrackerChainEntity;

public class HeldChainModel {
	private static HeldChainModel model;
	private final Map<Player, ChainSwing[]> swings = new WeakHashMap<>();
	private final List<FixtureMesh> layers = new ArrayList<>();
	private final float length;
	private final FixtureMesh[] crackers = new FixtureMesh[FireworkLocators.BURSTS.size()];
	private final int perSection = crackers.length / FirecrackerChainEntity.SECTIONS;
	private Vector3f spark;

	HeldChainModel(JsonObject geometry) {
		// 层号从引线向握把递增，模型文件中的排列顺序不固定。
		var bones = new HashMap<String, JsonObject>();
		for (var entry : geometry.getAsJsonArray("bones")) {
			var bone = entry.getAsJsonObject();
			bones.put(bone.get("name").getAsString(), bone);
		}
		var root = bones.get("root");
		var base = bonePose(new Matrix4f().scaling(-1, 1, 1), root);
		for (int section = FirecrackerChainEntity.SECTIONS; section >= 1; section--) {
			var mesh = new FixtureMesh(ModGeoResources.texture("firecracker_chain"));
			bakeBranch(geometry, bones.get("layer_0" + section), base, mesh);
			layers.add(mesh);
		}
		if (spark == null) {
			throw new IllegalArgumentException("Missing chain spark");
		}
		length = 1.0F / layers.size();
		// 把根节点上一格长的绳子分段，让每段随所在层弯曲。
		for (int i = 0; i < layers.size(); i++) {
			var cord = new Matrix4f(base).translate(0, 1 - (i + 1) * length, 0).scale(1, length, 1);
			layers.get(i).bakeBone(geometry, root, cord);
		}
	}

	private static Matrix4f bonePose(Matrix4f parent, JsonObject bone) {
		var pivot = FixtureMesh.vector(bone, "pivot").div(16);
		var angles = FixtureMesh.vector(bone, "rotation").mul((float) Math.PI / 180);
		// 与 GeckoLib 的 X 轴镜像及烟花挂点的共用变换保持一致。
		return new Matrix4f(parent).translate(pivot).rotateZYX(-angles.z, angles.y, -angles.x)
				.translate(-pivot.x, -pivot.y, -pivot.z);
	}

	private void bakeBranch(JsonObject geometry, JsonObject bone, Matrix4f parent, FixtureMesh mesh) {
		var pose = bonePose(parent, bone);
		String name = bone.get("name").getAsString();
		if (name.startsWith("cracker_")) {
			mesh = new FixtureMesh(ModGeoResources.texture("firecracker_chain"));
			crackers[Integer.parseInt(name.substring(8)) - 1] = mesh;
		}
		if (bone.has("cubes")) {
			mesh.bakeBone(geometry, bone, pose);
		}
		var locators = bone.getAsJsonObject("locators");
		if (locators != null && locators.has("spark")) {
			spark = pose.transformPosition(FixtureMesh.vector(locators, "spark").div(16));
		}
		for (var entry : geometry.getAsJsonArray("bones")) {
			var child = entry.getAsJsonObject();
			if (bone.get("name").equals(child.get("parent"))) {
				bakeBranch(geometry, child, pose, mesh);
			}
		}
	}

	public static void reload(ResourceManager resources) {
		model = new HeldChainModel(FixtureMesh.geometry(resources, YearEcho.id("geckolib/models/entity/firecracker/chain.json")));
	}

	static Vector3f render(Player player, ItemStack stack, HumanoidArm arm, boolean firstPerson, PoseStack poses,
			SubmitNodeCollector buffers, int light, float partialTick) {
		var client = Minecraft.getInstance();
		var offset = poses.last().pose().getTranslation(new Vector3f());
		Vec3 grip = client.gameRenderer.getMainCamera().position().add(offset.x, offset.y, offset.z);
		ChainSwing swing = null;
		if (HeldEffects.matchesView(client, player, firstPerson) && player.distanceToSqr(grip) <= 16
				&& (firstPerson || player != client.player || client.screen == null)) {
			var hands = model.swings.computeIfAbsent(player, ignored -> new ChainSwing[4]);
			int slot = arm.ordinal() + (firstPerson ? 2 : 0);
			if (hands[slot] == null) {
				hands[slot] = new ChainSwing(model.layers.size());
			}
			swing = hands[slot];
			swing.follow(grip, player.tickCount + (double) partialTick);
		}
		// During equip changes the rendered stack can differ from the current hand.
		int popped = FirecrackerChainItem.popped(stack);
		if (popped >= model.crackers.length) {
			return new Vector3f();
		}
		var fuse = stack.get(YearEchoDataComponents.FUSE.get());
		float remaining = fuse == null ? 0 : fuse.deadline() - player.level().getGameTime() - partialTick;
		if (FirecrackerChainEntity.isPopping(stack)) {
			remaining -= (model.crackers.length - popped - 1) * FirecrackerChainEntity.STRING_POP_INTERVAL_TICKS;
		}
		var frame = PyroVisuals.evaluate("firecracker_chain", remaining, player.tickCount + partialTick);
		return model.drawHeld(poses, output(buffers, light), swing, popped, frame, CrackerProgram.original(stack));
	}

	Vector3f drawHeld(PoseStack poses, MeshDraw output, ChainSwing swing, int popped, PyroVisuals.Frame frame, CrackerProgram program) {
		var orientation = poses.last().pose().getUnnormalizedRotation(new Quaternionf());
		var link = new Vector3f(0, -length, 0);
		var rotation = new Quaternionf();
		var tip = popped == 0 ? new Vector3f(spark) : FireworkLocators.BURSTS.get(popped).toVector3f();
		poses.pushPose();
		for (int i = 0; i < layers.size(); i++) {
			if (swing != null) {
				orientation.transformInverse(swing.link(i, link));
			}
			poses.pushPose();
			poses.mulPose(rotation.rotationTo(0, -1, 0, link.x, link.y, link.z));
			poses.translate(0, i * length - 1, 0);
			drawSection(poses, output, i, popped, frame, program);
			if (i == layers.size() - 1 - popped / perSection) {
				poses.last().pose().transformPosition(tip);
			}
			poses.popPose();
			poses.translate(link.x, link.y, link.z);
		}
		poses.popPose();
		return tip;
	}

	public static void extract(FirecrackerChainEntity entity, float partial, State state) {
		state.pose = entity.links().pose(Vec3.ZERO, entity.getPhysicsRotation(partial), partial);
		state.popped = entity.getPoppedCount();
		state.program = CrackerProgram.original(entity.recoveryStack());
		state.frame = entity.isBurning() ? PyroVisuals.evaluate("firecracker_chain",
				entity.remainingPopTicks(partial), entity.tickCount + partial) : PyroVisuals.OFF;
	}

	public static void drawWorld(PoseStack poses, SubmitNodeCollector buffers, int light, State state) {
		model.drawWorld(poses, output(buffers, light), state.pose, state.popped, state.frame, state.program);
	}

	void drawWorld(PoseStack poses, MeshDraw output, ChainBodyPhysics.Pose pose, int popped, PyroVisuals.Frame frame, CrackerProgram program) {
		for (int i = 0; i < layers.size(); i++) {
			poses.pushPose();
			Vec3 start = pose.end(i);
			poses.translate(start.x, start.y, start.z);
			poses.mulPose(pose.angle(i));
			poses.translate(0, i * length - 1, 0);
			drawSection(poses, output, i, popped, frame, program);
			poses.popPose();
		}
	}

	private static MeshDraw output(SubmitNodeCollector buffers, int light) {
		return (mesh, poses, glow, color) -> {
			mesh.drawPaper(poses, buffers, light, color);
			if (glow != PyroVisuals.OFF) {
				mesh.glow(poses, buffers, glow);
			}
		};
	}

	private void drawSection(PoseStack poses, MeshDraw output, int section, int popped, PyroVisuals.Frame frame, CrackerProgram program) {
		output.draw(layers.get(section), poses, PyroVisuals.OFF, -1);
		int first = (layers.size() - 1 - section) * perSection;
		for (int index = Math.max(first, popped + 1); index < first + perSection; index++) {
			output.draw(crackers[index], poses, PyroVisuals.OFF, program.tint(index));
		}
		if (popped < first || popped >= first + perSection) return;

		if (frame != PyroVisuals.OFF) {
			var cap = FireworkLocators.BURSTS.get(popped);
			poses.translate(cap.x, cap.y, cap.z);
			frame.apply(poses);
			poses.translate(-cap.x, -cap.y, -cap.z);
		}
		output.draw(crackers[popped], poses, frame, program.tint(popped));
	}

	@FunctionalInterface
	interface MeshDraw {
		void draw(FixtureMesh mesh, PoseStack poses, PyroVisuals.Frame glow, int color);
	}

	public static class State extends EntityRenderState {
		private ChainBodyPhysics.Pose pose;
		private int popped;
		private CrackerProgram program;
		private PyroVisuals.Frame frame;
	}
}
