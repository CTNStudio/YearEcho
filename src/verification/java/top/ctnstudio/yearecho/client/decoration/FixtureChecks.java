package top.ctnstudio.yearecho.client.decoration;

import top.ctnstudio.yearecho.common.firework.CrackerProgram;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.CameraType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.client.effect.CrossfadeLoopSound;
import top.ctnstudio.yearecho.client.gui.hud.BasinOverlay;
import top.ctnstudio.yearecho.common.collision.OrientedBox;
import top.ctnstudio.yearecho.common.resource.FireworkLocators;
import top.ctnstudio.yearecho.common.resource.ModGeoResources;
import top.ctnstudio.yearecho.registry.YearEchoEntityTypes;
import top.ctnstudio.yearecho.world.entity.firework.ChainBodyPhysics;
import top.ctnstudio.yearecho.world.entity.firework.ChainSwing;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.imageio.ImageIO;

public final class FixtureChecks {
	private static final CrackerProgram PLAIN_CHAIN = new CrackerProgram(0, "00".repeat(24));

	private static final String ROOT = "/assets/" + YearEcho.MOD_ID + "/";

	private static void checkLocators() {
		if (FireworkLocators.BURSTS.size() != 24 || FireworkLocators.BURSTS.stream().distinct().count() != 24) {
			throw new AssertionError("Expected 24 distinct chain bursts");
		}
		for (String model : List.of("firecracker_normal", "firecracker_large", "firework_rocket",
				"firework_tube_normal", "firework_tube_large")) {
			var start = FireworkLocators.fuseTip(model, 1);
			var end = FireworkLocators.fuseTip(model, 0);
			if (start.distanceToSqr(end) < 1.0E-10 || start.distanceToSqr(FireworkLocators.spark(model)) > 1.0E-12
					|| !start.lerp(end, 0.5).closerThan(FireworkLocators.fuseTip(model, 0.5F), 1.0E-6)) {
				throw new AssertionError("Fuse must burn towards its model root: " + model);
			}
		}
		var id = new java.util.UUID(42, 121);
		for (String tube : List.of("normal", "large", "long")) {
			String model = "firework_tube_" + tube;
			int ports = switch (tube) {
				case "normal" -> 5;
				case "large" -> 9;
				default -> 6;
			};
			var used = new java.util.HashSet<net.minecraft.world.phys.Vec3>();
			for (int shot = 0; shot < ports; shot++) {
				var point = FireworkLocators.launch(model, id, shot);
				if (!used.add(point) || point.equals(FireworkLocators.spark(model))) {
					throw new AssertionError("Invalid launch point for " + model);
				}
			}
		}
	}

	public static void run() throws IOException {
		checkLocators();
		checkPyro();
		checkFirecrackers();
		checkHeldChain();
		checkCrossfade();
		checkHeadwear();
		checkSounds();
		checkSparkler();
		checkServingModels();
		checkRedSection();
		checkCameraModes();
		checkFixtureModels();
		checkBrush();
		checkFlatItems();
		checkItemDisplays();
	}

	private static void checkPyro() throws IOException {
		var data = read("pyro_visuals");
		PyroVisuals.load(data);
		var shot = PyroMotion.frame("firework_tube_normal", 0, 0, 0, PyroVisuals.recoil("firework_tube_normal", 0), false);
		var spent = PyroMotion.frame("firework_tube_normal", 6, 0, 0, PyroVisuals.recoil("firework_tube_normal", 6), false);
		if (shot.kick() != 1 || shot.glow() != PyroVisuals.OFF || spent.kick() != 0 || spent.scale() != 1) {
			throw new AssertionError("Incorrect tube recoil or stale burn frame");
		}

		var burn = PyroMotion.frame("firecracker_two_stage", 0, 3, 0.75F, 0, false);
		var hidden = PyroMotion.frame("firecracker_two_stage", 0, 3, 0.75F, 0, true);
		if (Math.abs(burn.x() - 0.0954F) > 1E-5 || Math.abs(burn.scale() - 1.05625F) > 1E-5
				|| burn.glow() == PyroVisuals.OFF || hidden.glow() != PyroVisuals.OFF) {
			throw new AssertionError("Incorrect two-stage fuse movement or glow");
		}
		for (String key : data.getAsJsonObject("overrides").keySet()) {
			float early = 0, peak = 0;
			for (int t = 0; t < 200; t++) {
				early = Math.max(early, PyroVisuals.evaluate(key, 20, t).intensity());
				peak = Math.max(peak, PyroVisuals.evaluate(key, 1, t).intensity());
			}
			if (PyroVisuals.evaluate(key, 0, 1).intensity() != 0 || early <= 0 || early >= peak || peak > 1) {
				throw new AssertionError("Invalid pyro brightness for " + key);
			}
		}
		String key = "firecracker_two_stage";
		if (PyroVisuals.urgency(key, 11) <= 0) throw new AssertionError("Missing override");

		data.getAsJsonObject("overrides").remove(key);
		PyroVisuals.load(data);
		if (PyroVisuals.urgency(key, 11) != 0) throw new AssertionError("Stale override");

		PyroVisuals.load(read("pyro_visuals"));
	}

