package top.ctnstudio.yearecho.network.serverbound;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import top.ctnstudio.yearecho.YearEcho;

public record RocketChairInputPayload(float lookYaw, float lookPitch, boolean ignite, boolean dismountPressed, int chairId) implements CustomPacketPayload {
	private static final Type<RocketChairInputPayload> TYPE = new Type<>(YearEcho.id("rocket_chair_input"));
	private static final StreamCodec<ByteBuf, RocketChairInputPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.FLOAT, RocketChairInputPayload::lookYaw, ByteBufCodecs.FLOAT, RocketChairInputPayload::lookPitch,
			ByteBufCodecs.BOOL, RocketChairInputPayload::ignite, ByteBufCodecs.BOOL, RocketChairInputPayload::dismountPressed,
			ByteBufCodecs.VAR_INT, RocketChairInputPayload::chairId,
			RocketChairInputPayload::new);

	// Local simulation can drive the entity directly. Unbound input is never valid on the server.
	public RocketChairInputPayload(float lookYaw, float lookPitch, boolean ignite, boolean dismountPressed) {
		this(lookYaw, lookPitch, ignite, dismountPressed, -1);
	}

	public static void register(RegisterPayloadHandlersEvent event) {
		event.registrar("2").playToServer(TYPE, CODEC, (packet, context) ->
			ServerActions.drive(context.player(), packet));
	}

	@Override
	public Type<RocketChairInputPayload> type() {
		return TYPE;
	}
}
