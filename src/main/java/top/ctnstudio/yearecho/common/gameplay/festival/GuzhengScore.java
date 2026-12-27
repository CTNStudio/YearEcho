package top.ctnstudio.yearecho.common.gameplay.festival;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.registry.YearEchoSounds;

import top.ctnstudio.yearecho.common.music.MusicSequence;
import top.ctnstudio.yearecho.common.music.NoteEvent;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import java.util.Comparator;

public final class GuzhengScore {
	public static final int MAX_NOTES = 512;
	public static final int MAX_TICKS = 20 * 180;
	public static final int KEYS = 21;
	private static final String TAG = "yearecho_guzheng";

	// 最低 8 位存琴键编号，其余位存相对服务端起始刻的偏移量。
	public static int encode(int tick, int key) {
		return (tick << 8) | key;
	}

	public static MusicSequence readLegacy(ItemStack sheet) {
		int[] notes = read(sheet);
		if (notes.length == 0) return null;
		MusicSequence sequence = new MusicSequence();
		long[] next = new long[KEYS];
		for (int i = notes.length - 1; i >= 0; i--) {
			int key = notes[i] & 255;
			long time = (notes[i] >>> 8) * 50L;
			long end = next[key] == 0 ? time + 250 : Math.min(time + 250, next[key]);
			sequence.addEvent(new NoteEvent(time, key / 7, key % 7 + 1, true, 0));
			sequence.addEvent(new NoteEvent(end, key / 7, key % 7 + 1, false, 0));
			next[key] = time;
		}
		sequence.getEvents().sort(Comparator.comparingLong(NoteEvent::getTimestamp).thenComparing(NoteEvent::isStart));
		return sequence;
	}

	public static void clearLegacy(ItemStack sheet) {
		if (sheet.hasTag()) {
			sheet.removeTagKey(TAG);
		}
	}

	public static int[] read(ItemStack sheet) {
		if (!sheet.is(YearEchoItems.SHEET_MUSIC.get())) return new int[0];
		if (YearEchoDataComponents.SCORE.has(sheet)) {
			MusicSequence score = MusicSequence.fromNBT(YearEchoDataComponents.SCORE.get(sheet));
			if (score == null || score.getInstrumentOrdinal() != 0) return new int[0];
			return score.getEvents().stream().filter(event -> event.isStart() && event.getKey() > 0)
					.mapToInt(event -> encode((int) ((event.getTimestamp() + 25) / 50), event.getOctave() * 7 + event.getKey() - 1))
					.toArray();
		}
		int[] notes = sheet.hasTag() ? sheet.getTag().getIntArray(TAG) : new int[0];
		if (notes.length > MAX_NOTES) {
			return new int[0];
		}
		int previous = -1;
		int chord = 0;
		for (int entry : notes) {
			int tick = entry >>> 8;
			int key = entry & 255;
			if (tick < previous || tick > MAX_TICKS || key >= KEYS) {
				return new int[0];
			}
			if (tick != previous) {
				chord = 0;
			}
			if ((chord & (1 << key)) != 0 || Integer.bitCount(chord) >= 7) {
				return new int[0];
			}
			chord |= 1 << key;
			previous = tick;
		}
		return notes;
	}

	public static ItemStack write(int[] notes) {
		ItemStack sheet = new ItemStack(YearEchoItems.SHEET_MUSIC.get());
		sheet.getOrCreateTag().putIntArray(TAG, notes);
		return sheet;
	}

	public static void play(ServerLevel level, BlockPos pos, int key) {
		level.playSound(null, pos, YearEchoSounds.GUZHENG.get(key).get(), SoundSource.RECORDS, 1.0F, 1.0F);
		level.sendParticles(ParticleTypes.NOTE, pos.getX() + .5, pos.getY() + 1.1, pos.getZ() + .5,
				0, key / 24.0, 0, 0, 1);
	}
}