	private static void checkFirecrackers() throws IOException {
		for (String name : List.of("firecracker_normal", "firecracker_large", "firework_rocket",
				"firework_tube_normal", "firework_tube_large")) {
			checkFuse(name);
		}
		var tube = read("geckolib/models/entity/firework/tube/long").getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
		var mouth = FixtureMesh.locator(tube, "launch_points", "launch_01");
		if (mouth.distance(FixtureMesh.locator(tube, "fuse", "spark")) > 1.0E-5F
				|| mouth.distance(FireworkLocators.spark("firework_tube_long").toVector3f()) > 1.0E-5F) {
			throw new AssertionError("Held long tube spark must share its launch point");
		}

		checkTubeAim(mouth);

		var large = read("models/item/firecracker_large");
		if (!large.get("parent").getAsString().equals("minecraft:item/generated")
				|| !large.getAsJsonObject("textures").get("layer0").getAsString().equals(YearEcho.MOD_ID + ":item/firecracker/large")) {
			throw new AssertionError("Large firecracker must use its flat item sprite");
		}

		var model = read("geckolib/models/entity/firecracker/normal").getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
		var description = model.getAsJsonObject("description");
		double width = YearEchoEntityTypes.FIRECRACKER_WIDTH;
		boolean foundBody = false;
		var body = model.getAsJsonArray("bones").asList().stream().map(bone -> bone.getAsJsonObject())
				.filter(bone -> bone.get("name").getAsString().equals("body")).findFirst().orElseThrow();
		for (var element : body.getAsJsonArray("cubes")) {
			var cube = element.getAsJsonObject();
			var origin = cube.getAsJsonArray("origin");
			var size = cube.getAsJsonArray("size");
			foundBody |= origin.get(0).getAsDouble() == -width / 2 && origin.get(1).getAsDouble() == 0
					&& origin.get(2).getAsDouble() == -width / 2 && size.get(0).getAsDouble() == width
					&& size.get(1).getAsDouble() == YearEchoEntityTypes.FIRECRACKER_HEIGHT && size.get(2).getAsDouble() == width;
		}
		if (!foundBody) {
			throw new AssertionError("Shared firecracker body does not match its collision bounds");
		}

		for (String name : List.of("firecracker/normal", "firecracker/match")) {
			try (var input = FixtureChecks.class.getResourceAsStream(ROOT + "textures/geo/entity/" + name + ".png")) {
				var image = input == null ? null : ImageIO.read(input);
				if (image == null || image.getWidth() != description.get("texture_width").getAsInt()
						|| image.getHeight() != description.get("texture_height").getAsInt()) {
					throw new AssertionError("Missing or incompatible firecracker texture: " + name);
				}
			}
		}
	}

	private static void checkTubeAim(Vector3f mouth) {
		for (int side : new int[]{-1, 1}) {
			for (float recoil : new float[]{0, 1}) {
				var poses = new PoseStack();
				SparklerHand.tubePose(poses, side, 0, recoil);
				poses.translate(0, -0.14, 0);
				poses.scale(0.66F, 0.92F, 0.66F);
				var matrix = poses.last().pose();
				var tip = matrix.transformPosition(new Vector3f(mouth));
				var body = matrix.transformPosition(new Vector3f(mouth).mul(0.75F));
				// 透视除法后，筒身与筒口应位于准星同侧且斜率相同。
				tip.div(-tip.z);
				body.div(-body.z);
				boolean upperSide = side * tip.x > 0 && tip.y > 0;
				boolean inward = side * body.x > side * tip.x && body.y > tip.y;
				if (!upperSide || !inward || Math.abs(body.y / body.x - tip.y / tip.x) > 0.005F) {
					throw new AssertionError("Long tube must point at crosshair from upper hand side");
				}
			}
		}
	}

