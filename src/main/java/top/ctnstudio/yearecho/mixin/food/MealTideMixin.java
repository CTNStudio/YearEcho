package top.ctnstudio.yearecho.mixin.food;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ctnstudio.yearecho.food.MealBuff;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(MobEffectInstance.class)
public abstract class MealTideMixin {
	@Shadow
	protected abstract int tickDownDuration();

	@Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/effect/MobEffectInstance;tickDownDuration()I"))
	private int yearEcho$pause(MobEffectInstance effect, LivingEntity entity, Runnable update) {
		if (effect.getEffect() == MealBuff.TIDE.get() && entity.isUnderWater()) return effect.getDuration();
		return tickDownDuration();
	}
}
