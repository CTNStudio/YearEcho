package top.ctnstudio.yearecho.mixin.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.ctnstudio.yearecho.client.decoration.HeldEffects;
import top.ctnstudio.yearecho.client.firework.RocketChairClient;
import top.ctnstudio.yearecho.client.render.granular.GrainPose;
import top.ctnstudio.yearecho.world.entity.firework.RocketChairEntity;

@Mixin(HumanoidModel.class)
public abstract class HeldArmMixin {

	@Unique private boolean yearEcho$banked;

	@Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
	private void yearEcho$raiseArms(LivingEntity actor, float swing, float amount, float time,
	                                         float yaw, float pitch, CallbackInfo callback) {
		if (!(actor instanceof Player player)) return;
		var model = (HumanoidModel<?>) (Object) this;
		if (yearEcho$banked) {
			model.body.zRot = 0;
			yearEcho$banked = false;
		}
		if (player.getVehicle() instanceof RocketChairEntity chair) {
			yearEcho$banked = true;
			RocketChairClient.animate(model, player, chair, time);
			return;
		}
		GrainPose.animate(player, model.leftArm, model.rightArm, model.body, time, pitch);
		boolean left = player.getMainArm() == HumanoidArm.LEFT;
		HeldEffects.pose(model.leftArm, left ? player.getMainHandItem() : player.getOffhandItem(), true, time, pitch);
		HeldEffects.pose(model.rightArm, left ? player.getOffhandItem() : player.getMainHandItem(), false, time, pitch);
	}
}
