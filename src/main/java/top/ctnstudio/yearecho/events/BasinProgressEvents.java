package top.ctnstudio.yearecho.events;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.common.gameplay.festival.FestivalProgress;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.server.physics.BasinProgress;

@EventBusSubscriber(modid = YearEcho.MOD_ID)
public class BasinProgressEvents {
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void fallDamage(LivingDamageEvent event) {
		if (event.getEntity() instanceof ServerPlayer player && event.getAmount() > 0
				&& event.getSource().is(DamageTypeTags.IS_FALL)) {
			BasinProgress.fallDamage(player);
		}
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void killed(LivingDeathEvent event) {
		if (event.getEntity() instanceof Enemy && event.getSource().getEntity() instanceof ServerPlayer killer
				&& killer.getItemBySlot(EquipmentSlot.HEAD).is(YearEchoItems.IRON_BASIN.get())) {
			FestivalProgress.trigger(killer, "basin_helmet_combat");
		}
	}

	@SubscribeEvent
	public static void tick(TickEvent.PlayerTickEvent event) {
		if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;

		BasinProgress.tick(player);
	}
}
