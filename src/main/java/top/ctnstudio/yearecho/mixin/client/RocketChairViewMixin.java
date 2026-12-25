package top.ctnstudio.yearecho.mixin.client;

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.ctnstudio.yearecho.client.firework.RocketChairClient;
import top.ctnstudio.yearecho.world.entity.firework.RocketChairEntity;

@Mixin(LocalPlayer.class)
public abstract class RocketChairViewMixin {
	@Inject(method = "getViewXRot", at = @At("RETURN"), cancellable = true)
	private void yearEcho$chairPitch(float partial, CallbackInfoReturnable<Float> cir) {
		if (((LocalPlayer) (Object) this).getVehicle() instanceof RocketChairEntity chair) {
			cir.setReturnValue(RocketChairClient.pitch(chair, cir.getReturnValue()));
		}
	}
}
