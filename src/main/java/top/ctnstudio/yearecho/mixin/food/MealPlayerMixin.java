package top.ctnstudio.yearecho.mixin.food;

import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ctnstudio.yearecho.food.MealBuff;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class MealPlayerMixin {
	@Inject(method = "canEat", at = @At("HEAD"), cancellable = true)
	private void yearEcho$appetite(boolean always, CallbackInfoReturnable<Boolean> result) {
		if (((Player)(Object)this).hasEffect(MealBuff.CHILI)) {
			result.setReturnValue(true);
		}
	}
}
