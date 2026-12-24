package top.ctnstudio.yearecho.client.decoration;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RenderHandEvent;

class LighterHandAnimator {
	static void render(RenderHandEvent event, PoseStack poses, int side) {
		float equip = event.getEquipProgress();
		float switchProgress = Math.max(0.0F, Math.min(1.0F, (1.0F - equip) / 0.35F));
		float lighterSwing = (float) Math.sin(Math.PI * switchProgress);
		float open = Math.max(0.0F, Math.min(1.0F, (switchProgress - 0.22F) / 0.52F));
		poses.translate(side * (0.34F - 0.08F * lighterSwing), -0.28F - equip * 0.48F, -0.60F);
		poses.mulPose(Axis.ZP.rotationDegrees(side * (20.0F + 16.0F * lighterSwing)));
		poses.mulPose(Axis.XP.rotationDegrees(-20.0F - 15.0F * lighterSwing));
		poses.scale(0.68F, 0.68F, 0.68F);
		SparklerHand.renderArm(event, Minecraft.getInstance().player, side);
		LighterModel.render(poses, event.getMultiBufferSource(), event.getPackedLight(), open);
		LighterModel.renderFlame(poses, event.getMultiBufferSource(), open);
	}
}
