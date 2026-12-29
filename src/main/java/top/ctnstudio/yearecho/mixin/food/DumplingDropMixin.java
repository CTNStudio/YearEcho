package top.ctnstudio.yearecho.mixin.food;

import net.minecraft.network.syncher.EntityDataAccessor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.ctnstudio.yearecho.food.DumplingStack;

@Mixin(ItemEntity.class)
public abstract class DumplingDropMixin {
	@Shadow @Final private static EntityDataAccessor<ItemStack> DATA_ITEM;

	@Inject(method = "areMergable", at = @At("HEAD"), cancellable = true)
	private static void yearEcho$canCombine(ItemStack to, ItemStack from, CallbackInfoReturnable<Boolean> callback) {
		if (DumplingStack.compatible(from, to)) {
			callback.setReturnValue(from.getCount() + to.getCount() <= from.getMaxStackSize());
		}
	}

	@Inject(method = "merge(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;I)Lnet/minecraft/world/item/ItemStack;",
			at = @At("HEAD"), cancellable = true)
	private static void yearEcho$combine(ItemStack to, ItemStack from, int limit, CallbackInfoReturnable<ItemStack> callback) {
		if (!DumplingStack.compatible(from, to)) return;
		ItemStack merged = to.copy();
		DumplingStack.move(from, merged, limit, from.getCount());
		callback.setReturnValue(merged);
	}

	// Inventory.add 在最后一次满槽重试时可能返回 false。让原版按实际差额发送一次拾取通知。
	@Redirect(method = "playerTouch", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/player/Inventory;add(Lnet/minecraft/world/item/ItemStack;)Z"))
	private boolean yearEcho$pickup(Inventory inventory, ItemStack dropped) {
		if (!DumplingStack.supports(dropped)) return inventory.add(dropped);
		int before = dropped.getCount();
		boolean accepted = inventory.add(dropped);
		if (dropped.isEmpty() || dropped.getCount() >= before) return accepted;
		// Post 事件和后续统计依赖同一个可变余栈；强制标脏，不把实体改为另一份副本。
		((ItemEntity) (Object) this).getEntityData().set(DATA_ITEM, dropped, true);
		return true;
	}
}
