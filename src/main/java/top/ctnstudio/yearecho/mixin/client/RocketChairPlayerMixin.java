package top.ctnstudio.yearecho.mixin.client;

import net.minecraft.util.Mth;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.ctnstudio.yearecho.world.entity.firework.RocketChairEntity;

@Mixin(PlayerRenderer.class)
public abstract class RocketChairPlayerMixin {
	@Inject(method = "setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFF)V",
			at = @At("HEAD"), cancellable = true)
	private void yearEcho$seat(AbstractClientPlayer player, PoseStack poses, float bob, float yaw, float partial, CallbackInfo callback) {
		if (player.getVehicle() instanceof RocketChairEntity chair) {
			double pivot = -player.getMyRidingOffset();
			var offset = chair.seatAnchor(partial).subtract(0, pivot, 0).subtract(player.getPosition(partial));
			poses.translate(offset.x, offset.y + pivot, offset.z);
			poses.mulPose(chair.attitude(partial).rotateY(Mth.PI));
			poses.translate(0, -pivot, 0);
			callback.cancel();
		}
	}
}
