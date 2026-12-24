package top.ctnstudio.yearecho.client.decoration;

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
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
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
		model = new HeldChainModel(FixtureMesh.geometry(resources, YearEcho.identifier("geckolib/models/entity/firecracker/chain.json")));
	}

	static Vector3f render(Player player, HumanoidArm arm, PoseStack poses, SubmitNodeCollector buffers,
			int light, int popped, float partialTick) {
		var hands = model.swings.computeIfAbsent(player, ignored -> new ChainSwing[2]);
		int slot = arm.ordinal();
		if (hands[slot] == null) {
			hands[slot] = new ChainSwing(model.layers.size());
		}
		var swing = hands[slot];
		var offset = poses.last().pose().getTranslation(new Vector3f());
		swing.follow(player.getEyePosition(partialTick).add(offset.x, offset.y, offset.z), player.tickCount + (double) partialTick);
		return model.drawHeld(poses, buffers, light, swing, popped);
	}

	private Vector3f drawHeld(PoseStack poses, SubmitNodeCollector buffers, int light, ChainSwing swing, int popped) {
		var orientation = poses.last().pose().getUnnormalizedRotation(new Quaternionf());
		var link = new Vector3f(0, -length, 0);
		var rotation = new Quaternionf();
		var tip = popped == 0 ? new Vector3f(spark) : FireworkLocators.BURSTS.get(popped).toVector3f();
		poses.pushPose();
		for (int i = 0; i < layers.size(); i++) {
			orientation.transformInverse(swing.link(i, link));
			poses.pushPose();
			poses.mulPose(rotation.rotationTo(0, -1, 0, link.x, link.y, link.z));
			drawSection(poses, buffers, light, i, popped, PyroVisuals.OFF);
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
		var body = entity.chainBody();
		var origin = entity.getPosition(partial);
		state.popped = entity.getPoppedCount();
		state.frame = entity.isBurning() ? PyroVisuals.evaluate("firecracker_chain",
				FirecrackerChainEntity.STRING_POP_INTERVAL_TICKS - partial, entity.tickCount + partial) : PyroVisuals.OFF;
		for (int i = 0; i < state.offset.length; i++) {
			state.offset[i] = body.node(i, partial).subtract(origin);
			Vec3 link = body.link(i, partial);
			state.angles[i] = body.rotation(link);
			state.stretch[i] = (float) (link.length() / ChainBodyPhysics.LINK_LENGTH);
		}
	}

	public static void drawWorld(PoseStack poses, SubmitNodeCollector buffers, int light, State state) {
		for (int i = 0; i < state.offset.length; i++) {
			var offset = state.offset[i];
			poses.pushPose();
			poses.translate(offset.x, offset.y, offset.z);
			poses.mulPose(state.angles[i]);
			poses.scale(1, state.stretch[i], 1);
			model.drawSection(poses, buffers, light, i, state.popped, state.frame);
			poses.popPose();
		}
	}

	private void drawSection(PoseStack poses, SubmitNodeCollector buffers, int light, int section, int popped, PyroVisuals.Frame frame) {
		poses.translate(0, section * length - 1, 0);
		layers.get(section).draw(poses, buffers, light);
		int first = (layers.size() - 1 - section) * perSection;
		for (int index = Math.max(first, popped + 1); index < first + perSection; index++) {
			crackers[index].draw(poses, buffers, light);
		}
		if (popped < first || popped >= first + perSection) return;

		if (frame != PyroVisuals.OFF) {
			var cap = FireworkLocators.BURSTS.get(popped);
			poses.translate(cap.x, cap.y, cap.z);
			frame.apply(poses);
			poses.translate(-cap.x, -cap.y, -cap.z);
			crackers[popped].draw(poses, buffers, 0xf000f0, frame.color());
		}
		crackers[popped].draw(poses, buffers, light);
	}

	public static class State extends EntityRenderState {
		private final Vec3[] offset = new Vec3[FirecrackerChainEntity.SECTIONS];
		private final Quaternionf[] angles = new Quaternionf[offset.length];
		private final float[] stretch = new float[offset.length];
		private int popped;
		private PyroVisuals.Frame frame;
	}
}
