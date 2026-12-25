package top.ctnstudio.yearecho.client.decoration;

import org.joml.Matrix4f;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import top.ctnstudio.yearecho.common.resource.FireworkLocators;
import top.ctnstudio.yearecho.common.resource.ModGeoResources;
import org.joml.Quaternionf;
import javax.imageio.ImageIO;
import net.minecraft.client.CameraType;
import top.ctnstudio.yearecho.client.gui.hud.BasinOverlay;
import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Vector3f;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import top.ctnstudio.yearecho.YearEcho;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

public final class FixtureChecks {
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
		checkHeadwear();
		checkSounds();
		checkSparkler();
		checkCameraModes();
		checkFixtureModels();
		checkBrush();
		checkFlatItems();
		checkItemDisplays();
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
			var parts = read("models/festival/" + name).getAsJsonArray("elements");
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
				case "firecracker_pop", "rocket_chair_thrust" -> 2;
				default -> 1;
			};
			if (sounds.size() != variants) throw new AssertionError("Wrong variant count: " + name);

			for (var entry : sounds) {
				String sound = (entry.isJsonObject() ? entry.getAsJsonObject().get("name") : entry).getAsString();
				if (!sound.startsWith(YearEcho.MOD_ID + ":") || !paths.add(sound)) {
					throw new AssertionError("Foreign or duplicate sound: " + sound);
				}
				String path = sound.substring(sound.indexOf(':') + 1) + ".ogg";
				boolean chair = name.startsWith("rocket_chair_");
				String source = chair ? "CC0 1.0" : "Project master";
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
}