	private static void checkFuse(String name) throws IOException {
		var geometry = read("geckolib/models/entity/" + ModGeoResources.path(name))
				.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
		var fuse = geometry.getAsJsonArray("bones").asList().stream().map(entry -> entry.getAsJsonObject())
				.filter(bone -> bone.get("name").getAsString().equals("fuse")).findFirst().orElseThrow();
		var root = FixtureMesh.pivot(geometry, "fuse");
		var tip = FixtureMesh.locator(geometry, "fuse", "spark");
		boolean vertical = name.startsWith("firecracker_");
		if (!fuse.get("parent").getAsString().equals("body") || fuse.getAsJsonArray("cubes").size() != (vertical ? 2 : 1)
				|| root.distance(FixtureMesh.locator(geometry, "fuse", "fuse_root")) > 1E-5F || root.distance(tip) < 1E-5F) {
			throw new AssertionError("Missing independent fuse or endpoints: " + name);
		}
		for (var element : fuse.getAsJsonArray("cubes")) {
			var cube = element.getAsJsonObject();
			var size = FixtureMesh.vector(cube, "size").div(16);
			var center = FixtureMesh.vector(cube, "origin").div(16).fma(0.5F, size);
			var half = vertical ? new Vector3f(0, size.y / 2, 0) : new Vector3f(-size.x / 2, 0, 0);
			if ((!vertical && cube.has("rotation")) || new Vector3f(center).sub(half).distance(root) > 1E-5F
					|| center.add(half).distance(tip) > 1E-5F) {
				throw new AssertionError("Fuse geometry does not follow its local axis: " + name);
			}
		}
		float angle = (float) Math.toRadians(FixtureMesh.vector(fuse, "rotation").z);
		for (float ratio : new float[]{0, 0.5F, 1}) {
			var point = new Vector3f(tip).sub(root).mul(ratio).rotateZ(-angle).add(root).mul(-1, 1, 1);
			if (point.distance(FireworkLocators.fuseTip(name, ratio).toVector3f()) > 1E-5F) {
				throw new AssertionError("Exported fuse tip mismatch: " + name);
			}
		}
	}

	private static void checkPlacedChain(HeldChainModel model, Quaternionf rotation) {
		Vec3 pivot = new Vec3(0, 0.5, 0);
		var body = new OrientedBox(pivot, new Vec3(0.25, 0.5, 0.25),
				new Vec3(rotation.transform(new Vector3f(1, 0, 0))),
				new Vec3(rotation.transform(new Vector3f(0, 1, 0))),
				new Vec3(rotation.transform(new Vector3f(0, 0, 1))));
		var poses = new PoseStack();
		var links = new ChainBodyPhysics();
		for (int i = 1; i <= 5; i++) {
			links.setMotion(i, rotation, new Quaternionf(rotation).rotateZ(0.34F * i), Vec3.ZERO, Vec3.ZERO);
		}
		var pose = links.pose(Vec3.ZERO, rotation, 1);
		for (int popped : new int[]{0, 5, 23}) {
			var placed = new ChainVertices();
			model.drawWorld(poses, placed, pose, popped, PyroVisuals.OFF, PLAIN_CHAIN);
			var parts = pose.sections(body, popped / 4).parts();
			if (popped == 0) {
				var tip = pose.locator(5, FireworkLocators.CHAIN_SPARK).toVector3f();
				if (!placed.hasFaceAt(tip)) throw new AssertionError("World spark missed its fuse");
			}
			for (int i = popped; i < FireworkLocators.BURSTS.size(); i++) {
				var local = FireworkLocators.BURSTS.get(i);
				var part = parts.get(i / 4);
				Vec3 expected = part.center().add(part.axisX().scale(local.x))
						.add(part.axisY().scale(local.y - (i / 4 + 0.5) / 6)).add(part.axisZ().scale(local.z));
				if (!placed.hasFaceAt(expected.toVector3f()) || pose.locator(5 - i / 4, local).distanceTo(expected) > 1E-5) {
					throw new AssertionError("World cap missed collision section: " + i + " at " + expected);
				}
			}
			if (!poses.isEmpty()) throw new AssertionError("World string leaked its transform");
		}
	}

