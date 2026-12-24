package top.ctnstudio.yearecho.events;

import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.server.physics.EntityMotion;

@SuppressWarnings("SuspiciousMethodCalls")
@EventBusSubscriber(modid = YearEcho.MOD_ID)
public class EntityMotionEvents {
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void entityJoined(EntityJoinLevelEvent event) {
		if (event.getLevel() instanceof ServerLevel server) {
			EntityMotion.joined(server, event.getEntity());
		}
	}

	@SubscribeEvent
	public static void entityLeft(EntityLeaveLevelEvent event) {
		if (event.getLevel() instanceof ServerLevel server) {
			EntityMotion.left(server, event.getEntity());
		}
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void entityResized(EntityEvent.Size event) {
		if (event.getEntity().level() instanceof ServerLevel server && event.getEntity().isAddedToWorld()) {
			EntityMotion.queueLanding(server, event.getEntity());
		}
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void entityTeleported(EntityTeleportEvent event) {
		if (event.getEntity().level() instanceof ServerLevel server) {
			EntityMotion.queueLanding(server, event.getEntity());
		}
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void beforeLevelTick(LevelTickEvent event) {
		if (event.phase != TickEvent.Phase.START) return;
		if (event.level instanceof ServerLevel server) {
			EntityMotion.beforeLevelTick(server);
		}
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void afterLevelTick(LevelTickEvent event) {
		if (event.phase != TickEvent.Phase.END) return;
		if (event.level instanceof ServerLevel server) {
			EntityMotion.afterLevelTick(server);
		}
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void afterServerTick(ServerTickEvent event) {
		if (event.phase != TickEvent.Phase.END) return;
		EntityMotion.afterServerTick(event.getServer());
	}
}
