package top.ctnstudio.yearecho.mixin.food;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffectInstance;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import top.ctnstudio.yearecho.food.TideClock;

@Mixin(LivingEntity.class)
public abstract class MealTideMixin {
	@WrapOperation(method = "tickEffects", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/effect/MobEffectInstance;tickServer(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Ljava/lang/Runnable;)Z"))
	private boolean yearEcho$serverTick(MobEffectInstance effect, ServerLevel level, LivingEntity owner,
			Runnable update, Operation<Boolean> original) {
		if (!TideClock.paused(owner, effect)) return original.call(effect, level, owner, update);
		return ScopedValue.where(TideClock.PAUSED, effect).call(() -> original.call(effect, level, owner, update));
	}

	@WrapOperation(method = "tickEffects", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/effect/MobEffectInstance;tickClient()V"))
	private void yearEcho$clientTick(MobEffectInstance effect, Operation<Void> original) {
		if (TideClock.paused((LivingEntity)(Object)this, effect)) {
			ScopedValue.where(TideClock.PAUSED, effect).run(() -> original.call(effect));
		} else {
			original.call(effect);
		}
	}

	@WrapWithCondition(method = "tickEffects", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;onEffectUpdated(Lnet/minecraft/world/effect/MobEffectInstance;ZLnet/minecraft/world/entity/Entity;)V"))
	private boolean yearEcho$periodicUpdate(LivingEntity owner, MobEffectInstance effect, boolean refresh, Entity source) {
		return refresh || !TideClock.paused(owner, effect);
	}
}
