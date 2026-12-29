package top.ctnstudio.yearecho.mixin.food;

import org.spongepowered.asm.mixin.Shadow;
import net.minecraft.network.HashedStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.ctnstudio.yearecho.food.DumplingStack;

@Mixin(AbstractContainerMenu.class)
public abstract class DumplingMenuMixin {
	@Shadow
	private int quickcraftType;

	@Unique
	private int yearEcho$distributed;

	@Inject(method = "moveItemStackTo", at = @At("HEAD"), cancellable = true)
	private void yearEcho$quickMove(ItemStack stack, int start, int end, boolean reverse, CallbackInfoReturnable<Boolean> callback) {
		if (!DumplingStack.supports(stack)) return;
		AbstractContainerMenu menu = (AbstractContainerMenu) (Object) this;
		callback.setReturnValue(DumplingStack.quickMove(menu.slots, stack, start, end, reverse));
	}

	// 原版在同一次 doClick 内完成所有分配。每次进入都重新计数，不保留光标或玩家引用。
	@Inject(method = "doClick", at = @At("HEAD"))
	private void yearEcho$startClick(int index, int button, ContainerInput type, Player player, CallbackInfo callback) {
		yearEcho$distributed = 0;
	}

	// 原版先写各槽，最后仅调整光标副本数量。在同一次操作返回前同步压紧余栈。
	@Inject(method = "doClick", at = @At("RETURN"))
	private void yearEcho$finishClick(int index, int button, ContainerInput type, Player player, CallbackInfo callback) {
		if (yearEcho$distributed == 0) return;
		yearEcho$distributed = 0;
		DumplingStack.compact(((AbstractContainerMenu) (Object) this).getCarried());
	}

	@Redirect(method = "doClick", slice = @Slice(to = @At(value = "INVOKE", ordinal = 0,
			target = "Lnet/minecraft/world/inventory/Slot;setByPlayer(Lnet/minecraft/world/item/ItemStack;)V")),
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/AbstractContainerMenu;canItemQuickReplace(Lnet/minecraft/world/inventory/Slot;Lnet/minecraft/world/item/ItemStack;Z)Z"))
	private boolean yearEcho$canDistribute(Slot slot, ItemStack stack, boolean ignoreSize, int index, int button, ContainerInput type, Player player) {
		return DumplingStack.canDistribute(slot, stack, ignoreSize, quickcraftType);
	}

	@Redirect(method = "doClick", at = @At(value = "INVOKE", ordinal = 0,
			target = "Lnet/minecraft/world/inventory/Slot;setByPlayer(Lnet/minecraft/world/item/ItemStack;)V"))
	private void yearEcho$distribute(Slot slot, ItemStack planned, int index, int button, ContainerInput type, Player player) {
		ItemStack carried = ((AbstractContainerMenu) (Object) this).getCarried();
		if (!DumplingStack.supports(carried) || quickcraftType == 2) {
			slot.setByPlayer(planned);
			return;
		}

		ItemStack previous = slot.getItem();
		int added = planned.getCount() - previous.getCount();
		if (added <= 0) return;
		ItemStack placed = DumplingStack.distributed(carried, previous, yearEcho$distributed, planned.getCount());
		yearEcho$distributed += placed.getCount() - previous.getCount();
		slot.setByPlayer(placed);
	}

	@Unique
	private boolean yearEcho$sentDumpling;

	// 26 的独立光标包不推进菜单版本。同一帧稍早发出的中间值可能晚于客户端预测落地。
	@Inject(method = "synchronizeCarriedToRemote", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
			target = "Lnet/minecraft/world/inventory/ContainerSynchronizer;sendCarriedChange(Lnet/minecraft/world/inventory/AbstractContainerMenu;Lnet/minecraft/world/item/ItemStack;)V"))
	private void yearEcho$rememberCursor(CallbackInfo callback) {
		yearEcho$sentDumpling = DumplingStack.supports(((AbstractContainerMenu) (Object) this).getCarried());
	}

	@Inject(method = "setRemoteCarried", at = @At("HEAD"), cancellable = true)
	private void yearEcho$confirmEmpty(HashedStack predicted, CallbackInfo callback) {
		if (!yearEcho$sentDumpling) return;
		ItemStack actual = ((AbstractContainerMenu) (Object) this).getCarried();
		if (DumplingStack.supports(actual)) return;
		yearEcho$sentDumpling = false;
		if (actual.isEmpty() && predicted == HashedStack.EMPTY) {
			// 保留上一次非空快照，由原版 broadcastChanges 单独发送空光标。
			callback.cancel();
		}
	}
}
