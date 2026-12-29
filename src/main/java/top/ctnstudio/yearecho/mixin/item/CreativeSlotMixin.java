package top.ctnstudio.yearecho.mixin.item;

import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.ctnstudio.yearecho.common.gameplay.festival.PrivateItems;

/** 服务端线程完成权限和物品检查后，在写槽及负槽丢弃前拦截没有权威来源的私有数据。 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class CreativeSlotMixin {
	@Inject(method = "handleSetCreativeModeSlot", cancellable = true, require = 2, allow = 2, at = {
			@At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/Slot;setByPlayer(Lnet/minecraft/world/item/ItemStack;)V"),
			@At(value = "INVOKE", target = "Lnet/minecraft/util/TickThrottler;increment()V")
	})
	private void yearEcho$guardPrivateItem(ServerboundSetCreativeModeSlotPacket packet, CallbackInfo callback) {
		ServerPlayer player = ((ServerGamePacketListenerImpl) (Object) this).player;
		int slot = packet.slotNum();
		boolean replacesPrivate = slot >= 1 && slot <= 45
				&& PrivateItems.protectedStack(player, player.inventoryMenu.getSlot(slot).getItem());
		if (!replacesPrivate && !PrivateItems.protectedStack(player, packet.itemStack())) return;
		player.containerMenu.sendAllDataToRemote();
		callback.cancel();
	}
}
