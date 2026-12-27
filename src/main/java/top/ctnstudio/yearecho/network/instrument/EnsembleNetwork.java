package top.ctnstudio.yearecho.network.instrument;

import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.client.instrument.EnsembleScreen;
import top.ctnstudio.yearecho.client.instrument.EnsemblePlayback;
import top.ctnstudio.yearecho.common.item.instrument.EnsembleScoreItem;
import top.ctnstudio.yearecho.common.music.EnsembleScore;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.simple.SimpleChannel;

public final class EnsembleNetwork {
	static void register(SimpleChannel channel) {
		channel.messageBuilder(Action.class, 6, NetworkDirection.PLAY_TO_SERVER)
				.encoder((msg, buf) -> {
					buf.writeUtf(msg.action(), 16);
					buf.writeVarInt(msg.argument());
					buf.writeNbt(msg.data());
				}).decoder(buf -> new Action(buf.readUtf(16), buf.readVarInt(), ModNetwork.tag(buf)))
				.consumerMainThread((msg, ctx) -> handle(ctx.get().getSender(), msg)).add();
		channel.messageBuilder(Playback.class, 7, NetworkDirection.PLAY_TO_CLIENT)
				.encoder((msg, buf) -> buf.writeNbt(msg.data())).decoder(buf -> new Playback(ModNetwork.tag(buf)))
				.consumerMainThread((msg, ctx) -> EnsemblePlayback.receive(msg.data())).add();
		channel.messageBuilder(Status.class, 8, NetworkDirection.PLAY_TO_CLIENT)
				.encoder((msg, buf) -> buf.writeNbt(msg.data())).decoder(buf -> new Status(ModNetwork.tag(buf)))
				.consumerMainThread((msg, ctx) -> EnsembleScreen.receive(msg.data())).add();
	}

	private static void handle(ServerPlayer player, Action message) {
		if (message.action().equals("save") || message.action().equals("host")) {
			var hand = message.argument() == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
			var stack = player.getItemInHand(hand);
			if (!(stack.getItem() instanceof EnsembleScoreItem)) return;
			if (message.action().equals("save")) {
				var score = EnsembleScore.read(message.data().getCompound("score"));
				if (score != null && (hand == InteractionHand.OFF_HAND
						|| message.data().getInt("slot") == player.getInventory().selected)) {
					YearEchoDataComponents.ENSEMBLE_DATA.set(stack, score.write());
					player.getInventory().setChanged();
				}
			} else {
				EnsembleSession.host(player, EnsembleScoreItem.read(stack));
			}
			return;
		}
		if (message.action().equals("quick_start")) {
			var pos = message.data().contains("stand", net.minecraft.nbt.Tag.TAG_LONG)
					? net.minecraft.core.BlockPos.of(message.data().getLong("stand")) : null;
			EnsembleSession.quickStart(player, pos);
		} else {
			EnsembleSession.action(player, message.action(), message.argument());
		}
	}

	public record Action(String action, int argument, CompoundTag data) {}
	public record Playback(CompoundTag data) {}
	public record Status(CompoundTag data) {}
}
