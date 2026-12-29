package top.ctnstudio.yearecho.client.decoration;

import top.ctnstudio.yearecho.common.firework.CrackerProgram;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.joml.Vector3f;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.world.entity.firecracker.BigRedFirecracker;
import top.ctnstudio.yearecho.common.resource.ModGeoResources;

public class BigRedModel {
	private static BigRedModel model;
	private final FixtureMesh body = new FixtureMesh(ModGeoResources.texture("firecracker_normal"));
	private final FixtureMesh fuse = new FixtureMesh(body.texture);
	private final FixtureMesh cord = new FixtureMesh(body.texture);
	private final Vector3f center, root, tip;
	private final float angle;

	private final BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();

	BigRedModel(JsonObject geometry) {
		body.bake(geometry, "body", 0);
		fuse.bake(geometry, "fuse", 0);
		cord.bake(geometry, "cord", 0);
		center = FixtureMesh.pivot(geometry, "root");
		root = FixtureMesh.pivot(geometry, "fuse");
		tip = FixtureMesh.locator(geometry, "fuse", "spark");
		var base = geometry.getAsJsonArray("bones").asList().stream().map(entry -> entry.getAsJsonObject())
				.filter(bone -> bone.get("name").getAsString().equals("root")).findFirst().orElseThrow();
		angle = FixtureMesh.vector(base, "rotation").z;
	}

	static JsonObject section(ResourceManager resources) {
		var section = FixtureMesh.geometry(resources, YearEcho.id("geo/entity/firecracker/big_red_section.geo.json"));
		var cracker = FixtureMesh.geometry(resources, YearEcho.id("geckolib/models/entity/firecracker/normal.json"));
		return section(section, cracker);
	}

	// A pack may supply a complete section. Keep its pivot, cord and any overridden bones.
	static JsonObject section(JsonObject section, JsonObject cracker) {
		var result = section.deepCopy();
		var bones = result.getAsJsonArray("bones");
		for (var entry : cracker.getAsJsonArray("bones")) {
			String name = entry.getAsJsonObject().get("name").getAsString();
			if (bones.asList().stream().noneMatch(bone -> bone.getAsJsonObject().get("name").getAsString().equals(name))) {
				bones.add(entry.deepCopy());
			}
		}
		return result;
	}

	public static void reload(ResourceManager resources) {
		model = new BigRedModel(section(resources));
	}

	public static void extract(BigRedFirecracker red, float partial, State state) {
		state.paper = 0xff000000 | CrackerProgram.paper(red.appearance());
		state.count = red.size();
		state.origin = red.getPosition(partial);
		boolean burning = red.isBurning();
		var points = state.points;
		for (int i = 0; i < red.size(); i++) {
			if (points[i] == null) {
				points[i] = new Vector3d();
			}
			red.section(i).interpolate(points[i], partial);
		}
		long previous = 0;
		int light = 0;
		for (int i = 0; i < red.size(); i++) {
			var p = points[i];
			model.cell.set(p.x, p.y, p.z);
			long key = model.cell.asLong();
			if (i == 0 || key != previous) {
				light = LevelRenderer.getLightCoords(red.level(), model.cell);
				previous = key;
			}
			state.lights[i] = light;
			state.ratios[i] = red.section(i).fuseRatio(red.level().getGameTime(), partial);
			state.frames[i] = burning && red.section(i).burning() ? frame(red, i, partial) : PyroVisuals.OFF;
		}
	}

	public static void render(State state, PoseStack poses, SubmitNodeCollector buffers) {
		var origin = state.origin;
		var points = state.points;
		for (int i = 0; i < state.count; i++) {
			var p = points[i];
			int light = state.lights[i];
			if (i > 0) {
				var last = points[i - 1];
				poses.pushPose();
				poses.translate((p.x + last.x) * 0.5 - origin.x, (p.y + last.y) * 0.5 - origin.y,
						(p.z + last.z) * 0.5 - origin.z);
				align(poses, p.x - last.x, p.y - last.y, p.z - last.z);
				poses.scale(1, 1, (float) (p.distance(last) / BigRedFirecracker.SECTION_STEP));
				model.cord.draw(poses, buffers, light, -1);
				poses.popPose();
			}
			model.draw(state, i, poses, buffers, light, false);
			if (state.frames[i] != PyroVisuals.OFF) {
				model.draw(state, i, poses, buffers, LightCoordsUtil.FULL_BRIGHT, true);
			}
		}
	}

	private void draw(State state, int i, PoseStack poses, SubmitNodeCollector buffers,
					  int light, boolean glow) {
		poses.pushPose();
		var origin = state.origin;
		var points = state.points;
		var p = points[i];
		poses.translate(p.x - origin.x, p.y - origin.y, p.z - origin.z);
		var frame = state.frames[i];
		var a = points[Math.max(0, i - 1)];
		var b = points[Math.min(state.count - 1, i + 1)];
		orient(poses, b.x - a.x, b.y - a.y, b.z - a.z, frame);
		int color = glow ? frame.color() : -1;
		if (glow) {
			body.draw(poses, buffers, light, color);
		} else {
			body.drawPaper(poses, buffers, light, state.paper);
		}
		float ratio = state.ratios[i];
		if (ratio > 0) {
			shorten(poses, ratio);
			fuse.draw(poses, buffers, light, color);
		}
		poses.popPose();
	}

	private static PyroVisuals.Frame frame(BigRedFirecracker red, int i, float partial) {
		return PyroVisuals.evaluate("big_red_firecracker", red.section(i).remaining(red.level().getGameTime(), partial),
				red.tickCount + partial);
	}

	private static void align(PoseStack poses, double x, double y, double z) {
		poses.mulPose(Axis.YP.rotation((float) Math.atan2(x, z)));
		poses.mulPose(Axis.XP.rotation((float) -Math.atan2(y, Math.sqrt(x * x + z * z))));
	}

	void orient(PoseStack poses, double x, double y, double z, PyroVisuals.Frame frame) {
		align(poses, x, y, z);
		if (frame != PyroVisuals.OFF) {
			frame.apply(poses);
		}
		poses.mulPose(Axis.ZP.rotationDegrees(angle));
		poses.scale(0.8F, 0.8F, 0.8F);
		poses.translate(-center.x, -center.y, -center.z);
	}

	private void shorten(PoseStack poses, float ratio) {
		poses.translate(0, root.y, 0);
		poses.scale(1, ratio, 1);
		poses.translate(0, -root.y, 0);
	}

	public static Vec3 spark(BigRedFirecracker red, int index) {
		var poses = new PoseStack();
		Vec3 tangent = red.tangent(index, 0);
		model.orient(poses, tangent.x, tangent.y, tangent.z, frame(red, index, 0));
		model.shorten(poses, red.section(index).fuseRatio(red.level().getGameTime(), 0));
		var tip = poses.last().pose().transformPosition(new Vector3f(model.tip));
		return red.point(index, 0).add(tip.x, tip.y, tip.z);
	}

	public static class State extends EntityRenderState {
		private int count;
		private int paper;
		private Vec3 origin;
		private final int[] lights = new int[BigRedFirecracker.CAPACITY];
		private final float[] ratios = new float[BigRedFirecracker.CAPACITY];
		private final Vector3d[] points = new Vector3d[BigRedFirecracker.CAPACITY];
		private final PyroVisuals.Frame[] frames = new PyroVisuals.Frame[BigRedFirecracker.CAPACITY];
	}
}
