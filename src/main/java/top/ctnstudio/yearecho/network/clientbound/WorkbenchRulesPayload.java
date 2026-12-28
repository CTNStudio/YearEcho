package top.ctnstudio.yearecho.network.clientbound;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadHandler;
import top.ctnstudio.yearecho.YearEcho;

public record WorkbenchRulesPayload(String data) implements CustomPacketPayload {
	private static final Type<WorkbenchRulesPayload> TYPE = new Type<>(YearEcho.id("workbench_rules"));
	private static final StreamCodec<ByteBuf, WorkbenchRulesPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.stringUtf8(16384), WorkbenchRulesPayload::data, WorkbenchRulesPayload::new);

	public static void register(RegisterPayloadHandlersEvent event, IPayloadHandler<WorkbenchRulesPayload> handler) {
		event.registrar("1").playToClient(TYPE, CODEC, handler);
	}

	@Override
	public Type<WorkbenchRulesPayload> type() {
		return TYPE;
	}
}
