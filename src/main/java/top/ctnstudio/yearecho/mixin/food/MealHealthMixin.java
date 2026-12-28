package top.ctnstudio.yearecho.mixin.food;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ctnstudio.yearecho.food.MealBuff;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class MealHealthMixin {
	@Inject(method = "setHealth", at = @At("TAIL"))
	private void yearEcho$pool(float health, CallbackInfo callback) {
		if (!((Object)this instanceof ServerPlayer player) || !player.hasEffect(MealBuff.HEART.get())) return;
		var data = player.getPersistentData();
		String key = "yearecho_meal_floor";
		if (!data.contains(key)) return;
		float floor = Math.max(data.getFloat(key), player.getHealth() - 6);
		data.putFloat(key, floor);
		if (player.getHealth() <= floor) {
			player.removeEffect(MealBuff.HEART.get());
		}
	}
}
