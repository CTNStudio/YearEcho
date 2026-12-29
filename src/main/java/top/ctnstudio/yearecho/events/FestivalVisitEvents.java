package top.ctnstudio.yearecho.events;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionResult;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.world.item.festival.RedEnvelopeItem;

public final class FestivalVisitEvents {
	public static void visit(PlayerInteractEvent.EntityInteract event) {
		if (!(event.getTarget() instanceof Player target) || target == event.getEntity() || target.isSpectator()
				|| event.getEntity().isSpectator() || !event.getItemStack().is(YearEchoItems.RED_ENVELOPE.get())
				|| !RedEnvelopeItem.sealed(event.getItemStack())) return;

		event.setCancellationResult(InteractionResult.SUCCESS);
		event.setCanceled(true);
		if (event.getEntity() instanceof ServerPlayer sender && target instanceof ServerPlayer recipient) {
			RedEnvelopeItem.offer(sender, recipient, event.getHand());
		}
	}
}
