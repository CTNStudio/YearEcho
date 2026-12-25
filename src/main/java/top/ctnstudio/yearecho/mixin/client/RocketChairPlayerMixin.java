package top.ctnstudio.yearecho.mixin.client;

import net.minecraft.util.Mth;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.ctnstudio.yearecho.world.entity.firework.RocketChairEntity;

@Mixin(AvatarRenderer.class)
public abstract class RocketChairPlayerMixin {
	@Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V",
			at = @At("HEAD"), cancellable = true)
	private void yearEcho$seat(AvatarRenderState state, PoseStack poses, float yaw, float scale, CallbackInfo callback) {
		var level = Minecraft.getInstance().level;
		if (level == null || !(level.getEntity(state.id) instanceof AbstractClientPlayer player)
				|| !(player.getVehicle() instanceof RocketChairEntity chair)) {
			return;
		}
		var attachment = player.getVehicleAttachmentPoint(chair);
		float partial = state.partialTick;
		var offset = chair.seatAnchor(partial).subtract(attachment).subtract(player.getPosition(partial));
		poses.translate(offset.x / scale, offset.y / scale, offset.z / scale);
		poses.translate(0, attachment.y / scale, 0);
		poses.mulPose(chair.attitude(partial).rotateY(Mth.PI));
		poses.translate(0, -attachment.y / scale, 0);
		callback.cancel();
	}
}
