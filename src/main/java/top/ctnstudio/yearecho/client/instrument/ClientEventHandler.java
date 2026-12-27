package top.ctnstudio.yearecho.client.instrument;

import top.ctnstudio.yearecho.common.music.InstrumentType;
import top.ctnstudio.yearecho.common.item.instrument.InstrumentItem;
import top.ctnstudio.yearecho.common.item.instrument.SheetMusicItem;
import top.ctnstudio.yearecho.common.music.MusicSequence;
import top.ctnstudio.yearecho.common.music.NoteEvent;
import top.ctnstudio.yearecho.network.instrument.ModNetwork;
import top.ctnstudio.yearecho.network.instrument.EnsembleNetwork;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.Arrays;

public final class ClientEventHandler {
	private static final KeyMapping[] NOTES = {
		ModKeyBindings.KEY_1, ModKeyBindings.KEY_2, ModKeyBindings.KEY_3, ModKeyBindings.KEY_4,
		ModKeyBindings.KEY_5, ModKeyBindings.KEY_6, ModKeyBindings.KEY_7
	};
	private static boolean shortBow;
	private static final int[] activeOctaves = new int[NOTES.length];
	private static InstrumentType instrument;
	private static ItemStack heldInstrument;
	private static net.minecraft.core.BlockPos stand;
	private static boolean quickEnsemble;
	private static MusicSequence recording;
	private static long recordStart;
	private static MusicSequence playback;
	private static long playStart;
	private static int playIndex;

	public static boolean isPerforming() { return instrument != null; }

