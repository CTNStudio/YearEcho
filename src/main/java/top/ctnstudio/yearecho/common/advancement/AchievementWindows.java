package top.ctnstudio.yearecho.common.advancement;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** 仅服务端线程访问。一次性来源按玩家隔离，时间统一采用世界刻。 */
class AchievementWindows {
	private static final int MAX_SOURCES = 2048;
	private final Map<UUID, Long> bursts = new HashMap<>();
	private final Map<Source, Set<UUID>> chains = new LinkedHashMap<>();
	private final Map<UUID, Set<Long>> racks = new HashMap<>();
	private long rackTick = Long.MIN_VALUE;
	private long main = Long.MIN_VALUE;
	private long off = Long.MIN_VALUE;

	boolean secondBurst(UUID projectile, long now) {
		bursts.values().removeIf(tick -> tick > now || now - tick > 60);
		bursts.putIfAbsent(projectile, now);
		return bursts.size() >= 3;
	}

	boolean tubeShot(boolean mainHand, long now) {
		long opposite = mainHand ? off : main;
		if (mainHand) {
			main = now;
		} else {
			off = now;
		}
		return opposite != Long.MIN_VALUE && now >= opposite && now - opposite <= 20;
	}

	boolean chain(int number, UUID ignition, UUID end, int required) {
		Source source = new Source(number, ignition);
		Set<UUID> distinct = chains.computeIfAbsent(source, ignored -> new HashSet<>());
		if (chains.size() > MAX_SOURCES) {
			Iterator<Source> oldest = chains.keySet().iterator();
			oldest.next();
			oldest.remove();
		}
		distinct.add(end);
		if (distinct.size() < required) return false;
		chains.remove(source);
		return true;
	}

	boolean rack(UUID signal, long position, long now) {
		if (rackTick != now) {
			racks.clear();
			rackTick = now;
		}
		Set<Long> distinct = racks.computeIfAbsent(signal, ignored -> new HashSet<>());
		distinct.add(position);
		return distinct.size() >= 3;
	}

	private record Source(int number, UUID ignition) {
	}
}
