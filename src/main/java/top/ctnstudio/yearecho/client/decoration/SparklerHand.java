package top.ctnstudio.yearecho.client.decoration;

import top.ctnstudio.yearecho.mixin.client.ItemStackStateAccessor;
import top.ctnstudio.yearecho.mixin.client.ItemLayerAccessor;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.entity.player.PlayerModelType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Vector3f;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.world.item.decoration.IncenseItem;
import top.ctnstudio.yearecho.world.item.firecracker.FirecrackerChainItem;
import top.ctnstudio.yearecho.world.item.firecracker.LighterItem;
import top.ctnstudio.yearecho.world.item.firecracker.SparklerItem;
import top.ctnstudio.yearecho.world.item.firework.LongFireworkTubeItem;

public final class SparklerHand {

	public static void render(RenderHandEvent event) {
		var stack = event.getItemStack();

		Minecraft minecraft = Minecraft.getInstance();
		var player = minecraft.player;
		if (player == null || !HeldEffects.matchesView(minecraft, player, true)) return;
		boolean lighter = player.getItemInHand(event.getHand()).getItem() instanceof LighterItem;
		if (!lighter && !renders(stack)) return;
		event.setCanceled(true);
		if (!lighter && stack.getItem() instanceof LighterItem) return;
		HumanoidArm arm = event.getHand() == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
		int side = arm == HumanoidArm.LEFT ? -1 : 1;
		float swing = (float) Math.sin(Math.PI * Math.sqrt(event.getSwingProgress()));
		PoseStack poses = event.getPoseStack();
		poses.pushPose();
		if (lighter) {
			LighterHandAnimator.render(event, player, arm, side, swing);
			poses.popPose();
			return;
		}
		if (stack.getItem() instanceof FirecrackerChainItem) {
			poses.translate(side * (0.42 - 0.08 * swing), -0.02 - event.getEquipProgress() * 0.65, -0.88 - 0.1 * swing);
			renderArm(event, player, side, 0.07, 0.055, 0.075, 32, -60, 0.78F);
			poses.scale(0.4F, 0.4F, 0.4F);
			var tip = HeldChainModel.render(player, arm, true, poses, event.getSubmitNodeCollector(), event.getPackedLight(),
					event.getPartialTick());
			renderFirstPersonParticle(arm, stack, tip, event.getSubmitNodeCollector(), 0.08F);
			poses.popPose();
			return;
		}
		renderLitItem(event, poses, player, arm, side, swing);
		poses.popPose();
	}

	private static void renderLitItem(RenderHandEvent event, PoseStack poses, LocalPlayer player,
			HumanoidArm arm, int side, float swing) {
		var stack = event.getItemStack();
		if (stack.getItem() instanceof LongFireworkTubeItem) {
			float recoil = HeldEffects.recoil(player, arm, event.getPartialTick());
			tubePose(poses, side, event.getEquipProgress(), recoil);
			renderArm(event, player, side, 0.035, 0.30, -0.135, 12, 24, 0.72F);
			poses.translate(0, -0.14, 0);
			poses.scale(0.66F, 0.92F, 0.66F);
			SparklerModel.drawTube(stack, player.level().getGameTime(), event.getPartialTick(), poses,
					event.getSubmitNodeCollector(), event.getPackedLight());
			var tip = SparklerModel.tubeMouth(poses);
			FirstPersonParticleManager.renderLaunch(arm, stack.getItem(), tip, event.getSubmitNodeCollector());
			HeldEffects.emit(player, arm, stack, tip, true);
		} else {
			float time = player.tickCount + event.getPartialTick();
			float wave = stack.getItem() instanceof SparklerItem && SparklerItem.isLit(stack) ? (float) Math.sin(time * 0.15F) : 0;
			poses.translate(side * (0.35 - 0.09 * swing), -0.32 - event.getEquipProgress() * 0.55, -0.62);
			poses.mulPose(Axis.ZP.rotationDegrees(side * (22 + 15 * wave + 24 * swing)));
			poses.mulPose(Axis.XP.rotationDegrees(-22 - 14 * swing - 6 * wave * wave));
			poses.scale(0.64F, 0.64F, 0.64F);
			poses.translate(0, 0.29, 0);
			var tip = SparklerModel.render(stack, player.level().getGameTime(), poses, event.getSubmitNodeCollector(), event.getPackedLight());
			renderFirstPersonParticle(arm, stack, tip, event.getSubmitNodeCollector(), 0.10F);
		}
	}

