package top.ctnstudio.yearecho.mixin.food;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ctnstudio.yearecho.food.MealBuff;

@Mixin(MobEffectInstance.class)
public abstract class MealTideMixin {
	@WrapOperation(method = "tick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/effect/MobEffectInstance;tickDownDuration()I"))
	private int yearEcho$pause(MobEffectInstance effect, Operation<Integer> original, LivingEntity entity, Runnable update) {
		if (effect.getEffect().value() == MealBuff.TIDE.get() && entity.isUnderWater()) return effect.getDuration();
		return original.call(effect);
	}
}