	private static void checkHeldChain() throws IOException {
		var geometry = read("geckolib/models/entity/firecracker/chain").getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
		var model = new HeldChainModel(geometry);
		checkPlacedChain(model, new Quaternionf());
		checkPlacedChain(model, new Quaternionf().rotateZ((float) Math.PI / 2));
		checkPlacedChain(model, new Quaternionf().rotateXYZ(0.7F, -1.2F, 0.36F));
		var swing = new ChainSwing(6);
		swing.follow(Vec3.ZERO, 0);
		var poses = new PoseStack();
		var rest = new ChainVertices();
		var tip = model.drawHeld(poses, rest, swing, 0, PyroVisuals.OFF, PLAIN_CHAIN);
		if (!poses.isEmpty() || rest.centres.size() != (24 * 3 + 6) * 6
				|| tip.distance(FireworkLocators.CHAIN_SPARK.toVector3f().sub(0, 1, 0)) > 1.0E-5F) {
			throw new AssertionError("Incomplete held chain or misplaced fuse");
		}
		for (var burst : FireworkLocators.BURSTS) {
			if (!rest.hasFaceAt(burst.toVector3f().sub(0, 1, 0))) {
				throw new AssertionError("Missing rotated cracker cap at " + burst);
			}
		}
		var partial = new ChainVertices();
		var next = model.drawHeld(poses, partial, swing, 5, PyroVisuals.OFF, PLAIN_CHAIN);
		if (partial.centres.size() != (19 * 3 + 6) * 6 || !partial.hasFaceAt(next)) {
			throw new AssertionError("Spent crackers or incorrect moving fuse");
		}

		swing.follow(new Vec3(0.24, 0, 0), 1);
		var top = swing.link(0, new Vector3f());
		if (top.x >= 0 || top.distance(swing.link(5, new Vector3f())) < 0.01F) {
			throw new AssertionError("Chain did not flex behind the moving hand");
		}
		for (int i = 0; i < 6; i++) {
			if (Math.abs(swing.link(i, new Vector3f()).length() - 1.0F / 6) > 1.0E-5F) {
				throw new AssertionError("Held chain stretched at link " + i);
			}
		}
		poses.mulPose(new Quaternionf().rotationYXZ(1.7F, -0.8F, 0));
		poses.scale(0.4F, 0.4F, 0.4F);
		var moving = new ChainVertices();
		var movingTip = model.drawHeld(poses, moving, swing, 0, PyroVisuals.OFF, PLAIN_CHAIN);
		if (!moving.hasFaceAt(movingTip)) {
			throw new AssertionError("Held spark left the moving cracker cap");
		}

		swing.follow(new Vec3(100, 20, 0), 2);
		if (swing.link(0, top).distance(0, -1.0F / 6, 0) > 1.0E-5F) {
			throw new AssertionError("Held chain retained momentum across a teleport");
		}
	}

	private static void checkCrossfade() {
		for (var layer : CrossfadeLoopSound.Layer.values()) {
			for (float pitch : new float[]{0.74F, 0.97F, 1, 1.03F, 1.45F}) {
				checkOverlap(layer, pitch);
			}
		}
		if (CrossfadeLoopSound.outgoing(0) != 1 || CrossfadeLoopSound.incoming(0) != 0
				|| Math.abs(CrossfadeLoopSound.outgoing(1)) > 1E-6 || CrossfadeLoopSound.incoming(1) != 1) {
			throw new AssertionError("Wrong crossfade endpoints");
		}
		for (int tick = 0; tick <= 6; tick++) {
			if (Math.abs(CrossfadeLoopSound.release(tick) - Math.max(0, 5 - tick) / 5F) > 1E-6) {
				throw new AssertionError("Incorrect stop fade at tick " + tick);
			}
		}
	}

	private static void checkOverlap(CrossfadeLoopSound.Layer layer, float pitch) {
		float previous = 0;
		int overlap = 0;
		for (float elapsed = 0; elapsed < layer.durationTicks() + pitch; elapsed += pitch) {
			float progress = layer.progress(elapsed);
			float a = CrossfadeLoopSound.outgoing(progress);
			float b = CrossfadeLoopSound.incoming(progress);
			if (!(progress >= previous && progress <= 1 && Math.abs(a * a + b * b - 1) < 1E-6)) {
				throw new AssertionError("Invalid crossfade: " + layer + " at " + elapsed);
			}
			if (progress > 0 && progress < 1) { overlap++; }
			previous = progress;
		}
		if (overlap < 2 || previous != 1 || layer.progress(0) != 0) {
			throw new AssertionError("Missing overlap: " + layer + " at pitch " + pitch);
		}
	}

	private static void checkCameraModes() {
		for (var camera : CameraType.values()) {
			boolean first = camera == CameraType.FIRST_PERSON;
			if (!HeldEffects.matchesView(camera, true, first) || HeldEffects.matchesView(camera, true, !first)
					|| HeldEffects.matchesView(camera, false, true) || !HeldEffects.matchesView(camera, false, false)) {
				throw new AssertionError("Hand particle pass mismatch: " + camera);
			}
		}
	}

