package top.ctnstudio.yearecho.common.decoration;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import top.ctnstudio.yearecho.world.block.decoration.PaperBlock;
import top.ctnstudio.yearecho.world.blockentity.decoration.PaperEntity;

/** 服务端每个玩家只保留最近一次编辑。弱引用避免编辑器保活玩家、世界和卸载的区块。 */
public class PaperEdit {
	private static final Map<Player, PaperEdit> EDITS = new WeakHashMap<>();
	private long latest;
	private @Nullable Snapshot current;

	static void handle(Player player, PaperPayload packet) {
		if (player.level().isClientSide() || packet.session() <= 0) return;
		if (!player.isAlive() || player.isRemoved() || player instanceof ServerPlayer server && server.hasDisconnected()) {
			invalidate(player);
			return;
		}
		PaperEdit edit = EDITS.computeIfAbsent(player, ignored -> new PaperEdit());
		if (packet.action() == PaperPayload.OPEN) {
			edit.begin(player, packet);
			return;
		}
		if (packet.session() == edit.latest && edit.current != null) {
			Snapshot snapshot = edit.current;
			edit.current = null;
			if (packet.action() == PaperPayload.SAVE && snapshot.matches(player, packet)) {
				PaperRun.save(player, snapshot.run(), packet.data());
			}
		}
	}

	/** 退出和换维时撤销会话，保留序号以拒绝迟到的同号开启包。 */
	public static void invalidate(Player player) {
		if (player.level().isClientSide()) return;
		PaperEdit edit = EDITS.get(player);
		if (edit != null) {
			edit.current = null;
		}
	}

	private void begin(Player player, PaperPayload packet) {
		if (packet.session() <= latest) return;
		latest = packet.session();
		current = null;
		Level level = player.level();
		if (!packet.data().isEmpty() || !level.dimension().identifier().equals(packet.dimension())) return;
		PaperRun run = PaperRun.editable(player, packet.pos(), packet.revision());
		if (run == null) return;
		Direction step = PaperBlock.along(run.state);
		List<WeakReference<BlockEntity>> papers = new ArrayList<>();
		for (int index = 0; index < run.tiles.size(); index++) {
			BlockEntity tile = level.getBlockEntity(run.start.relative(step, index));
			if (!(tile instanceof PaperEntity) || tile.isRemoved()) return;
			papers.add(new WeakReference<>(tile));
		}
		current = new Snapshot(packet, run, papers);
	}

	private record Snapshot(PaperPayload open, PaperRun run, List<WeakReference<BlockEntity>> papers) {
		boolean matches(Player player, PaperPayload save) {
			Level level = player.level();
			if (!open.dimension().equals(level.dimension().identifier()) || !save.dimension().equals(open.dimension())
					|| !save.pos().equals(open.pos()) || save.revision() != open.revision()) return false;
			PaperRun now = PaperRun.editable(player, open.pos(), open.revision());
			if (now == null || !run.start.equals(now.start) || run.state != now.state || !run.tiles.equals(now.tiles)) return false;
			Direction step = PaperBlock.along(run.state);
			for (int index = 0; index < papers.size(); index++) {
				BlockEntity original = papers.get(index).get();
				BlockPos tile = run.start.relative(step, index);
				if (original == null || original.isRemoved() || level.getBlockEntity(tile) != original) return false;
			}
			return true;
		}
	}
}
