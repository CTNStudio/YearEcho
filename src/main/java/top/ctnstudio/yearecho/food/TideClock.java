package top.ctnstudio.yearecho.food;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

public final class TideClock {
	public static final ScopedValue<MobEffectInstance> PAUSED = ScopedValue.newInstance();

	private TideClock() {}

	// All sources and levels of active TIDE pause underwater. Hidden effects keep ticking.
	public static boolean paused(LivingEntity owner, MobEffectInstance effect) {
		return effect.getEffect().equals(MealBuff.TIDE) && owner.isUnderWater();
	}
}
