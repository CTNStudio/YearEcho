package top.ctnstudio.yearecho.client.decoration;

import net.minecraft.world.item.DyeColor;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.common.resource.ModGeoResources;
import com.google.gson.JsonObject;
import org.joml.Vector3f;
import top.ctnstudio.yearecho.world.item.decoration.IncenseItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;

import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.ItemStack;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.world.item.firecracker.SparklerItem;

public final class SparklerModel {
	private static FixtureMesh shoulderTube;
	private static Vector3f tubeMouth;
	private static SparklerModel incense;
	private static SparklerModel litIncense;
	private static final SparklerModel[] UNLIT = new SparklerModel[DyeColor.values().length];
	private static final SparklerModel[] BURNING = new SparklerModel[DyeColor.values().length];

	private final FixtureMesh grip;
	private final FixtureMesh coating;
	private final FixtureMesh ember;
	private final Vector3f pivot;
	private final Vector3f spark;

	public static void reload(ResourceManager resources) {
		PaperPalette.reset();
		shoulderTube = new FixtureMesh(ModGeoResources.texture("firework_tube_long"));
		var tube = FixtureMesh.geometry(resources, YearEcho.id("geckolib/models/entity/firework/tube/long.json"));
		shoulderTube.bake(tube, "body", 0);
		tubeMouth = FixtureMesh.locator(tube, "launch_points", "launch_01");
		var rod = FixtureMesh.geometry(resources, "held_sparkler");
		for (var color : DyeColor.values()) {
			String name = color == DyeColor.WHITE ? "firework_sparkler" : "firework_sparkler_" + color.getName();
			UNLIT[color.ordinal()] = new SparklerModel(rod, name);
			BURNING[color.ordinal()] = new SparklerModel(rod, name + "_lit");
		}
		var stick = FixtureMesh.geometry(resources, "held_incense");
		incense = new SparklerModel(stick, "incense");
		litIncense = new SparklerModel(stick, "incense_lit");
	}

	static void drawTube(ItemStack stack, long now, float partial, PoseStack poses, SubmitNodeCollector buffers, int light) {
		var fuse = stack.get(YearEchoDataComponents.FUSE.get());
		var frame = PyroVisuals.evaluate("firework_tube_long", fuse == null ? 0 : fuse.deadline() - now - partial, now + (double) partial);
		frame.apply(poses);
		shoulderTube.draw(poses, buffers, light);
		if (frame != PyroVisuals.OFF) {
			shoulderTube.glow(poses, buffers, frame);
		}
	}

	static Vector3f tubeMouth(PoseStack poses) {
		return poses.last().pose().transformPosition(new Vector3f(tubeMouth));
	}

	SparklerModel(JsonObject geometry, String name) {
		boolean stick = name.equals("incense") || name.equals("incense_lit");
		var texture = YearEcho.id("textures/" + (stick ? "block/" : "item/held/") + ModGeoResources.path(name) + ".png");
		grip = new FixtureMesh(texture);
		grip.bake(geometry, stick ? "stick" : "grip", 0);
		coating = stick ? null : new FixtureMesh(texture);
		if (coating != null) { coating.bake(geometry, "coating", 0); }
		ember = !stick && name.endsWith("_lit") ? new FixtureMesh(texture) : null;
		if (ember != null) { ember.bake(geometry, "ember", 0); }
		String group = stick ? "stick" : "coating";
		pivot = FixtureMesh.pivot(geometry, group);
		spark = FixtureMesh.locator(geometry, group, "spark");
	}

	void shorten(PoseStack poses, int remaining) {
		poses.translate(pivot.x, pivot.y, pivot.z);
		poses.scale(1, (float) remaining / SparklerItem.BURN_DURATION, 1);
		poses.translate(-pivot.x, -pivot.y, -pivot.z);
	}

	Vector3f locate(PoseStack poses) {
		return poses.last().pose().transformPosition(new Vector3f(spark));
	}

	static Vector3f render(ItemStack stack, long now, PoseStack poses, SubmitNodeCollector buffers, int light) {
		if (stack.getItem() instanceof IncenseItem) {
			var held = IncenseItem.isLit(stack) ? litIncense : incense;
			held.grip.draw(poses, buffers, light);
			return held.locate(poses);
		}
		var model = (SparklerItem.isLit(stack) ? BURNING : UNLIT)[((SparklerItem) stack.getItem()).color().ordinal()];
		int remaining = SparklerItem.remaining(stack, now);
		model.grip.draw(poses, buffers, light);
		poses.pushPose();
		model.shorten(poses, remaining);
		if (remaining > 0) { model.coating.draw(poses, buffers, light); }
		Vector3f tip = model.locate(poses);
		poses.popPose();
		if (model.ember != null) {
			poses.pushPose();
			poses.last().pose().setTranslation(tip);
			poses.translate(-model.spark.x, -model.spark.y, -model.spark.z);
			model.ember.draw(poses, buffers, 0xF000F0);
			poses.popPose();
		}
		return tip;
	}
}
