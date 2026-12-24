package top.ctnstudio.yearecho.client.decoration;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.RenderHandEvent;
import org.joml.Vector3f;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.world.item.decoration.IncenseItem;
import top.ctnstudio.yearecho.world.item.firecracker.FirecrackerChainItem;
import top.ctnstudio.yearecho.world.item.firecracker.FirecrackerItem;
import top.ctnstudio.yearecho.world.item.firecracker.LighterItem;
import top.ctnstudio.yearecho.world.item.firecracker.SparklerItem;
import top.ctnstudio.yearecho.world.item.firework.LongFireworkTubeItem;

public final class SparklerHand {

	public static void render(RenderHandEvent event) {
		var stack = event.getItemStack();
		if (!renders(stack)) return;

		Minecraft minecraft = Minecraft.getInstance();
		var player = minecraft.player;
		if (player == null || !HeldEffects.matchesView(minecraft, player, true)) return;
		event.setCanceled(true);
		HumanoidArm arm = event.getHand() == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
		int side = arm == HumanoidArm.LEFT ? -1 : 1;
		float swing = (float) Math.sin(Math.PI * Math.sqrt(event.getSwingProgress()));
		PoseStack poses = event.getPoseStack();
		poses.pushPose();
		if (stack.getItem() instanceof FirecrackerChainItem) {
			poses.translate(side * (0.42 - 0.08 * swing), -0.02 - event.getEquipProgress() * 0.65, -0.88 - 0.1 * swing);
			renderArm(event, player, side);
			poses.scale(0.4F, 0.4F, 0.4F);
			var tip = HeldChainModel.render(player, arm, poses, event.getMultiBufferSource(), event.getPackedLight(),
					FirecrackerChainItem.popped(stack), event.getPartialTick());
			renderFirstPersonParticle(arm, stack, tip, event.getMultiBufferSource(), 0.08F);
			poses.popPose();
			return;
		}
		if (stack.getItem() instanceof LighterItem) {
			LighterHandAnimator.render(event, poses, side);
			poses.popPose();
			return;
		}
		renderLitItem(event, poses, player, arm, side, swing);
		poses.popPose();
	}

	private static void renderLitItem(RenderHandEvent event, PoseStack poses, LocalPlayer player,
			HumanoidArm arm, int side, float swing) {
		var stack = event.getItemStack();
		var minecraft = Minecraft.getInstance();
		if (stack.getItem() instanceof FirecrackerItem || stack.is(YearEchoItems.FIRECRACKER_LARGE.get())) {
			// Render the vanilla item ourselves so the hand-local flame can be submitted
			// after the world particle pass in this same first-person hand pass.
			var context = arm == HumanoidArm.RIGHT ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
					: ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
			minecraft.getItemRenderer().renderStatic(stack, context, event.getPackedLight(),
					net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, poses,
				event.getMultiBufferSource(), player.level(), player.getId());
			var tip = new Vector3f(0.55F * 4.5F / 16, (3 + 0.55F * 6.5F) / 16, 1.0F / 16);
			poses.last().pose().transformPosition(tip);
			renderFirstPersonParticle(arm, stack, tip, event.getMultiBufferSource(), 0.10F);
			return;
		}
		if (stack.getItem() instanceof LongFireworkTubeItem) {
			tubePose(poses, side, event.getEquipProgress());
			SparklerModel.shoulderTube.draw(poses, event.getMultiBufferSource(), event.getPackedLight());
			var tip = SparklerModel.tubeMouth(poses);
			renderFirstPersonParticle(arm, stack, tip, event.getMultiBufferSource(), 0.09F);
			HeldEffects.emit(player, arm, stack, tip, true);
		} else {
			float time = player.tickCount + event.getPartialTick();
			float wave = stack.getItem() instanceof SparklerItem && SparklerItem.isLit(stack) ? (float) Math.sin(time * 0.15F) : 0;
			poses.translate(side * (0.35 - 0.09 * swing), -0.32 - event.getEquipProgress() * 0.55, -0.62);
			poses.mulPose(Axis.ZP.rotationDegrees(side * (22 + 15 * wave + 24 * swing)));
			poses.mulPose(Axis.XP.rotationDegrees(-22 - 14 * swing - 6 * wave * wave));
			poses.scale(0.64F, 0.64F, 0.64F);
			poses.translate(0, 0.29, 0);
			var tip = SparklerModel.render(stack, player.level().getGameTime(), poses, event.getMultiBufferSource(), event.getPackedLight());
			renderFirstPersonParticle(arm, stack, tip, event.getMultiBufferSource(), 0.10F);
			HeldEffects.emit(player, arm, stack, tip, true);
		}
	}

	private static boolean renders(ItemStack stack) {
		boolean sparkler = stack.getItem() instanceof SparklerItem;
		boolean chain = stack.is(YearEchoItems.FIRECRACKER_CHAIN.get());
		boolean tube = stack.getItem() instanceof LongFireworkTubeItem;
		boolean lighter = stack.getItem() instanceof LighterItem;
		boolean throwable = (stack.getItem() instanceof FirecrackerItem || stack.is(YearEchoItems.FIRECRACKER_LARGE.get()))
				&& YearEchoDataComponents.FUSE.has(stack);
		return chain || tube || sparkler || lighter || throwable || stack.getItem() instanceof IncenseItem;
	}

	private static void renderFirstPersonParticle(HumanoidArm arm, ItemStack stack, Vector3f tip,
	                                              net.minecraft.client.renderer.MultiBufferSource buffers, float size) {
		boolean active = YearEchoDataComponents.FUSE.has(stack)
				|| (stack.getItem() instanceof SparklerItem && SparklerItem.isLit(stack))
				|| (stack.getItem() instanceof IncenseItem && IncenseItem.isLit(stack));
		if (!active) {
			FirstPersonParticleManager.stop(arm);
			return;
		}
		FirstPersonParticleManager.render(arm, stack.getItem(), tip, buffers, size,
				stack.getItem() instanceof SparklerItem, stack.getItem() instanceof IncenseItem);
	}

	static void tubePose(PoseStack poses, int side, float equip) {
		poses.translate(side * 0.36, -0.24 - equip * 0.55, -0.16);
		poses.mulPose(Axis.YP.rotationDegrees(side * 8));
		poses.mulPose(Axis.XP.rotationDegrees(-81));
		poses.scale(0.85F, 1.05F, 0.85F);
	}

	static void renderArm(RenderHandEvent event, LocalPlayer player, int side) {
		var dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
		if (player.isInvisible() || !(dispatcher.getRenderer(player) instanceof PlayerRenderer renderer)) return;
		PoseStack poses = event.getPoseStack();
		poses.pushPose();
		poses.translate(side * 0.07, 0.055, 0.075);
		poses.mulPose(Axis.YP.rotationDegrees(side * 32));
		poses.mulPose(Axis.XP.rotationDegrees(-60));
		poses.mulPose(Axis.YP.rotationDegrees(180));
		poses.scale(0.78F, 0.78F, 0.78F);
		// Centre the palm on the grip for both vanilla arm widths.
		poses.translate(side * 6 / 16, -10.5F / 16, 0);
		if (side < 0) { renderer.renderLeftHand(poses, event.getMultiBufferSource(), event.getPackedLight(), player); }
		else { renderer.renderRightHand(poses, event.getMultiBufferSource(), event.getPackedLight(), player); }
		poses.popPose();
	}
}
