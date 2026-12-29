package top.ctnstudio.yearecho.network.serverbound;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.world.menu.DecorationDialogMenu;

public final class WriteRiddlePayload implements CustomPacketPayload {
	private static final Type<WriteRiddlePayload> TYPE = new Type<>(YearEcho.id("write_riddle"));
	private static final StreamCodec<ByteBuf, WriteRiddlePayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.INT, packet -> packet.menuId,
			ByteBufCodecs.stringUtf8(256), packet -> packet.draft, WriteRiddlePayload::new);
	private final int menuId;
	private final String draft;

	public WriteRiddlePayload(int menuId, String draft) {
		this.menuId = menuId;
		this.draft = draft;
	}

	public static void register(RegisterPayloadHandlersEvent event) {
		event.registrar("1").playToServer(TYPE, CODEC, (packet, context) ->
			DecorationDialogMenu.submit(context.player(), packet.menuId, packet.draft));
	}

	@Override
	public Type<WriteRiddlePayload> type() {
		return TYPE;
	}
}
