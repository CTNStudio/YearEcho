package top.ctnstudio.yearecho.client.instrument;

import top.ctnstudio.yearecho.network.instrument.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class EnsemblePlayback {
	private static final class Part {
		final UUID voice;
		final int instrument;
		final int[] events;
		final Vec3 position;
		final boolean fixed;
		int cursor;

		Part(CompoundTag tag) {
			voice = UUID.fromString(tag.getStringOr("voice", ""));
			instrument = tag.getIntOr("instrument", 0);
			events = tag.getIntArray("events").orElseGet(() -> new int[0]);
			position = new Vec3(tag.getDoubleOr("x", 0.0), tag.getDoubleOr("y", 0.0), tag.getDoubleOr("z", 0.0));
			fixed = tag.getBooleanOr("fixed", false);
		}
	}

	private static final List<Part> parts = new ArrayList<>();
	private static long startTick;
	private static boolean gMajor;
	private static net.minecraft.client.multiplayer.ClientLevel activeLevel;

	public static void receive(CompoundTag tag) {
		if (tag.getBooleanOr("quick_ended", false)) {
			ClientEventHandler.finishQuickEnsemble();
			return;
		}
		if (tag.getBooleanOr("stop", false)) {
			clear();
			return;
		}
		if (tag.contains("remove")) {
			UUID voice = UUID.fromString(tag.getStringOr("remove", ""));
			stopPart(voice);
			return;
		}
		clear();
		startTick = tag.getLongOr("start", 0L);
		gMajor = tag.getBooleanOr("g_major", false);
		activeLevel = Minecraft.getInstance().level;
		var tracks = tag.getListOrEmpty("parts");
		for (int i = 0; i < tracks.size(); i++) {
			parts.add(new Part(tracks.getCompoundOrEmpty(i)));
		}
	}

	public static void stopPart(UUID voice) {
		parts.removeIf(part -> part.voice.equals(voice));
		PerformanceAudio.stop(voice);
	}

	public static boolean isPlaying(UUID player) {
		return parts.stream().anyMatch(part -> part.voice.equals(player));
	}

	public static boolean isPlayingGuzheng(UUID player) {
		return parts.stream().anyMatch(part -> part.voice.equals(player)
				&& part.instrument == top.ctnstudio.yearecho.common.music.InstrumentType.GUZHENG.performanceId());
	}

	public static void tick() {
		if (parts.isEmpty()) return;
		var level = Minecraft.getInstance().level;
		if (level == null || level != activeLevel) {
			clear();
			return;
		}
		long elapsed = (level.getGameTime() - startTick) * 50;
		for (Part part : parts) {
			while (part.cursor < part.events.length && part.events[part.cursor] <= elapsed) {
				int index = part.cursor;
				part.cursor += 4;
				var note = new ModNetwork.Note(part.instrument, part.events[index + 1],
						part.events[index + 2], (part.events[index + 3] & 1) != 0, (part.events[index + 3] & 2) != 0);
				if (part.fixed) {
					PerformanceAudio.playAt(part.voice, part.position, null, note, gMajor);
				} else {
					if (level.getPlayerByUUID(part.voice) instanceof net.minecraft.world.entity.player.Player player) {
						PerformanceAudio.playAt(part.voice, player.position(), part.voice, note, gMajor);
					}
				}
			}
			if (part.cursor == part.events.length) {
				PerformanceAudio.stop(part.voice);
			}
		}
		parts.removeIf(part -> part.cursor == part.events.length);
	}

	public static void clear() {
		parts.forEach(part -> PerformanceAudio.stop(part.voice));
		parts.clear();
		activeLevel = null;
	}
}
