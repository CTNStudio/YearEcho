package top.ctnstudio.yearecho.world.entity.firework;

import java.lang.ref.WeakReference;
import java.util.UUID;

/** 同一次原版事件向每个监听者传递同一上下文对象。不同脉冲即使内容相同也不可合并。 */
final class RackPulse {
	private WeakReference<Object> last = new WeakReference<>(null);
	private UUID signal = UUID.randomUUID();

	synchronized UUID id(Object context) {
		if (last.get() != context) {
			last = new WeakReference<>(context);
			signal = UUID.randomUUID();
		}
		return signal;
	}
}
