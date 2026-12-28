package top.ctnstudio.yearecho.client.decoration;

import java.awt.image.BufferedImage;
import org.joml.Matrix4f;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import top.ctnstudio.yearecho.YearEcho;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;

final class FixtureMesh {
	private static final int[] CORNER_U = {0, 0, 1, 1};
	private static final int[] CORNER_V = {0, 1, 1, 0};
	final Identifier texture;
	private final List<Vertex> vertices = new ArrayList<>();



	FixtureMesh(String name) {
		this(YearEcho.id("textures/block/" + name + ".png"));
	}

	FixtureMesh(Identifier texture) {
		this.texture = texture;
	}

	static JsonObject geometry(ResourceManager resources, String name) {
		return geometry(resources, YearEcho.id("fixtures/" + name + ".geo.json"));
	}

	static JsonObject geometry(ResourceManager resources, Identifier location) {
		return readModel(resources, location).getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
	}

	static JsonObject readModel(ResourceManager resources, Identifier location) {
		try (Reader input = resources.openAsReader(location)) {
			return JsonParser.parseReader(input).getAsJsonObject();
		} catch (IOException failure) {
			throw new IllegalStateException("Missing model: " + location, failure);
		}
	}

	static Vector3f locator(JsonObject geometry, String group, String name) {
		for (var entry : geometry.getAsJsonArray("bones")) {
			var bone = entry.getAsJsonObject();
			if (!group.equals(bone.get("name").getAsString())) continue;
			var locators = bone.getAsJsonObject("locators");
			if (locators != null && locators.has(name)) return vector(locators, name).div(16);
		}
		throw new IllegalArgumentException("Missing locator " + group + "/" + name);
	}

	static Vector3f pivot(JsonObject geometry, String group) {
		for (var entry : geometry.getAsJsonArray("bones")) {
			var bone = entry.getAsJsonObject();
			if (group.equals(bone.get("name").getAsString())) return vector(bone, "pivot").div(16);
		}
		throw new IllegalArgumentException("Missing bone " + group);
	}

	void bake(JsonObject geometry, String group, float offsetY) {
		for (JsonElement entry : geometry.getAsJsonArray("bones")) {
			JsonObject bone = entry.getAsJsonObject();
			if (!bone.has("cubes") || !group.equals(bone.get("name").getAsString())) continue;
			bakeBone(geometry, bone, new Matrix4f().translation(0, offsetY / 16, 0));
		}
	}

	static Vector3f vector(JsonObject cube, String key) {
		if (!cube.has(key)) return new Vector3f();
		JsonArray values = cube.getAsJsonArray(key);
		return new Vector3f(values.get(0).getAsFloat(), values.get(1).getAsFloat(), values.get(2).getAsFloat());
	}

	void bakeBone(JsonObject geometry, JsonObject bone, Matrix4f transform) {
		var description = geometry.getAsJsonObject("description");
		float width = description.get("texture_width").getAsFloat();
		float height = description.get("texture_height").getAsFloat();
		String group = bone.get("name").getAsString();
		boolean sideStick = group.equals("xiang1") || group.equals("xiang2");
		for (JsonElement cube : bone.getAsJsonArray("cubes")) {
			bakeCube(cube.getAsJsonObject(), width, height, transform, sideStick);
		}
	}

	private void bakeCube(JsonObject cube, float width, float height, Matrix4f transform, boolean sideStick) {
		Vector3f size = vector(cube, "size");
		Vector3f center = vector(cube, "origin").fma(0.5F, size);
		Vector3f pivot = vector(cube, "pivot");
		Vector3f angles = vector(cube, "rotation").mul((float) Math.PI / 180);
		Quaternionf rotation = new Quaternionf().rotationZYX(sideStick ? -angles.z : angles.z, angles.y, angles.x);
		float inflate = cube.has("inflate") ? cube.get("inflate").getAsFloat() : 0;
		bakeBox(cube.get("uv"), size, center, pivot, rotation, width, height, transform, inflate);
	}

	private void bakeBox(JsonElement mapping, Vector3f size, Vector3f center, Vector3f pivot, Quaternionf rotation,
	                     float width, float height, Matrix4f transform, float inflate) {
		Vector3f half = new Vector3f(size).mul(0.5F).add(inflate, inflate, inflate);
		for (Direction face : Direction.values()) {
			float[] uv = uv(mapping, face, size);
			if (uv == null || uv[2] == 0 || uv[3] == 0) continue;
			Vector3f normal = new Vector3f(face.getStepX(), face.getStepY(), face.getStepZ());
			Vector3f up = face.getAxis().isVertical() ? new Vector3f(0, 0, -face.getStepY()) : new Vector3f(0, 1, 0);
			Vector3f right = new Vector3f(up).cross(normal);
			Vector3f transformed = rotation.transform(new Vector3f(normal));
			transform.transformDirection(transformed).normalize();
			for (int corner = 0; corner < 4; corner++) {
				int column = CORNER_U[corner];
				int row = CORNER_V[corner];
				Vector3f point = new Vector3f(normal).fma(column * 2 - 1, right).fma(1 - row * 2, up)
						.mul(half).add(center).sub(pivot).rotate(rotation).add(pivot).div(16);
				transform.transformPosition(point);
				vertices.add(new Vertex(point, transformed, (uv[0] + column * uv[2]) / width, (uv[1] + row * uv[3]) / height));
			}
		}
	}

