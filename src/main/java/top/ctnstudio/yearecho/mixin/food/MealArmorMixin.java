package top.ctnstudio.yearecho.mixin.food;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.injection.Redirect;
import net.minecraft.world.damagesource.CombatRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ctnstudio.yearecho.food.MealBuff;

@Mixin(LivingEntity.class)
public abstract class MealArmorMixin {
	@Redirect(method = "getDamageAfterArmorAbsorb", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/damagesource/CombatRules;getDamageAfterAbsorb(FFF)F"))
	private float yearEcho$pierce(float amount, float armor, float toughness, DamageSource source, float damage) {
		if (source.getEntity() instanceof LivingEntity attacker
				&& (source.is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK)
				|| source.is(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE))) {
			var buff = attacker.getEffect(MealBuff.PIERCE.get());
			if (buff != null) {
				int points = Math.min(2, buff.getAmplifier() + 1);
				armor = Math.max(0, armor - points);
				toughness = Math.max(0, toughness - points);
			}
		}
		return CombatRules.getDamageAfterAbsorb(amount, armor, toughness);
	}
}
