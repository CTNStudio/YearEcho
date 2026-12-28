package top.ctnstudio.yearecho.mixin.food;

import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ctnstudio.yearecho.food.MealBuff;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PiglinAi.class)
public abstract class MealPiglinMixin {
	@Inject(method = "isWearingGold", at = @At("HEAD"), cancellable = true)
	private static void yearEcho$welcome(LivingEntity wearer, CallbackInfoReturnable<Boolean> result) {
		if (wearer.hasEffect(MealBuff.GOLD.get())) {
			result.setReturnValue(true);
		}
	}
}
