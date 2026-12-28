package top.ctnstudio.yearecho.mixin.food;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ctnstudio.yearecho.food.MealBuff;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class MealHealthMixin {
	@Inject(method = "setHealth", at = @At("TAIL"))
	private void yearEcho$pool(float health, CallbackInfo callback) {
		if (!((Object)this instanceof ServerPlayer player) || !player.hasEffect(MealBuff.HEART)) return;
		var data = player.getPersistentData();
		String key = "yearecho_meal_floor";
		if (!data.contains(key)) return;
		float floor = Math.max(data.getFloat(key), player.getHealth() - 6);
		data.putFloat(key, floor);
		if (player.getHealth() <= floor) {
			player.removeEffect(MealBuff.HEART);
		}
	}

	// Attribute removal can clamp health while vanilla is iterating the effect map.
	@Inject(method = "onEffectRemoved", at = @At("HEAD"))
	private void yearEcho$release(MobEffectInstance effect, CallbackInfo callback) {
		if ((Object)this instanceof ServerPlayer player && effect.getEffect().value() == MealBuff.HEART.get()) {
			player.getPersistentData().remove("yearecho_meal_floor");
		}
	}
}
