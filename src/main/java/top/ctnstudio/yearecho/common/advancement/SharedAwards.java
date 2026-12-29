package top.ctnstudio.yearecho.common.advancement;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import top.ctnstudio.yearecho.YearEcho;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 共享事件只在主世界保存尚未领取的玩家和序号，跨维度、重启后仍可领取。 */
class SharedAwards extends SavedData {
	private static final SavedDataType<SharedAwards> TYPE = new SavedDataType<>(YearEcho.id("festival_awards"),
			SharedAwards::new, CompoundTag.CODEC.xmap(SharedAwards::load, SharedAwards::snapshot));
	private final Map<UUID, Long> pending = new HashMap<>();

	static SharedAwards get(ServerLevel level) {
		return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
	}

	static void deliver(ServerLevel level, UUID owner, int number) {
		ServerPlayer player = level.getServer().getPlayerList().getPlayer(owner);
		if (player != null) {
			FestivalAchievements.award(player, number);
			return;
		}
		SharedAwards state = get(level);
		state.pending.merge(owner, 1L << number, (a, b) -> a | b);
		state.setDirty();
	}

	void claim(ServerPlayer player) {
		Long awards = pending.remove(player.getUUID());
		if (awards == null) return;
		for (FestivalCatalogue.Entry entry : FestivalCatalogue.ENTRIES) {
			if ((awards & (1L << entry.number())) != 0) {
				FestivalAchievements.award(player, entry.number());
			}
		}
		setDirty();
	}

	private static SharedAwards load(CompoundTag tag) {
		SharedAwards data = new SharedAwards();
		for (String id : tag.keySet()) {
			data.pending.put(UUID.fromString(id), tag.getLongOr(id, 0L));
		}
		return data;
	}

	private CompoundTag snapshot() {
		CompoundTag tag = new CompoundTag();
		pending.forEach((owner, awards) -> tag.putLong(owner.toString(), awards));
		return tag;
	}
}
