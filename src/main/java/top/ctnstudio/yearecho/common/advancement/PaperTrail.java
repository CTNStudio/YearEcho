package top.ctnstudio.yearecho.common.advancement;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.UUID;
import java.util.function.Predicate;

/** 一个维度内按爆响顺序记录的纸屑。清扫接触和落点有效性由世界提供。 */
class PaperTrail<P> {
	private static final int MAX_SCRAPS = 8192;
	private final Deque<Mark<P>> scraps = new ArrayDeque<>();

	void scatter(UUID owner, UUID stringId, P point, long now) {
		expire(now);
		if (scraps.size() >= MAX_SCRAPS) {
			scraps.removeFirst();
		}
		scraps.addLast(new Mark<>(owner, stringId, point, now));
	}

	void finish(UUID owner, UUID stringId) {
		for (Mark<P> scrap : scraps) {
			if (scrap.owner.equals(owner) && scrap.stringId.equals(stringId)) {
				scrap.complete = true;
			}
		}
	}

	boolean sweep(UUID player, long now, Predicate<P> touched, Predicate<P> available) {
		expire(now);
		boolean earned = false;
		for (Iterator<Mark<P>> it = scraps.iterator(); it.hasNext();) {
			Mark<P> scrap = it.next();
			if (!touched.test(scrap.point)) continue;
			it.remove();
			if (scrap.complete && scrap.owner.equals(player) && available.test(scrap.point)) {
				earned = true;
			}
		}
		return earned;
	}

	private void expire(long now) {
		while (!scraps.isEmpty() && now - scraps.getFirst().created >= 1200) {
			scraps.removeFirst();
		}
	}

	private static class Mark<P> {
		private final UUID owner;
		private final UUID stringId;
		private final P point;
		private final long created;
		private boolean complete;

		private Mark(UUID owner, UUID stringId, P point, long created) {
			this.owner = owner;
			this.stringId = stringId;
			this.point = point;
			this.created = created;
		}
	}
}
