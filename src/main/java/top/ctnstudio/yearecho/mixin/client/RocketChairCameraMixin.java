package top.ctnstudio.yearecho.mixin.client;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.ctnstudio.yearecho.world.entity.firework.RocketChairEntity;

@Mixin(Camera.class)
public abstract class RocketChairCameraMixin {
	@Shadow protected abstract void setPosition(Vec3 position);

	@Inject(method = "alignWithEntity", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"))
	private void yearEcho$chairCenter(float partial, CallbackInfo callback) {
		var client = Minecraft.getInstance();
		var camera = (Camera) (Object) this;
		var entity = camera.entity();
		if (camera == client.gameRenderer.getMainCamera() && entity == client.player
				&& entity != null && entity.getVehicle() instanceof RocketChairEntity chair) {
			double height = RocketChairEntity.SEAT + entity.getEyeHeight() - entity.getVehicleAttachmentPoint(chair).y;
			setPosition(chair.getPosition(partial).add(0, height + 1.35, 0));
		}
	}

	@Inject(method = "alignWithEntity", at = @At("RETURN"))
	private void yearEcho$cockpit(float partial, CallbackInfo callback) {
		var client = Minecraft.getInstance();
		var camera = (Camera) (Object) this;
		var entity = camera.entity();
		var player = client.player;
		if (player != null && entity == player && camera == client.gameRenderer.getMainCamera()
				&& client.options.getCameraType().isFirstPerson()
				&& player.getVehicle() instanceof RocketChairEntity chair) {
			setPosition(chair.eyeAnchor(partial));
		}
	}
}
