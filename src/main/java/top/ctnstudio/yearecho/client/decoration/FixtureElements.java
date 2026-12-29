package top.ctnstudio.yearecho.client.decoration;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import net.minecraft.core.Direction;
import net.minecraft.server.packs.resources.ResourceManager;
import org.joml.Vector3f;
import top.ctnstudio.yearecho.YearEcho;

/** Resolves static display models from the active resource pack during model baking. */
public final class FixtureElements {
	private FixtureElements() {}

	// One serving is now a complete fish. Legacy counts 2–4 still name their original stages.
	public static int servingStage(boolean wholeFish, int servings) {
		return wholeFish && servings == 1 ? 4 : servings;
	}

	public static JsonObject resolve(JsonObject route, ResourceManager resources) {
		JsonObject model = route.deepCopy();
		model.remove("loader");
		JsonArray elements = new JsonArray();
		if (route.has("fixture")) {
			var geometry = FixtureMesh.geometry(resources, route.get("fixture").getAsString());
			elements = fixture(route, geometry);
		} else {
			for (var part : route.getAsJsonArray("parts")) {
				var file = YearEcho.id("models/" + part.getAsString() + ".json");
				var source = FixtureMesh.readModel(resources, file);
				if (route.has("servings")) {
					elements = servings(source, route.get("servings").getAsInt());
				} else {
					elements.addAll(source.getAsJsonArray("elements"));
				}
			}
		}
		model.add("elements", elements);
		return model;
	}

	static JsonArray servings(JsonObject source, int count) {
		JsonArray result = new JsonArray();
		var fill = source.getAsJsonObject("fill");
		// A resource pack may replace the full basin with an unmarked vanilla model.
		if (fill == null) return source.getAsJsonArray("elements").deepCopy();
		double drop = (fill.get("capacity").getAsInt() - count) * fill.get("step").getAsDouble();
		for (var entry : source.getAsJsonArray("elements")) {
			var part = entry.getAsJsonObject();
			if (part.has("portion")) {
				int portion = part.get("portion").getAsInt();
				if (portion > count) continue;
				part = part.deepCopy();
				// The broth stays on the bottom while the toppings follow its surface.
				if (portion > 0) {
					lower(part.getAsJsonArray("from"), drop);
				}
				lower(part.getAsJsonArray("to"), drop);
			}
			result.add(part);
		}
		return result;
	}

	private static void lower(JsonArray point, double drop) {
		point.set(1, new JsonPrimitive(point.get(1).getAsDouble() - drop));
	}

	static JsonArray fixture(JsonObject route, JsonObject geometry) {
		var result = new JsonArray();
		var description = geometry.getAsJsonObject("description");
		float u = 16F / description.get("texture_width").getAsFloat();
		float v = 16F / description.get("texture_height").getAsFloat();
		var offset = new Vector3f(8, route.get("offset_y").getAsFloat(), 8);
		var materials = route.getAsJsonObject("materials");
		boolean reverseCaps = route.has("reverse_caps") && route.get("reverse_caps").getAsBoolean();
		for (var entry : geometry.getAsJsonArray("bones")) {
			var bone = entry.getAsJsonObject();
			String name = bone.get("name").getAsString();
			if (!bone.has("cubes")) continue;
			String texture = materials.get(materials.has(name) ? name : "default").getAsString();
			if (texture.isEmpty()) continue;
			boolean unrotated = route.has("unrotated") && route.get("unrotated").getAsString().equals(name);
			for (var value : bone.getAsJsonArray("cubes")) {
				var cube = value.getAsJsonObject();
				var element = bounds(cube, offset, unrotated);
				var size = FixtureMesh.vector(cube, "size");
				var faces = new JsonObject();
				for (Direction direction : Direction.values()) {
					float[] uv = FixtureMesh.uv(cube.get("uv"), direction, size);
					if (uv == null || uv[2] == 0 || uv[3] == 0) continue;
					float x = uv[0] * u;
					float y = uv[1] * v;
					float endX = (uv[0] + uv[2]) * u;
					float endY = (uv[1] + uv[3]) * v;
					var face = new JsonObject();
					face.addProperty("texture", texture);
					face.add("uv", reverseCaps && direction.getAxis() == Direction.Axis.Y
							? numbers(endX, endY, x, y) : numbers(x, y, endX, endY));
					faces.add(direction.getSerializedName(), face);
				}
				element.add("faces", faces);
				result.add(element);
			}
		}
		return result;
	}

	private static JsonObject bounds(JsonObject cube, Vector3f offset, boolean unrotated) {
		var element = new JsonObject();
		var origin = FixtureMesh.vector(cube, "origin").add(offset);
		var end = new Vector3f(origin).add(FixtureMesh.vector(cube, "size"));
		float extra = cube.has("inflate") ? cube.get("inflate").getAsFloat() : 0;
		element.add("from", numbers(origin.x - extra, origin.y - extra, origin.z - extra));
		element.add("to", numbers(end.x + extra, end.y + extra, end.z + extra));
		if (!unrotated && cube.has("rotation")) {
			var pivot = FixtureMesh.vector(cube, "pivot").add(offset);
			var angles = FixtureMesh.vector(cube, "rotation");
			for (int axis = 0; axis < 3; axis++) {
				if (angles.get(axis) == 0) continue;
				var rotation = new JsonObject();
				rotation.add("origin", numbers(pivot.x, pivot.y, pivot.z));
				rotation.addProperty("axis", String.valueOf("xyz".charAt(axis)));
				rotation.addProperty("angle", angles.get(axis));
				element.add("rotation", rotation);
			}
		}
		return element;
	}

	private static JsonArray numbers(float... values) {
		var result = new JsonArray();
		for (float value : values) {
			result.add(value);
		}
		return result;
	}
}