	private static void checkFixtureModels() throws IOException {
		for (String block : List.of("fu", "diamond_painting")) {
			var variants = read("blockstates/" + block).getAsJsonObject("variants");
			for (int turn = 0; turn < 4; turn++) {
				var up = variants.getAsJsonObject("special=false,facing=up,turn=" + turn);
				var down = variants.getAsJsonObject("special=false,facing=down,turn=" + turn);
				if (up.get("x").getAsInt() != 90 || down.get("x").getAsInt() != 270) {
					throw new AssertionError("Inverted horizontal face: " + block);
				}
			}
		}
		for (String name : List.of("red_lantern", "festival_lantern", "incense_burner")) {
			var geometry = read("fixtures/" + name + ".geo").getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
			for (var element : geometry.getAsJsonArray("bones")) {
				var bone = element.getAsJsonObject();
				if (!bone.has("cubes")) continue;
				String group = bone.get("name").getAsString();
				String texture = group.matches("xiang[012]?") ? "incense" : name.equals("red_lantern") ? "lantern_round" : name;
				if (FixtureChecks.class.getResource(ROOT + "textures/block/" + texture + ".png") == null) {
					throw new AssertionError("Missing fixture texture: " + texture);
				}
				new FixtureMesh(texture).bake(geometry, group, 0);
			}
		}
		if (read("geckolib/models/entity/firecracker/normal").getAsJsonArray("minecraft:geometry").isEmpty()) {
			throw new AssertionError("Empty match cracker preview model");
		}
	}

	private static void checkItemDisplays() throws IOException {
		for (var name : List.of("firecracker_large", "whole_fish")) {
			var model = read("models/item/" + name);
			if (!"minecraft:item/generated".equals(model.get("parent").getAsString())
					|| !model.getAsJsonObject("textures").has("layer0")) {
				throw new AssertionError("Expected flat item sprite: " + name);
			}
		}
		if (!"minecraft:builtin/entity".equals(read("models/item/firework/rocket_chair").get("parent").getAsString())) {
			throw new AssertionError("Expected the chair item renderer");
		}
		for (var name : List.of("oak_rocket_chair", "bamboo_rocket_chair")) {
			var special = read("items/" + name).getAsJsonObject("model");
			if (!"minecraft:special".equals(special.get("type").getAsString())
					|| !"geckolib:geckolib".equals(special.getAsJsonObject("model").get("type").getAsString())) {
				throw new AssertionError("Missing GeckoLib item model: " + name);
			}
		}
	}

	private static void checkFlatItems() throws IOException {
		var flat = read("models/festival/gui/flat");
		var planes = flat.getAsJsonArray("elements");
		if (!flat.get("gui_light").getAsString().equals("front") || planes.size() != 1) {
			throw new AssertionError("Expected one front-lit GUI plane");
		}
		var plane = planes.get(0).getAsJsonObject();
		if (!plane.getAsJsonArray("from").get(2).equals(plane.getAsJsonArray("to").get(2))
				|| !plane.getAsJsonObject("faces").getAsJsonObject("south").get("texture").getAsString().equals("#layer0")) {
			throw new AssertionError("GUI plane must use the item sprite");
		}
		for (String name : List.of("incense", "incense_lit", "firework_sparkler", "firework_sparkler_lit")) {
			String model = YearEcho.MOD_ID + ":festival/gui/" + ModGeoResources.path(name);
			String item = name.replaceFirst("_lit$", "");
			var selection = read("items/" + item).getAsJsonObject("model");
			if (item.equals("incense") || item.equals("firework_sparkler")) {
				selection = selection.getAsJsonObject(name.endsWith("_lit") ? "on_true" : "on_false");
			}
			var gui = selection.getAsJsonArray("cases").get(0).getAsJsonObject();
			if (!gui.get("when").getAsString().equals("gui") || !selection.has("fallback")
					|| !gui.getAsJsonObject("model").get("model").getAsString().equals(model)) {
				throw new AssertionError("Missing GUI transform: " + name);
			}
			var icon = read("models/festival/gui/" + ModGeoResources.path(name));
			if (!icon.get("parent").getAsString().equals(YearEcho.MOD_ID + ":festival/gui/flat")
					|| !icon.getAsJsonObject("textures").get("layer0").getAsString().equals(YearEcho.MOD_ID + ":item/" + ModGeoResources.path(name))) {
				throw new AssertionError("Expected an independent GUI sprite: " + name);
			}
			try (var input = FixtureChecks.class.getResourceAsStream(ROOT + "textures/item/" + ModGeoResources.path(name) + ".png")) {
				if (input == null) throw new AssertionError("Missing item texture: " + name);
				var image = ImageIO.read(input);
				if (image == null || image.getWidth() != 16 || image.getHeight() != 16 || !image.getColorModel().hasAlpha()) {
					throw new AssertionError("Expected 16x16 transparent icon: " + name);
				}
			}
		}
		if (FixtureChecks.class.getResource(ROOT + "blockstates/lighter.json") != null) {
			throw new AssertionError("Removed lighter block still present");
		}
	}

