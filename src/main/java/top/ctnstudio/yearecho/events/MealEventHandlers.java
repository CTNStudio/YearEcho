package top.ctnstudio.yearecho.events;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.food.MealEvents;

@EventBusSubscriber(modid = YearEcho.MOD_ID)
public final class MealEventHandlers {
	private MealEventHandlers() {}

	@SubscribeEvent
	public static void allow(MobEffectEvent.Applicable event) {
		MealEvents.allow(event);
	}

	@SubscribeEvent
	public static void fall(LivingFallEvent event) {
		MealEvents.fall(event);
	}

	@SubscribeEvent
	public static void damage(LivingIncomingDamageEvent event) {
		MealEvents.damage(event);
	}

	@SubscribeEvent
	public static void mine(PlayerEvent.BreakSpeed event) {
		MealEvents.mine(event);
	}
}