	private static float[] uv(JsonElement mapping, Direction direction, Vector3f size) {
		if (mapping.isJsonObject()) {
			var face = mapping.getAsJsonObject().getAsJsonObject(direction.getSerializedName());
			if (face == null) return null;
			var origin = face.getAsJsonArray("uv");
			if (origin.size() == 4) {
				float left = origin.get(0).getAsFloat();
				float top = origin.get(1).getAsFloat();
				return new float[]{left, top, origin.get(2).getAsFloat() - left, origin.get(3).getAsFloat() - top};
			}
			var extent = face.getAsJsonArray("uv_size");
			return new float[]{origin.get(0).getAsFloat(), origin.get(1).getAsFloat(), extent.get(0).getAsFloat(), extent.get(1).getAsFloat()};
		}
		float left = mapping.getAsJsonArray().get(0).getAsFloat();
		float top = mapping.getAsJsonArray().get(1).getAsFloat();
		return switch (direction) {
			case UP -> new float[]{left + size.z, top, size.x, size.z};
			case DOWN -> new float[]{left + size.z + size.x, top + size.z, size.x, -size.z};
			case EAST -> new float[]{left, top + size.z, size.z, size.y};
			case NORTH -> new float[]{left + size.z, top + size.z, size.x, size.y};
			case WEST -> new float[]{left + size.z + size.x, top + size.z, size.z, size.y};
			case SOUTH -> new float[]{left + size.z * 2 + size.x, top + size.z, size.x, size.y};
		};
	}

	void glow(PoseStack poses, SubmitNodeCollector buffers, PyroVisuals.Frame frame) {
		buffers.submitCustomGeometry(poses, RenderTypes.entityTranslucentEmissive(texture),
				(pose, vertices) -> draw(pose, vertices, 0xf000f0, frame.color()));
	}

	void drawPaper(PoseStack poses, SubmitNodeCollector buffers, int light, int paper) {
		var type = RenderTypes.entityCutout(PaperPalette.texture(texture, paper));
		buffers.submitCustomGeometry(poses, type, (pose, vertices) -> draw(pose, vertices, light, -1));
	}

	void draw(PoseStack poses, SubmitNodeCollector buffers, int light) {
		draw(poses, buffers, light, -1);
	}

	void draw(PoseStack poses, SubmitNodeCollector buffers, int light, int color) {
		var type = color == -1 ? RenderTypes.entityCutout(texture) : RenderTypes.entityTranslucent(texture);
		buffers.submitCustomGeometry(poses, type, (pose, vertices) -> draw(pose, vertices, light, color));
	}

	void draw(PoseStack.Pose pose, VertexConsumer output, int light, int color) {
		for (Vertex vertex : vertices) {
			var point = vertex.point;
			var normal = vertex.normal;
			output.addVertex(pose, point.x, point.y, point.z).setColor(color).setUv(vertex.horizontal, vertex.vertical)
					.setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, normal.x, normal.y, normal.z);
		}
	}

	List<Vertex> vertices() {
		return List.copyOf(vertices);
	}

	/** 没有独立实体模型的摔炮和窜天猴按物品纹理的透明轮廓挤出。 */
	void extrude(BufferedImage image) {
		for (int y = 0; y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				if ((image.getRGB(x, y) >>> 24) < 128) continue;

				float u = (x + 0.5F) / image.getWidth();
				float v = (y + 0.5F) / image.getHeight();
				var center = new Vector3f(x + 0.5F, image.getHeight() - y - 0.5F, 0);
				for (Direction face : Direction.values()) {
					var normal = new Vector3f(face.getStepX(), face.getStepY(), face.getStepZ());
					var up = face.getAxis().isVertical() ? new Vector3f(0, 0, -face.getStepY()) : new Vector3f(0, 1, 0);
					var right = new Vector3f(up).cross(normal);
					for (int corner = 0; corner < 4; corner++) {
						var point = new Vector3f(normal).fma(CORNER_U[corner] * 2 - 1, right)
								.fma(1 - CORNER_V[corner] * 2, up).mul(0.5F).add(center);
						vertices.add(new Vertex(point, normal, u, v));
					}
				}
			}
		}
	}

	record Vertex(Vector3f point, Vector3f normal, float horizontal, float vertical) {}
}