	public static void onKeyInput(InputEvent.Key event) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null) return;

		if (event.getAction() == GLFW.GLFW_RELEASE && instrument != null) {
			releaseNote(player, event);
			return;
		}
		if (event.getAction() != GLFW.GLFW_PRESS) return;

		int key = event.getKey();
		var input = event.getKeyEvent();
		if ((key == GLFW.GLFW_KEY_ESCAPE || mc.options.keyUse.matches(input)) && stopByInput(player)) return;
		if (mc.screen != null) return;
		if (ModKeyBindings.PERFORMANCE_MODE.matches(input)) {
			togglePerformance(player);
			return;
		}
		if (ModKeyBindings.ENSEMBLE_LOBBY.matches(input)) {
			EnsembleScreen.openLobby();
			return;
		}
		if (instrument == null || quickEnsemble || !validInstrument(player)) return;
		if (playback != null || EnsemblePlayback.isPlaying(player.getUUID())) return;

		if (instrument == InstrumentType.ERHU && ModKeyBindings.BOW.matches(input)) {
			shortBow = !shortBow;
			show(player, shortBow ? "bow_short" : "bow_long", ModKeyBindings.BOW.getTranslatedKeyMessage());
			return;
		}
		if (ModKeyBindings.RECORD.matches(input)) {
			toggleRecording(player);
			return;
		}
		pressNote(player, input);
	}

	private static void toggleRecording(LocalPlayer player) {
		if (recording != null) {
			saveRecording(player);
			return;
		}
		if (!SheetMusicItem.blank(player.getOffhandItem())) {
			show(player, "need_sheet");
			return;
		}

		recording = new MusicSequence();
		recording.setInstrumentOrdinal(instrument.performanceId());
		recordStart = milliseconds();
		show(player, "record");
	}

	private static void pressNote(LocalPlayer player, net.minecraft.client.input.KeyEvent input) {
		for (int index = 0; index < NOTES.length; index++) {
			if (!NOTES[index].matches(input)) continue;

			int octave = selectedOctave();
			if (!instrument.isKeyValid(octave, index)) return;
			if (!instrument.holdsUntilNextNote()) {
				activeOctaves[index] = octave;
			}
			play(player, octave, index, true);
			return;
		}
	}

	private static void releaseNote(LocalPlayer player, InputEvent.Key event) {
		for (int index = 0; index < NOTES.length; index++) {
			if (activeOctaves[index] < 0 || !NOTES[index].matches(event.getKeyEvent())) continue;

			play(player, activeOctaves[index], index, false);
			activeOctaves[index] = -1;
			return;
		}
	}

	public static void onMouseButton(InputEvent.MouseButton.Pre event) {
		var mc = Minecraft.getInstance();
		if (mc.screen != null || mc.player == null || event.getAction() != GLFW.GLFW_PRESS) return;
		var mouse = new net.minecraft.client.input.MouseButtonEvent(0, 0,
				new net.minecraft.client.input.MouseButtonInfo(event.getButton(), event.getModifiers()));
		if (ModKeyBindings.PERFORMANCE_MODE.matchesMouse(mouse)) {
			if (togglePerformance(mc.player)) {
				event.setCanceled(true);
			}
		} else {
			if (mc.options.keyUse.matchesMouse(mouse) && stopByInput(mc.player)) {
				event.setCanceled(true);
			}
		}
	}

	private static boolean togglePerformance(LocalPlayer player) {
		if (stopByInput(player)) return true;
		startHeldInstrument();
		return isPerforming();
	}

	public static void onMovement(MovementInputUpdateEvent event) {
		var mc = Minecraft.getInstance();
		if (event.getEntity() != mc.player || (instrument != InstrumentType.GUZHENG
				&& !EnsemblePlayback.isPlayingGuzheng(event.getEntity().getUUID()))) return;
		var input = event.getInput();
		input.keyPresses = net.minecraft.world.entity.player.Input.EMPTY;
		if (mc.player != null) {
			mc.player.setSprinting(false);
		}
	}

	public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
		if (instrument != null) {
			event.setSwingHand(false);
			event.setCanceled(true);
		}
	}

	public static void onScroll(InputEvent.MouseScrollingEvent event) {
		if (isPerforming()) {
			event.setCanceled(true);
		}
	}

	public static void onTick(ClientTickEvent.Post event) {
		Minecraft mc = Minecraft.getInstance();
		EnsemblePlayback.tick();
		PerformanceAudio.prune();
		LocalPlayer player = mc.player;
		if (instrument == null || player == null) return;
		if (mc.screen != null || !mc.isWindowActive() || !player.isAlive() || !validInstrument(player)) {
			end(player);
			return;
		}
		if (recording != null && milliseconds() - recordStart > 600_000) {
			saveRecording(player);
		}
		if (playback == null) return;

		long elapsed = milliseconds() - playStart;
		var events = playback.getEvents();
		while (playIndex < events.size() && events.get(playIndex).getTimestamp() <= elapsed) {
			NoteEvent note = events.get(playIndex++);
			int range = instrument.playbackOctave(note.getOctave());
			int key = instrument.playbackKey(note.getKey()) - 1;
			if (instrument.isKeyValid(range, key)) {
				// The articulation bit selects a clean attack for scored dizi notes.
				boolean staccato = instrument == InstrumentType.DIZI || (instrument == InstrumentType.ERHU && note.isShortBow());
				send(player, new ModNetwork.Note(instrument.performanceId(), range, key, note.isStart(), staccato));
			}
		}
		if (playIndex >= events.size() && elapsed >= playback.getTotalDurationMillis() + 500) {
			playback = null;
			send(player, new ModNetwork.Note(0, 0, -1, false));
		}
	}

	public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
		EnsemblePlayback.clear();
		PerformanceAudio.clear();
		reset();
	}

	public static void startHeldInstrument() {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player != null && instrument == null && player.getMainHandItem().getItem() instanceof InstrumentItem item
				&& item.canPlayInHand()) {
			heldInstrument = player.getMainHandItem();
			start(player, item.getType());
		}
	}

	public static void startStand(net.minecraft.core.BlockPos pos) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null || instrument != null) return;
		stand = pos.immutable();
		start(player, InstrumentType.GUZHENG);
	}

	private static void start(LocalPlayer player, InstrumentType type) {
		instrument = type;
		Arrays.fill(activeOctaves, -1);
		if (type == InstrumentType.ERHU) {
			show(player, shortBow ? "bow_short" : "bow_long", ModKeyBindings.BOW.getTranslatedKeyMessage());
		} else {
			show(player, "start", instrument.displayName());
		}
		if (player.getOffhandItem().getItem() instanceof top.ctnstudio.yearecho.common.item.instrument.EnsembleScoreItem) {
			quickEnsemble = true;
			CompoundTag data = new CompoundTag();
			if (stand != null) {
				data.putLong("stand", stand.asLong());
			}
			ClientPacketDistributor.sendToServer(new EnsembleNetwork.Action("quick_start", 0, data));
			return;
		}
		MusicSequence score = SheetMusicItem.read(player.getOffhandItem());
		if (score != null && score.getNoteCount() > 0) {
			playback = score;
			playStart = milliseconds();
			playIndex = 0;
		}
	}

	private static boolean validInstrument(LocalPlayer player) {
		return stand == null ? player.getMainHandItem() == heldInstrument
				: top.ctnstudio.yearecho.world.block.festival.GuzhengStandBlock.playable(player.level(), stand, player);
	}

	private static int selectedOctave() {
		// The input event fires before vanilla updates the modifier key mappings.
		var window = Minecraft.getInstance().getWindow().handle();
		int down = ModKeyBindings.OCTAVE_DOWN.getKey().getValue();
		int up = ModKeyBindings.OCTAVE_UP.getKey().getValue();
		if (down >= 0 && GLFW.glfwGetKey(window, down) == GLFW.GLFW_PRESS) return 0;
		if (up >= 0 && GLFW.glfwGetKey(window, up) == GLFW.GLFW_PRESS) return instrument.getOctaveCount() - 1;
		return Math.min(1, instrument.getOctaveCount() - 1);
	}

	private static void play(LocalPlayer player, int octave, int key, boolean start) {
		boolean staccato = instrument == InstrumentType.ERHU && shortBow && start;
		send(player, new ModNetwork.Note(instrument.performanceId(), octave, key, start, staccato));
		if (recording != null && playback == null) {
			long time = Math.min(600_000, milliseconds() - recordStart);
			finishRecordedWindNote(time);
			if (recording.getEvents().size() >= ModNetwork.MAX_EVENTS) {
				saveRecording(player);
				return;
			}
			recording.addEvent(new NoteEvent(time, octave, key + 1, start, instrument.performanceId(), staccato));
			if (recording.getEvents().size() >= ModNetwork.MAX_EVENTS) {
				saveRecording(player);
			}
		}
	}

	private static void send(LocalPlayer player, ModNetwork.Note note) {
		if (stand != null) {
			PerformanceAudio.playAt(player.getUUID(), stand.getCenter(), null, note);
			if (player.connection != null) {
				ClientPacketDistributor.sendToServer(new ModNetwork.StandNote(stand, note));
			}
			return;
		}
		PerformanceAudio.play(player, note);
		if (player.connection != null) {
			ClientPacketDistributor.sendToServer(note);
		}
	}

	private static void finishRecordedWindNote(long time) {
		if (!instrument.holdsUntilNextNote() || recording.getEvents().isEmpty()) return;
		NoteEvent last = recording.getEvents().getLast();
		if (last.isStart()) {
			recording.addEvent(new NoteEvent(time, last.getOctave(), last.getKey(), false, last.getInstrumentOrdinal()));
		}
	}

	private static void saveRecording(LocalPlayer player) {
		if (recording == null) return;
		finishRecordedWindNote(Math.min(600_000, milliseconds() - recordStart));
		if (recording.getNoteCount() > 0 && SheetMusicItem.blank(player.getOffhandItem())) {
			ClientPacketDistributor.sendToServer(new ModNetwork.SaveScore(recording.writeToNBT()));
			show(player, "saved", recording.getNoteCount());
		}
		recording = null;
	}

	private static boolean stopByInput(LocalPlayer player) {
		if (isPerforming()) {
			end(player);
			return true;
		}
		if (!EnsemblePlayback.isPlaying(player.getUUID())) return false;
		EnsemblePlayback.stopPart(player.getUUID());
		ClientPacketDistributor.sendToServer(new EnsembleNetwork.Action("leave", 0, new CompoundTag()));
		show(player, "stop");
		return true;
	}

	private static void end(LocalPlayer player) {
		if (player.connection != null) {
			ClientPacketDistributor.sendToServer(new EnsembleNetwork.Action("quick_stop", 0, new CompoundTag()));
		}
		saveRecording(player);
		send(player, new ModNetwork.Note(0, 0, -1, false));
		reset();
		show(player, "stop");
	}

	public static void finishQuickEnsemble() {
		var player = Minecraft.getInstance().player;
		if (quickEnsemble && player != null) {
			reset();
			show(player, "stop");
		}
	}

	private static void reset() {
		quickEnsemble = false;
		instrument = null;
		heldInstrument = null;
		stand = null;
		recording = null;
		playback = null;
		Arrays.fill(activeOctaves, -1);
	}

	private static long milliseconds() {
		return System.nanoTime() / 1_000_000L;
	}

	private static void show(LocalPlayer player, String key, Object... arguments) {
		player.sendOverlayMessage(Component.translatable("message.yearecho." + key, arguments));
	}
}
