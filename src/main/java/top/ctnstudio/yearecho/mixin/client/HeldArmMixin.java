package top.ctnstudio.yearecho.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.ctnstudio.yearecho.client.decoration.HeldEffects;
import top.ctnstudio.yearecho.client.firework.RocketChairClient;
import top.ctnstudio.yearecho.client.render.granular.GrainPose;
import top.ctnstudio.yearecho.world.entity.firework.RocketChairEntity;

@Mixin(HumanoidModel.class)
public abstract class HeldArmMixin {

	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
	private void yearEcho$raiseArms(HumanoidRenderState state, CallbackInfo callback) {
		if (!(state instanceof AvatarRenderState avatar)) return;
		var model = (HumanoidModel<?>) (Object) this;
		var level = Minecraft.getInstance().level;
		if (level != null && level.getEntity(avatar.id) instanceof Player player) {
			if (player.getVehicle() instanceof RocketChairEntity chair) {
				RocketChairClient.animate(model, player, chair, state.ageInTicks);
				return;
			}
			GrainPose.animate(player, model.leftArm, model.rightArm, model.body, state.ageInTicks, state.xRot);
		}
		HeldEffects.pose(model.leftArm, state.leftHandItemStack, true, state.ageInTicks, state.xRot);
		HeldEffects.pose(model.rightArm, state.rightHandItemStack, false, state.ageInTicks, state.xRot);
	}
}
