package top.ctnstudio.yearecho.common.firework;

import top.ctnstudio.yearecho.api.firework.FireworkProgram;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import top.ctnstudio.yearecho.YearEcho;

@EventBusSubscriber(modid = YearEcho.MOD_ID)
public record ShowPayload(int menuId, int revision, boolean quick, String data) implements CustomPacketPayload {
	private static final Type<ShowPayload> TYPE = new Type<>(YearEcho.id("workbench_claim"));
	private static final StreamCodec<ByteBuf, ShowPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.INT, ShowPayload::menuId, ByteBufCodecs.INT, ShowPayload::revision,
			ByteBufCodecs.BOOL, ShowPayload::quick,
			ByteBufCodecs.stringUtf8(FireworkProgram.MAX_LENGTH), ShowPayload::data, ShowPayload::new);

	@SubscribeEvent
	public static void register(RegisterPayloadHandlersEvent event) {
		event.registrar("1").playToServer(TYPE, CODEC, (packet, context) ->
				ShowEditing.save(context.player(), packet));
	}

	@Override
	public Type<ShowPayload> type() {
		return TYPE;
	}
}
