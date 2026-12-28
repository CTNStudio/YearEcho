package top.ctnstudio.yearecho.client.decoration;

import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.client.Minecraft;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.item.DyeColor;
import top.ctnstudio.yearecho.common.firework.CrackerProgram;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.world.item.decoration.IncenseItem;
import top.ctnstudio.yearecho.world.entity.firework.FirecrackerChainEntity;
import top.ctnstudio.yearecho.world.item.firecracker.SparklerItem;
import top.ctnstudio.yearecho.common.resource.ModGeoResources;
import net.minecraft.world.phys.Vec3;

public class SparklerModel {
	static HeldChainModel chain;
	static FixtureMesh shoulderTube;
	private static Vector3f tubeMouth;
	private static SparklerModel incense;
	private static SparklerModel litIncense;
	private static final Map<DyeColor, SparklerModel> UNLIT = new EnumMap<>(DyeColor.class);
	private static final Map<DyeColor, SparklerModel> BURNING = new EnumMap<>(DyeColor.class);

	private final FixtureMesh grip;
	private final FixtureMesh coating;
	private final FixtureMesh ember;
	private final Vector3f pivot;
	private final Vector3f spark;

	SparklerModel(JsonObject geometry, String name) {
		boolean stick = name.equals("incense") || name.equals("incense_lit");
		var texture = YearEcho.id("textures/" + (stick ? "block/" : "item/held/") + ModGeoResources.path(name) + ".png");
		grip = new FixtureMesh(texture);
		grip.bake(geometry, stick ? "stick" : "grip", 0);
		coating = stick ? null : new FixtureMesh(texture);
		if (coating != null) {
			coating.bake(geometry, "coating", 0);
		}
		ember = !stick && name.endsWith("_lit") ? new FixtureMesh(texture) : null;
		if (ember != null) {
			ember.bake(geometry, "ember", 0);
		}
		String group = stick ? "stick" : "coating";
		pivot = FixtureMesh.pivot(geometry, group);
		spark = FixtureMesh.locator(geometry, group, "spark");
	}

	public static void reload(ResourceManager resources) {
		PaperPalette.reset();
		chain = new HeldChainModel(FixtureMesh.geometry(resources, ModGeoResources.model("firecracker_chain")));
		shoulderTube = new FixtureMesh(ModGeoResources.texture("firework_tube_long"));
		var tube = FixtureMesh.geometry(resources, ModGeoResources.model("firework_tube_long"));
		shoulderTube.bake(tube, "body", 0);
		tubeMouth = FixtureMesh.locator(tube, "launch_points", "launch_01");
		var rod = FixtureMesh.geometry(resources, "held_sparkler");
		for (DyeColor color : DyeColor.values()) {
			String name = color == DyeColor.WHITE ? "firework_sparkler" : "firework_sparkler_" + color.getName();
			UNLIT.put(color, new SparklerModel(rod, name));
			BURNING.put(color, new SparklerModel(rod, name + "_lit"));
		}
		var stick = FixtureMesh.geometry(resources, "held_incense");
		incense = new SparklerModel(stick, "incense");
		litIncense = new SparklerModel(stick, "incense_lit");
	}

	public static void renderChain(FirecrackerChainEntity entity, float partialTick, PoseStack poses, MultiBufferSource buffers, int light) {
		var vertices = buffers.getBuffer(RenderType.entityCutoutNoCull(ModGeoResources.texture("firecracker_chain")));
		var frame = PyroVisuals.evaluate("firecracker_chain", entity.remainingPopTicks(partialTick), entity.tickCount + partialTick);
		chain.drawWorld(poses, vertices, light, entity.links().pose(Vec3.ZERO, entity.getPhysicsRotation(partialTick), partialTick),
				entity.getPoppedCount(), frame, buffers, CrackerProgram.original(entity.recoveryStack()));
	}

	static void drawTube(ItemStack stack, long now, float partial, PoseStack poses, MultiBufferSource buffers, int light) {
		var fuse = stack.get(YearEchoDataComponents.FUSE);
		var frame = PyroVisuals.evaluate("firework_tube_long", fuse == null ? 0 : fuse.deadline() - now - partial, now + (double) partial);
		frame.apply(poses);
		shoulderTube.draw(poses, buffers, light);
		if (frame != PyroVisuals.OFF) {
			shoulderTube.glow(poses.last(), buffers, frame);
		}
	}

	static Vector3f tubeMouth(PoseStack poses) {
		return poses.last().pose().transformPosition(new Vector3f(tubeMouth));
	}

	/** 用掉落物自身的旋转与缩放绘制燃段，火星使用相同矩阵。 */
	public static boolean drawDrop(ItemEntity drop, PoseStack poses, MultiBufferSource buffers, int light) {
		ItemStack stack = drop.getItem();
		if (!(stack.getItem() instanceof SparklerItem) || stack.getCount() != 1) return false;

		poses.pushPose();
		poses.translate(0, 3.0 / 16, 0);
		poses.scale(0.5F, 0.5F, 0.5F);
		Vector3f tip = render(stack, drop.level().getGameTime(), poses, buffers, light);
		poses.popPose();
		if (SparklerItem.isLit(stack)) {
			Vec3 position = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().add(tip.x, tip.y, tip.z);
			SparklerSparks.follow(drop, HumanoidArm.RIGHT, position);
		}
		return true;
	}

	static Vector3f render(ItemStack stack, long now, PoseStack poses, MultiBufferSource buffers, int light) {
		if (stack.getItem() instanceof IncenseItem) {
			var held = IncenseItem.isLit(stack) ? litIncense : incense;
			held.grip.draw(poses, buffers, light);
			return held.locate(poses);
		}
		DyeColor color = ((SparklerItem) stack.getItem()).color();
		SparklerModel model = (SparklerItem.isLit(stack) ? BURNING : UNLIT).get(color);
		int remaining = SparklerItem.remaining(stack, now);
		model.grip.draw(poses, buffers, light);
		poses.pushPose();
		model.shorten(poses, remaining);
		if (remaining > 0) {
			model.coating.draw(poses, buffers, light);
		}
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

	void shorten(PoseStack poses, int remaining) {
		poses.translate(pivot.x, pivot.y, pivot.z);
		poses.scale(1, (float) remaining / SparklerItem.BURN_DURATION, 1);
		poses.translate(-pivot.x, -pivot.y, -pivot.z);
	}

	Vector3f locate(PoseStack poses) {
		return poses.last().pose().transformPosition(new Vector3f(spark));
	}
}
