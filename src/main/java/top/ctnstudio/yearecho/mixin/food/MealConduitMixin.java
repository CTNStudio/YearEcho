package top.ctnstudio.yearecho.mixin.food;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ctnstudio.yearecho.food.MealBuff;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class MealConduitMixin {
	@org.spongepowered.asm.mixin.Unique
	private MobEffectInstance yearEcho$conduitView;

	@Inject(method = "hasEffect", at = @At("RETURN"), cancellable = true)
	private void yearEcho$tide(MobEffect type, CallbackInfoReturnable<Boolean> result) {
		if (!result.getReturnValue() && type == MobEffects.CONDUIT_POWER
				&& ((LivingEntity)(Object)this).hasEffect(MealBuff.TIDE.get())) {
					result.setReturnValue(true);
				}
	}

	// 原生潮涌优先，虚拟查询只提供同等级、同时长的潮涌快照，不能回写酸汤鱼。
	@Inject(method = "getEffect", at = @At("RETURN"), cancellable = true)
	private void yearEcho$conduit(MobEffect type, CallbackInfoReturnable<MobEffectInstance> result) {
		if (type == MobEffects.CONDUIT_POWER && result.getReturnValue() == null) {
			var tide = ((LivingEntity)(Object)this).getEffect(MealBuff.TIDE.get());
			if (tide != null) {
				if (yearEcho$conduitView == null || yearEcho$conduitView.getDuration() != tide.getDuration()
						|| yearEcho$conduitView.getAmplifier() != tide.getAmplifier()) {
					yearEcho$conduitView = new MobEffectInstance(type, tide.getDuration(), tide.getAmplifier(), false, false, false);
				}
				result.setReturnValue(yearEcho$conduitView);
			}
		}
	}
}