	private static void checkBrush() throws IOException {
		var item = read("models/item/writing_brush");
		var tool = read("models/festival/brush_handheld");
		var display = tool.getAsJsonObject("display");
		if (!item.get("parent").getAsString().equals(YearEcho.MOD_ID + ":festival/brush_handheld")
				|| !tool.get("parent").getAsString().equals("minecraft:item/handheld") || display.has("gui")) {
			throw new AssertionError("Brush must use tool transforms only in hand");
		}
		for (String hand : List.of("righthand", "lefthand")) {
			int sign = hand.equals("righthand") ? 1 : -1;
			if (display.getAsJsonObject("firstperson_" + hand).getAsJsonArray("rotation").get(2).getAsInt() != sign * -65
					|| display.getAsJsonObject("thirdperson_" + hand).getAsJsonArray("rotation").get(2).getAsInt() != sign * -35) {
				throw new AssertionError("Incorrect quarter turn for brush: " + hand);
			}
		}
	}

	private static JsonObject checkRedSection() throws IOException {
		var frame = read("geo/entity/firecracker/big_red_section.geo").getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
		var cracker = read("geckolib/models/entity/firecracker/normal").getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
		var red = BigRedModel.section(frame, cracker);
		if (red.getAsJsonArray("bones").size() != 4 || !red.equals(BigRedModel.section(red, cracker))
				|| !FixtureMesh.locator(red, "fuse", "spark").equals(FixtureMesh.locator(cracker, "fuse", "spark"))) {
			throw new AssertionError("Missing or repeated Big Red section bones");
		}
		return red;
	}

	private static void checkServingModels() throws IOException {
		if (FixtureElements.servingStage(true, 1) != 4) {
			throw new AssertionError("A freshly plated whole fish must show all four sections");
		}
		for (int servings = 1; servings <= 20; servings++) {
			if (FixtureElements.servingStage(false, servings) != servings
					|| (servings > 1 && servings <= 4 && FixtureElements.servingStage(true, servings) != servings)) {
				throw new AssertionError("Unexpected serving stage at " + servings);
			}
		}
		var full = read("models/block/festival/poon_choi_4");
		for (int count : new int[]{4, 1, 3, 2, 4}) {
			if (count < 4) {
				var route = read("models/block/festival/poon_choi_" + count);
				if (route.get("servings").getAsInt() != count
						|| !route.getAsJsonArray("parts").get(0).getAsString().equals("block/festival/poon_choi_4")) {
					throw new AssertionError("Incorrect basin model route: " + count);
				}
			}
			var parts = FixtureElements.servings(full, count);
			if (parts.size() != 11 + count * 8) throw new AssertionError("Missing basin parts: " + count);
			double level = 1.6 + count * 0.48;
			for (var entry : parts) {
				var part = entry.getAsJsonObject();
				if (!part.has("portion")) continue;
				boolean broth = part.get("portion").getAsInt() == 0;
				double y = part.getAsJsonArray(broth ? "to" : "from").get(1).getAsDouble();
				if (broth ? Math.abs(y - level) > 1E-5 : y < level - 1E-5) {
					throw new AssertionError("Incorrect basin level: " + count);
				}
			}
		}
	}

	private static void checkSparkler() throws IOException {
		var camera = new Quaternionf().rotationYXZ(1.7F, -0.8F, 0);
		var hand = new Vector3f(0.2F, -0.4F, -0.6F);
		var expected = camera.transform(new Vector3f(hand));
		var world = HeldEffects.toCameraOffset(hand, new Matrix4f(), camera);
		if (world.distance(expected) > 0.00001F) throw new AssertionError("Hand-local offset lost camera rotation");
		var view = new Matrix4f().rotation(camera.conjugate(new Quaternionf()));
		var rotated = HeldEffects.toCameraOffset(expected, view, camera);
		if (rotated.distance(expected) > 0.00001F) throw new AssertionError("First-person camera rotation applied twice");
		for (String name : List.of("incense", "firework/sparkler", "firework/sparkler_lit")) {
			boolean incense = name.equals("incense");
			var model = read("fixtures/held_" + (incense ? "incense" : "sparkler") + ".geo");
			var rod = new SparklerModel(model.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject(), name);
			var route = read("models/festival/" + name);
			if (!route.get("fixture").getAsString().equals(incense ? "held_incense" : "held_sparkler")) {
				throw new AssertionError("Unexpected rod source: " + name);
			}
			var parts = FixtureElements.fixture(route, model.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject());
			if (parts.size() != (incense ? 1 : name.endsWith("_lit") ? 3 : 2)) {
				throw new AssertionError("Unexpected held parts: " + name);
			}
			var part = parts.get(incense ? 0 : 1).getAsJsonObject();
			float base = (part.getAsJsonArray("from").get(1).getAsFloat() - 8) / 16;
			float top = (part.getAsJsonArray("to").get(1).getAsFloat() - 8) / 16;
			float radius = (part.getAsJsonArray("to").get(0).getAsFloat() - 8) / 16;
			for (int ticks = incense ? 300 : 1; ticks <= 300; ticks++) {
				var poses = new PoseStack();
				poses.mulPose(camera);
				if (!incense) { rod.shorten(poses, ticks); }
				var matrix = poses.last().pose();
				var joint = matrix.transformPosition(new Vector3f(radius, base, radius));
				var end = matrix.transformPosition(new Vector3f(radius, top, radius));
				var tip = rod.locate(poses);
				var expectedTip = camera.transform(new Vector3f(0, base + (top - base) * ticks / 300, 0));
				if (joint.distance(camera.transform(new Vector3f(radius, base, radius))) > 0.00001F
						|| tip.distance(expectedTip) > 0.00001F || Math.abs(end.distance(tip) - radius * Math.sqrt(2)) > 0.00001F) {
					throw new AssertionError("Held locator, joint or width mismatch at " + ticks);
				}
			}
		}
	}

