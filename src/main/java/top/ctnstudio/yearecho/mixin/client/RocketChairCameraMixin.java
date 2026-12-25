package top.ctnstudio.yearecho.mixin.client;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.ctnstudio.yearecho.world.entity.firework.RocketChairEntity;

@Mixin(Camera.class)
public abstract class RocketChairCameraMixin {
	@Shadow protected abstract void setPosition(Vec3 position);

	@Shadow private double getMaxZoom(double distance) {
		throw new AssertionError();
	}

	@Redirect(method = "setup", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/Camera;getMaxZoom(D)D"))
	private double yearEcho$chairZoom(Camera camera, double distance, BlockGetter level, Entity entity,
			boolean detached, boolean reverse, float partial) {
		var client = Minecraft.getInstance();
		if (camera == client.gameRenderer.getMainCamera() && detached && entity == client.player
				&& entity.getVehicle() instanceof RocketChairEntity chair) {
			double height = RocketChairEntity.SEAT + entity.getEyeHeight() + entity.getMyRidingOffset();
			setPosition(chair.getPosition(partial).add(0, height + 1.35, 0));
			distance = 7.8F + Math.min(1.8F, chair.boost() * 0.36F);
		}
		return getMaxZoom(distance);
	}

	@Inject(method = "setup", at = @At("RETURN"))
	private void yearEcho$cockpit(BlockGetter level, Entity entity, boolean detached, boolean reverse,
			float partial, CallbackInfo callback) {
		var client = Minecraft.getInstance();
		if ((Object) this == client.gameRenderer.getMainCamera() && entity == client.player && !detached
				&& entity.getVehicle() instanceof RocketChairEntity chair) {
			setPosition(chair.eyeAnchor(partial));
		}
	}
}
