package top.ctnstudio.yearecho.mixin.food;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ctnstudio.yearecho.food.TideClock;

@Mixin(MobEffectInstance.class)
public abstract class MealDurationMixin {
	@ModifyExpressionValue(method = "tickDownDuration", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/effect/MobEffectInstance;mapDuration(Lit/unimi/dsi/fastutil/ints/Int2IntFunction;)I"))
	private int yearEcho$duration(int remaining) {
		MobEffectInstance effect = (MobEffectInstance)(Object)this;
		return TideClock.PAUSED.isBound() && TideClock.PAUSED.get() == effect ? effect.getDuration() : remaining;
	}
}