	private static void checkHeadwear() throws IOException {
		if (BasinOverlay.solidHeight(BasinHeadwear.BASIN, 267) != 69 || BasinOverlay.solidHeight(BasinHeadwear.BASIN, 1080) != 281) {
			throw new AssertionError("Basin must obscure the top 26% of the screen");
		}
		if (BasinOverlay.solidHeight(BasinHeadwear.BUCKET, 267) != 107 || BasinOverlay.solidHeight(BasinHeadwear.BUCKET, 1080) != 432) {
			throw new AssertionError("Bucket must obscure the top 40% of the screen");
		}
		if (BasinOverlay.fadeHeight(267) != 53 || BasinOverlay.fadeHeight(1080) != 216) {
			throw new AssertionError("Both masks must fade over 20% of the screen");
		}
		for (var headwear : BasinHeadwear.values()) {
			boolean bucket = headwear == BasinHeadwear.BUCKET;
			String name = bucket ? "iron_bucket" : "iron_basin";
			var model = read("geckolib/models/entity/" + name).getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
			if (FixtureChecks.class.getResource(ROOT + "textures/geo/entity/" + name + ".png") == null) {
				throw new AssertionError("Missing headwear texture: " + name);
			}
			var poses = new PoseStack();
			headwear.alignRim(poses);
			float rim = 0;
			boolean handle = false;
			for (var element : model.getAsJsonArray("bones")) {
				var bone = element.getAsJsonObject();
				String group = bone.get("name").getAsString();
				new FixtureMesh(name).bake(model, group, 0);
				if (group.equals("handle")) { handle = !bone.getAsJsonArray("cubes").isEmpty(); }
				if (!group.equals("root")) continue;
				for (var cube : bone.getAsJsonArray("cubes")) {
					var part = cube.getAsJsonObject();
					rim = Math.max(rim, part.getAsJsonArray("origin").get(1).getAsFloat()
							+ part.getAsJsonArray("size").get(1).getAsFloat());
				}
			}
			var edge = poses.last().pose().transformPosition(new Vector3f(0, rim / 16, 0));
			if (Math.abs(edge.y + (bucket ? 3.0F : 5.0F) / 16) > 0.0001F || handle != bucket) {
				throw new AssertionError("Headwear does not fit the player head: " + name);
			}
			if (bucket) {
				BasinHeadwear.foldHandle(poses);
				var grip = poses.last().pose().transformPosition(new Vector3f(0, 4.5F / 16, 0));
				if (grip.z <= 4.5F / 16) throw new AssertionError("Bucket handle must clear the back of the head");
			}
		}
	}

	private static Set<String> soundEvents() {
		var expected = new HashSet<>(Set.of("chain_ignite", "chain_burn", "rocket_fuse",
				"ignite", "burn", "sparkler", "firecracker_pop", "firecracker_large_blast",
				"firecracker_snap", "firecracker_string_pop", "firework_launch", "firework_burst",
				"rocket_chair_ignition", "rocket_chair_thrust", "rocket_chair_boost", "rocket_chair_overheat"));
		Map.of("tube", 4, "large", 8, "long", 6).forEach((model, count) -> {
			expected.add(model + "_fuse");
			for (int i = 1; i <= count; i++) {
				expected.add(model + "_flight_0" + i);
				expected.add(model + "_burst_0" + i);
			}
		});
		return expected;
	}

