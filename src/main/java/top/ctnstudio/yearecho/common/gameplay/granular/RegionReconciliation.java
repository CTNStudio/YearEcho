package top.ctnstudio.yearecho.common.gameplay.granular;

import java.util.HashSet;
import java.util.Set;

/** 写入被拒后，旧采样作废。收到权威快照到本地替换完成之间不允许回写。 */
public class RegionReconciliation {
	private final Set<Long> conflicts = new HashSet<>();
	private long generation;

	/** 有未确认写入的 DATA 是服务端拒写回执，空快照同样需要替换。 */
	public void received(long key, boolean pending, Long previous, long authoritative) {
		if (!pending && (previous == null || previous == authoritative)) return;
		conflicts.add(key);
		generation++;
	}

	/** 启动异步采样时记录批次。 */
	public long generation() {
		return generation;
	}

	/** 服务端已换代或当前批次仍在等待替换时，丢弃整个旧观测。 */
	public boolean accepts(long captured) {
		return captured == generation && conflicts.isEmpty();
	}

	/** 每个冲突只替换一次，初次拉取不会清除本地刚生成的散料。 */
	public boolean replace(long key) {
		if (!conflicts.remove(key)) return false;
		generation++;
		return true;
	}

	/** 清理命令已切换服务端存档代次。 */
	public void reset() {
		conflicts.clear();
		generation++;
	}

	/** 与 GPU 使用相同的左闭右开区块范围，坐标单位为格。 */
	public static boolean contains(int chunkX, int chunkZ, double x, double z) {
		return Math.floor(x / 16) == chunkX && Math.floor(z / 16) == chunkZ;
	}
}
