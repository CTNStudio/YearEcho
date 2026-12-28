package top.ctnstudio.yearecho.mixin.food;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ctnstudio.yearecho.food.MealBuff;

@Mixin(LivingEntity.class)
public abstract class MealArmorMixin {
	@ModifyArgs(method = "getDamageAfterArmorAbsorb", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/damagesource/CombatRules;getDamageAfterAbsorb(Lnet/minecraft/world/entity/LivingEntity;FLnet/minecraft/world/damagesource/DamageSource;FF)F"))
	private void yearEcho$pierce(Args args) {
		DamageSource source = args.get(2);
		if (!(source.getEntity() instanceof LivingEntity attacker) || source.is(net.minecraft.world.damagesource.DamageTypes.THORNS)) return;
		var buff = attacker.getEffect(MealBuff.PIERCE);
		if (buff == null) return;
		int points = Math.min(2, buff.getAmplifier() + 1);
		args.set(3, Math.max(0F, (float)args.get(3) - points));
		args.set(4, Math.max(0F, (float)args.get(4) - points));
	}
}