	private static void checkSounds() throws IOException {
		var definitions = read("sounds");
		var expected = soundEvents();
		var scales = Map.of("guzheng", 2, "erhu_sus", 3, "erhu_stac", 3, "dizi", 4, "dizi_fast", 4, "suona", 4);
		scales.forEach((instrument, first) -> {
			for (int octave = first; octave < first + 3; octave++) {
				for (char note : "cdefgab".toCharArray()) {
					expected.add(instrument + "." + note + octave);
				}
			}
		});
		expected.addAll(Set.of("daluo.hit", "xiaoluo.low", "xiaoluo.high", "naobo.low", "naobo.high"));
		if (!expected.equals(definitions.keySet())) {
			throw new AssertionError("Unexpected sound events: " + definitions.keySet());
		}

		var sources = soundSources();
		var paths = new HashSet<String>();
		for (String name : expected) {
			var sounds = definitions.getAsJsonObject(name).getAsJsonArray("sounds");
			int variants = switch (name) {
				case "firecracker_string_pop" -> 111;
				case "firecracker_snap" -> 3;
				case "firecracker_pop", "rocket_chair_thrust", "daluo.hit" -> 2;
				default -> 1;
			};
			if (sounds.size() != variants) throw new AssertionError("Wrong variant count: " + name);

			for (var entry : sounds) {
				String sound = (entry.isJsonObject() ? entry.getAsJsonObject().get("name") : entry).getAsString();
				if (!sound.startsWith(YearEcho.MOD_ID + ":") || !paths.add(sound)) {
					throw new AssertionError("Foreign or duplicate sound: " + sound);
				}
				String path = sound.substring(sound.indexOf(':') + 1) + ".ogg";
				boolean instrument = name.contains(".");
				boolean chair = name.startsWith("rocket_chair_");
				String source = switch (name.split("[.]", 2)[0]) {
					case "dizi", "dizi_fast" -> "CC BY 4.0";
					case "daluo", "xiaoluo", "naobo" -> "CC BY 4.0 / CC BY 3.0";
					default -> instrument || chair ? "CC0 1.0" : "Project master";
				};
				if (!source.equals(sources.get(path))) throw new AssertionError("Missing sound source: " + path);

				checkSoundFile(path);
			}
		}
	}

	private static Map<String, String> soundSources() throws IOException {
		var sources = new HashMap<String, String>();
		try (var input = FixtureChecks.class.getResourceAsStream("/META-INF/sound-sources.md")) {
			if (input == null) throw new AssertionError("Missing sound credits");

			new String(input.readAllBytes(), StandardCharsets.UTF_8).lines().filter(line -> line.startsWith("| `")).forEach(line -> {
				String[] columns = line.split("[|]");
				sources.put(columns[1].replace("`", "").trim(), columns[columns.length - 1].trim());
			});
		}
		return sources;
	}

	private static void checkSoundFile(String path) throws IOException {
		try (var input = FixtureChecks.class.getResourceAsStream(ROOT + "sounds/" + path)) {
			if (input == null) throw new AssertionError("Missing sound: " + path);

			if (!new String(input.readNBytes(4), StandardCharsets.US_ASCII).equals("OggS")) {
				throw new AssertionError("Invalid Ogg: " + path);
			}
		}
	}

	private static JsonObject read(String path) throws IOException {
		try (var input = FixtureChecks.class.getResourceAsStream(ROOT + path + ".json")) {
			if (input == null) throw new AssertionError("Missing model: " + path);
			return JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
		}
	}

	private static class ChainVertices implements VertexConsumer, HeldChainModel.MeshDraw {
		private final List<Vector3f> centres = new ArrayList<>();
		private final Vector3f sum = new Vector3f();
		private int count;

		@Override
		public void draw(FixtureMesh mesh, PoseStack poses, PyroVisuals.Frame glow, int color) {
			mesh.draw(poses.last(), this, 0, -1);
		}

		boolean hasFaceAt(Vector3f point) {
			return centres.stream().anyMatch(centre -> centre.distance(point) < 1.0E-5F);
		}

		@Override
		public VertexConsumer addVertex(float x, float y, float z) {
			sum.add(x, y, z);
			if (++count % 4 == 0) {
				centres.add(new Vector3f(sum).mul(0.25F));
				sum.zero();
			}
			return this;
		}
		@Override public VertexConsumer setColor(int red, int green, int blue, int alpha) { return this; }
		@Override public VertexConsumer setColor(int color) { return this; }
		@Override public VertexConsumer setUv(float u, float v) { return this; }
		@Override public VertexConsumer setUv1(int u, int v) { return this; }
		@Override public VertexConsumer setUv2(int u, int v) { return this; }
		@Override public VertexConsumer setNormal(float x, float y, float z) { return this; }
		@Override public VertexConsumer setLineWidth(float width) { return this; }
	}
}
