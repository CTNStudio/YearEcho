package top.ctnstudio.yearecho.mixin.food;

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ctnstudio.yearecho.food.MealBuff;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LocalPlayer.class)
public abstract class MealSprintMixin {
	@Inject(method = "hasEnoughFoodToStartSprinting", at = @At("HEAD"), cancellable = true)
	private void yearEcho$fasting(CallbackInfoReturnable<Boolean> result) {
		if (((LocalPlayer)(Object)this).hasEffect(MealBuff.FASTING.get())) {
			result.setReturnValue(true);
		}
	}
}
