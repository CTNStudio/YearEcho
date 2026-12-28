package top.ctnstudio.yearecho.mixin.food;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ctnstudio.yearecho.food.MealBuff;

@Mixin(MobEffectUtil.class)
public abstract class MealConduitMixin {
	@ModifyReturnValue(method = {"hasWaterBreathing", "hasDigSpeed"}, at = @At("RETURN"))
	private static boolean yearEcho$tide(boolean vanilla, LivingEntity entity) {
		return vanilla || entity.hasEffect(MealBuff.TIDE);
	}
}
