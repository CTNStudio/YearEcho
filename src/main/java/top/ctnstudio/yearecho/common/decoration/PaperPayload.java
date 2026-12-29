package top.ctnstudio.yearecho.common.decoration;

import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import top.ctnstudio.yearecho.YearEcho;

@EventBusSubscriber(modid = YearEcho.MOD_ID)
public record PaperPayload(BlockPos pos, int revision, Identifier dimension, long session, int action, String data) implements CustomPacketPayload {
	static final int OPEN = 0;
	static final int SAVE = 1;
	static final int CANCEL = 2;
	private static final AtomicLong NEXT = new AtomicLong();
	private static final Type<PaperPayload> TYPE = new Type<>(YearEcho.id("paper_ink"));
	public static final StreamCodec<ByteBuf, PaperPayload> CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, PaperPayload::pos, ByteBufCodecs.INT, PaperPayload::revision,
			Identifier.STREAM_CODEC, PaperPayload::dimension, ByteBufCodecs.VAR_LONG, PaperPayload::session,
			ByteBufCodecs.VAR_INT, PaperPayload::action, ByteBufCodecs.stringUtf8(Ink.MAX_DATA), PaperPayload::data,
			PaperPayload::new);

	/** 维度和起始修订在打开时固定，后续操作不得改用当前世界。 */
	public static PaperPayload open(Level level, BlockPos pos, int revision) {
		return new PaperPayload(pos.immutable(), revision, level.dimension().identifier(), NEXT.incrementAndGet(), OPEN, "");
	}

	public PaperPayload save(String ink) {
		return new PaperPayload(pos, revision, dimension, session, SAVE, ink);
	}

	public PaperPayload cancel() {
		return new PaperPayload(pos, revision, dimension, session, CANCEL, "");
	}

	public void handle(Player player) {
		PaperEdit.handle(player, this);
	}

	@SubscribeEvent
	public static void register(RegisterPayloadHandlersEvent event) {
		event.registrar("2").playToServer(TYPE, CODEC, (packet, context) ->
				packet.handle(context.player()));
	}

	@Override
	public Type<PaperPayload> type() {
		return TYPE;
	}
}
