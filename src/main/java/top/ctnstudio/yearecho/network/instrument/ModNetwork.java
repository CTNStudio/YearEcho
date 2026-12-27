package top.ctnstudio.yearecho.network.instrument;

import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.client.instrument.PerformanceAudio;
import top.ctnstudio.yearecho.common.music.InstrumentType;
import top.ctnstudio.yearecho.common.item.instrument.InstrumentItem;
import top.ctnstudio.yearecho.common.item.instrument.SheetMusicItem;
import top.ctnstudio.yearecho.common.music.MusicSequence;
import top.ctnstudio.yearecho.common.music.NoteEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.UUID;

public final class ModNetwork {
	public static final int MAX_EVENTS = 2048;
	private static final String PROTOCOL = "1";
	public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
			YearEcho.id("instrument"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

	public static void register() {
		CHANNEL.messageBuilder(Note.class, 0, NetworkDirection.PLAY_TO_SERVER)
				.encoder(ModNetwork::writeNote).decoder(ModNetwork::readNote)
				.consumerMainThread((msg, ctx) -> handleNote(ctx.get().getSender(), msg)).add();
		CHANNEL.messageBuilder(StandNote.class, 1, NetworkDirection.PLAY_TO_SERVER)
				.encoder(ModNetwork::writeStand).decoder(ModNetwork::readStand)
				.consumerMainThread((msg, ctx) -> handleStand(ctx.get().getSender(), msg)).add();
		CHANNEL.messageBuilder(HeardNote.class, 2, NetworkDirection.PLAY_TO_CLIENT)
				.encoder((msg, buf) -> {
					buf.writeUUID(msg.player());
					writeNote(msg.note(), buf);
				}).decoder(buf -> new HeardNote(buf.readUUID(), readNote(buf)))
				.consumerMainThread((msg, ctx) -> PerformanceAudio.hear(msg)).add();
		CHANNEL.messageBuilder(StandSound.class, 3, NetworkDirection.PLAY_TO_CLIENT)
				.encoder((msg, buf) -> {
					buf.writeUUID(msg.player());
					writeStand(msg.sound(), buf);
				}).decoder(buf -> new StandSound(buf.readUUID(), readStand(buf)))
				.consumerMainThread((msg, ctx) -> PerformanceAudio.playAt(msg.player(),
						msg.sound().pos().getCenter(), null, msg.sound().note())).add();
		CHANNEL.messageBuilder(SaveScore.class, 4, NetworkDirection.PLAY_TO_SERVER)
				.encoder((msg, buf) -> buf.writeNbt(msg.score())).decoder(buf -> new SaveScore(tag(buf)))
				.consumerMainThread((msg, ctx) -> saveScore(ctx.get().getSender(), msg.score(), InteractionHand.OFF_HAND, -1, false)).add();
		CHANNEL.messageBuilder(EditScore.class, 5, NetworkDirection.PLAY_TO_SERVER)
				.encoder((msg, buf) -> {
					buf.writeEnum(msg.hand());
					buf.writeVarInt(msg.slot());
					buf.writeNbt(msg.score());
				}).decoder(buf -> new EditScore(buf.readEnum(InteractionHand.class), buf.readVarInt(), tag(buf)))
				.consumerMainThread((msg, ctx) -> saveScore(ctx.get().getSender(), msg.score(), msg.hand(), msg.slot(), true)).add();
		EnsembleNetwork.register(CHANNEL);
	}

	static CompoundTag tag(FriendlyByteBuf buf) {
		CompoundTag data = buf.readNbt();
		return data == null ? new CompoundTag() : data;
	}

	static void sendToPlayer(ServerPlayer player, Object msg) {
		CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), msg);
	}

	private static void writeNote(Note msg, FriendlyByteBuf buf) {
		buf.writeVarInt(msg.instrument());
		buf.writeVarInt(msg.octave());
		buf.writeVarInt(msg.key());
		buf.writeBoolean(msg.start());
		buf.writeBoolean(msg.shortBow());
	}

	private static Note readNote(FriendlyByteBuf buf) {
		return new Note(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean(), buf.readBoolean());
	}

	private static void writeStand(StandNote msg, FriendlyByteBuf buf) {
		buf.writeBlockPos(msg.pos());
		writeNote(msg.note(), buf);
	}

	private static StandNote readStand(FriendlyByteBuf buf) {
		return new StandNote(buf.readBlockPos(), readNote(buf));
	}

	private static void handleStand(ServerPlayer player, StandNote message) {
		Note note = message.note();
		if (note.key() == -1) return;
		if (note.instrument() != InstrumentType.GUZHENG.performanceId()
				|| !InstrumentType.GUZHENG.isKeyValid(note.octave(), note.key())
				|| !top.ctnstudio.yearecho.world.block.festival.GuzhengStandBlock.playable(player.level(), message.pos(), player)) return;
		CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> player), new StandSound(player.getUUID(), message));
	}

	private static void handleNote(ServerPlayer player, Note note) {
		if (note.key() != -1) {
			if (!(player.getMainHandItem().getItem() instanceof InstrumentItem instrument)
					|| !instrument.canPlayInHand()
					|| instrument.getType().performanceId() != note.instrument()
					|| !instrument.getType().isKeyValid(note.octave(), note.key())) {
				return;
			}
		}
		CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> player), new HeardNote(player.getUUID(), note));
	}

	private static void saveScore(ServerPlayer player, CompoundTag tag, InteractionHand hand, int slot, boolean editing) {
		if (hand == InteractionHand.MAIN_HAND && player.getInventory().selected != slot) return;
		ItemStack sheet = player.getItemInHand(hand);
		if (!SheetMusicItem.canRecord(sheet)) return;
		if (!editing && !SheetMusicItem.blank(sheet)) return;
		MusicSequence score = MusicSequence.fromNBT(tag);
		if (score == null || (!editing && (score.getNoteCount() == 0 || score.hasExplicitRests()))) return;
		int id = score.getInstrumentOrdinal();
		InstrumentType type = InstrumentType.byPerformanceId(id);
		if (type == null) return;

		long previous = 0;
		for (NoteEvent event : score.getEvents()) {
			long time = event.getTimestamp();
			boolean rest = editing && score.hasExplicitRests() && event.getKey() == 0
					&& event.getOctave() >= 0 && event.getOctave() < type.getOctaveCount();
			if (time < previous || time > 600_000 || event.getInstrumentOrdinal() != id
					|| (!rest && !type.isKeyValid(event.getOctave(), event.getKey() - 1))) return;
			previous = time;
		}
		if (score.getTotalDurationMillis() != previous) return;
		SheetMusicItem.write(sheet, score);
		player.getInventory().setChanged();
		if (editing) {
			player.displayClientMessage(
					net.minecraft.network.chat.Component.translatable("message.yearecho.saved", score.getNoteCount()), true);
		}
	}

	public record EditScore(InteractionHand hand, int slot, CompoundTag score) {}
	public record Note(int instrument, int octave, int key, boolean start, boolean shortBow) {
		public Note(int instrument, int octave, int key, boolean start) {
			this(instrument, octave, key, start, false);
		}
	}
	public record StandNote(BlockPos pos, Note note) {}
	public record StandSound(UUID player, StandNote sound) {}
	public record HeardNote(UUID player, Note note) {}
	public record SaveScore(CompoundTag score) {}
}
