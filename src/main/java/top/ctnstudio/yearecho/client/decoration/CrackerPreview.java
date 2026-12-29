package top.ctnstudio.yearecho.client.decoration;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.common.firework.CrackerProgram;
import top.ctnstudio.yearecho.common.resource.ModGeoResources;
import top.ctnstudio.yearecho.world.item.firecracker.FirecrackerChainItem;

public class CrackerPreview {
	private final List<Part> parts = new ArrayList<>();
	private final Vector3f min = new Vector3f(Float.POSITIVE_INFINITY);
	private final Vector3f max = new Vector3f(Float.NEGATIVE_INFINITY);
	private final PreviewSurface surface;
	private final int first;
	private CrackerProgram last;
	private int rotation;

	public CrackerPreview(ResourceManager resources, ItemStack stack) {
		String name = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
		first = name.equals("firecracker_chain") ? FirecrackerChainItem.popped(stack) : 0;
		var texture = switch (name) {
			case "big_red_firecracker" -> ModGeoResources.texture("firecracker_normal");
			case "firecracker_snap" -> YearEcho.id("textures/item/firecracker/snap.png");
			default -> ModGeoResources.texture(name);
		};
		var image = PaperPalette.read(resources, texture);
		surface = new PreviewSurface(image, name.equals("firecracker_two_stage") || name.equals("firecracker_snap"));
		if (name.equals("firecracker_snap")) {
			var mesh = new FixtureMesh(texture);
			mesh.extrude(image);
			include(mesh, 0);
			return;
		}
		if (name.equals("big_red_firecracker")) {
			bake(BigRedModel.section(resources), texture, name);
			return;
		}
		var geometry = YearEcho.id("geckolib/models/entity/" + ModGeoResources.path(name.equals("firecracker_match") ? "firecracker_normal" : name) + ".json");
		bake(FixtureMesh.geometry(resources, geometry), texture, name);
	}

	private void bake(JsonObject geometry, Identifier texture, String item) {
		boolean chain = item.equals("firecracker_chain");
		Map<String, JsonObject> bones = new HashMap<>();
		for (var element : geometry.getAsJsonArray("bones")) {
			var bone = element.getAsJsonObject();
			bones.put(bone.get("name").getAsString(), bone);
		}
		for (var entry : bones.entrySet()) {
			var bone = entry.getValue();
			if (!bone.has("cubes")) continue;

			String group = entry.getKey();
			// Only adjacent Big Red sections have a connecting cord.
			if (item.equals("big_red_firecracker") && group.equals("cord")) continue;
			int index = group.startsWith("cracker_") ? Integer.parseInt(group.substring(8)) - 1 : 0;
			boolean wrap = chain ? group.startsWith("cracker_") : group.equals("body");
			if (wrap && index < first) continue;

			var mesh = new FixtureMesh(texture);
			mesh.bakeBone(geometry, bone, transform(bones, bone));
			include(mesh, wrap ? index : -1);
		}
	}

	private static Matrix4f transform(Map<String, JsonObject> bones, JsonObject bone) {
		Matrix4f result = new Matrix4f().scaling(-1, 1, 1);
		List<JsonObject> parents = new ArrayList<>();
		while (bone != null && parents.size() < bones.size()) {
			parents.add(bone);
			bone = bone.has("parent") ? bones.get(bone.get("parent").getAsString()) : null;
		}
		for (int index = parents.size() - 1; index >= 0; index--) {
			var part = parents.get(index);
			var pivot = FixtureMesh.vector(part, "pivot").div(16);
			var angles = FixtureMesh.vector(part, "rotation").mul((float) Math.PI / 180);
			result.translate(pivot).rotateZYX(-angles.z, angles.y, -angles.x).translate(-pivot.x, -pivot.y, -pivot.z);
		}
		return result;
	}

	private void include(FixtureMesh mesh, int index) {
		var vertices = mesh.vertices();
		for (var vertex : vertices) {
			min.min(vertex.point());
			max.max(vertex.point());
		}
		parts.add(new Part(vertices, index));
	}

	public void render(GuiGraphicsExtractor graphics, CrackerProgram program, int angle, int x, int y) {
		if (last != program || angle != rotation) {
			rotation = angle;
			last = program;
			surface.clear();
			var center = new Vector3f(min).add(max).mul(0.5F);
			float scale = 71 / Math.max(0.01F, min.distance(max));
			var view = new Matrix4f().translation(54, 37, 0).scale(scale, -scale, scale)
					.rotateX(0.29F).rotateY((float) Math.toRadians(32 + angle)).translate(-center.x, -center.y, -center.z);
			for (var part : parts) {
				int paper = part.index < 0 ? -1 : program.tint(part.index);
				for (int i = 0; i < part.vertices.size(); i += 4) {
					surface.face(view, part.vertices.get(i), part.vertices.get(i + 1), part.vertices.get(i + 3), paper);
				}
			}
		}
		surface.draw(graphics, x, y);
	}

	private record Part(List<FixtureMesh.Vertex> vertices, int index) {
	}
}
