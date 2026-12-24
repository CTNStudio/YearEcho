package top.ctnstudio.yearecho.server.physics;

import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import top.ctnstudio.yearecho.common.entity.projectile.firecracker.ThrownSnapCracker;

public class SnapCrackerTicks {
	private static final Map<ServerLevel, Set<ThrownSnapCracker>> ACTIVE = new IdentityHashMap<>();
	private static final Map<ServerLevel, Set<ThrownSnapCracker>> PENDING = new IdentityHashMap<>();

	public static boolean defer(ServerLevel server, ThrownSnapCracker snapCracker) {
		Set<ThrownSnapCracker> pending = PENDING.get(server);
		if (pending == null) {
			return false;
		}
		EntityMotion.activate(server);
		pending.add(snapCracker);
		return true;
	}

	public static void entityJoined(Level level, Entity entity) {
		if (level instanceof ServerLevel server && entity instanceof ThrownSnapCracker snap) {
			ACTIVE.computeIfAbsent(server, ignored -> new LinkedHashSet<>()).add(snap);
			if (PENDING.containsKey(server)) {
				EntityMotion.activate(server);
			}
		}
	}

	public static void entityLeft(Level level, Entity entity) {
		if (level instanceof ServerLevel server && entity instanceof ThrownSnapCracker snap) {
			Set<ThrownSnapCracker> active = ACTIVE.get(server);
			if (active != null && active.remove(snap) && active.isEmpty()) {
				ACTIVE.remove(server);
			}
		}
	}

	static void begin(ServerLevel server) {
		PENDING.put(server, new LinkedHashSet<>());
		if (ACTIVE.containsKey(server)) {
			EntityMotion.activate(server);
		}
	}

	static void finish(ServerLevel server) {
		Set<ThrownSnapCracker> pending = PENDING.remove(server);
		if (pending != null) {
			for (ThrownSnapCracker snap : pending) {
				if (!snap.isRemoved() && snap.level() == server) {
					snap.tick();
				}
			}
		}
	}

	public static void levelUnloaded(ServerLevel server) {
		ACTIVE.remove(server);
		PENDING.remove(server);
	}
}