	public static void renderFuse(LocalPlayer player, ItemStack stack, ItemStackRenderState model, boolean left,
			PoseStack poses, SubmitNodeCollector buffers) {
		if (model.isEmpty() || !HeldEffects.matchesView(Minecraft.getInstance(), player, true)) return;
		poses.pushPose();
		var layer = ((ItemStackStateAccessor) model).yearEcho$firstLayer();
		((ItemLayerAccessor) layer).yearEcho$applyTransform(poses.last());
		Vector3f tip = stack.is(YearEchoItems.FIRECRACKER_LARGE.get()) ? new Vector3f(7.5F, 7.5F, 0.5F)
				: stack.is(YearEchoItems.FIRECRACKER_MATCH.get()) ? new Vector3f(-4.5F, -1.5F, 0.5F)
				: new Vector3f(5.5F, 4.5F, 0.5F);
		poses.last().pose().transformPosition(tip.div(16));
		renderFirstPersonParticle(left ? HumanoidArm.LEFT : HumanoidArm.RIGHT, stack, tip, buffers, 0.04F);
		poses.popPose();
	}

	private static boolean renders(ItemStack stack) {
		boolean sparkler = stack.getItem() instanceof SparklerItem;
		boolean chain = stack.is(YearEchoItems.FIRECRACKER_CHAIN.get());
		boolean tube = stack.getItem() instanceof LongFireworkTubeItem;
		boolean lighter = stack.getItem() instanceof LighterItem;
		return chain || tube || sparkler || lighter || stack.getItem() instanceof IncenseItem;
	}

	private static void renderFirstPersonParticle(HumanoidArm arm, ItemStack stack, Vector3f tip,
	                                              SubmitNodeCollector buffers, float size) {
		boolean active = stack.has(YearEchoDataComponents.FUSE.get())
				|| (stack.getItem() instanceof SparklerItem && SparklerItem.isLit(stack))
				|| (stack.getItem() instanceof IncenseItem && IncenseItem.isLit(stack));
		if (!active) {
			FirstPersonParticleManager.stop(arm);
			return;
		}
		FirstPersonParticleManager.render(arm, stack.getItem(), tip, buffers, size,
				stack.getItem() instanceof SparklerItem, stack.getItem() instanceof IncenseItem);
	}

	static void tubePose(PoseStack poses, int side, float equip, float recoil) {
		poses.translate(side * 0.54, -0.04 - equip * 0.45, -0.14 + 0.08 * recoil);
		poses.mulPose(Axis.YP.rotationDegrees(side * 2));
		poses.mulPose(Axis.XP.rotationDegrees(-61 + recoil * 3.5F));
		poses.mulPose(Axis.ZP.rotationDegrees(side * -10));
	}

	static void renderArm(RenderHandEvent event, LocalPlayer player, int side, double x, double y, double z,
	                      float yaw, float pitch, float scale) {
		if (player.isInvisible()) return;
		var renderer = Minecraft.getInstance().getEntityRenderDispatcher().getPlayerRenderer(player);
		var texture = player.getSkin().body().texturePath();
		boolean slim = player.getSkin().model() == PlayerModelType.SLIM;
		var poses = event.getPoseStack();
		poses.pushPose();
		poses.translate(side * x, y, z);
		poses.mulPose(Axis.YP.rotationDegrees(side * yaw));
		poses.mulPose(Axis.XP.rotationDegrees(pitch));
		poses.mulPose(Axis.YP.rotationDegrees(180));
		poses.scale(scale, scale, scale);
		poses.translate(side * (slim ? 5.5 : 6.0) / 16.0, -(slim ? 11.0 : 10.5) / 16.0, 0.0);
		if (side < 0) {
			renderer.renderLeftHand(poses, event.getSubmitNodeCollector(), event.getPackedLight(), texture,
					player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE), player);
		} else {
			renderer.renderRightHand(poses, event.getSubmitNodeCollector(), event.getPackedLight(), texture,
					player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE), player);
		}
		poses.popPose();
	}
}
