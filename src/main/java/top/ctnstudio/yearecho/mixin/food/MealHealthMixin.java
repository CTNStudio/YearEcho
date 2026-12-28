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
	@org.spongepowered.asm.mixin.Unique
	private int yearEcho$effectDepth;
	@org.spongepowered.asm.mixin.Unique
	private MobEffectInstance yearEcho$spent;

	@com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod(method = "tickEffects")
	private void yearEcho$processEffects(com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original) {
		yearEcho$effectDepth++;
		try {
			original.call();
		} finally {
			if (--yearEcho$effectDepth == 0 && yearEcho$spent != null && (Object)this instanceof ServerPlayer player) {
				MobEffectInstance spent = yearEcho$spent;
				yearEcho$spent = null;
				if (player.getEffect(MealBuff.HEART) == spent) {
					player.removeEffect(MealBuff.HEART);
				}
			}
		}
	}

	@Inject(method = "setHealth", at = @At("TAIL"))
	private void yearEcho$pool(float health, CallbackInfo callback) {
		if (!((Object)this instanceof ServerPlayer player) || !player.hasEffect(MealBuff.HEART)) return;
		var data = player.getPersistentData();
		String key = "yearecho_meal_floor";
		if (!data.contains(key)) return;
		float floor = Math.max(data.getFloatOr(key, 0F), player.getHealth() - 6);
		data.putFloat(key, floor);
		if (player.getHealth() > floor) return;
		if (yearEcho$effectDepth > 0) {
			yearEcho$spent = player.getEffect(MealBuff.HEART);
		} else {
			player.removeEffect(MealBuff.HEART);
		}
	}

	@Inject(method = "onEffectsRemoved", at = @At("TAIL"))
	private void yearEcho$clearFloor(java.util.Collection<MobEffectInstance> effects, CallbackInfo callback) {
		if ((Object)this instanceof ServerPlayer player && effects.stream().anyMatch(effect -> effect.getEffect().equals(MealBuff.HEART))) {
			player.getPersistentData().remove("yearecho_meal_floor");
		}
	}
}
