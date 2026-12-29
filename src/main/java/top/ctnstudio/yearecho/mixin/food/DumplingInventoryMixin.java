package top.ctnstudio.yearecho.mixin.food;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.ctnstudio.yearecho.food.DumplingStack;

@Mixin(Inventory.class)
public abstract class DumplingInventoryMixin {
	@Inject(method = "hasRemainingSpaceForItem", at = @At("HEAD"), cancellable = true)
	private void yearEcho$space(ItemStack target, ItemStack source, CallbackInfoReturnable<Boolean> callback) {
		if (!DumplingStack.compatible(source, target)) return;
		Inventory inventory = (Inventory) (Object) this;
		callback.setReturnValue(!target.isEmpty() && target.isStackable() && target.getCount() < inventory.getMaxStackSize(target));
	}

	@Inject(method = "addResource(ILnet/minecraft/world/item/ItemStack;)I", at = @At("HEAD"), cancellable = true)
	private void yearEcho$pickup(int index, ItemStack source, CallbackInfoReturnable<Integer> callback) {
		if (!DumplingStack.supports(source)) return;
		Inventory inventory = (Inventory) (Object) this;
		ItemStack target = inventory.getItem(index);
		if (target.isEmpty()) {
			if (!DumplingStack.mixed(source)) return;
			// 先按原堆计算容量，避免零数量副本按空物品上限分次增长并重复取前缀。
			ItemStack initial = DumplingStack.tail(source, inventory.getMaxStackSize(source));
			if (!initial.isEmpty()) {
				inventory.setItem(index, initial);
				initial.setPopTime(5);
			}
			callback.setReturnValue(DumplingStack.keepPrefix(source, source.getCount() - initial.getCount()));
			return;
		}
		if (!target.isStackable() || !DumplingStack.compatible(source, target)) {
			callback.setReturnValue(source.getCount());
			return;
		}
		// 原版调用方按返回的余量修改来源，不能在这里再扣一次。
		ItemStack remaining = source.copy();
		if (DumplingStack.move(remaining, target, inventory.getMaxStackSize(target), remaining.getCount()) > 0) {
			target.setPopTime(5);
		}
		callback.setReturnValue(DumplingStack.keepPrefix(source, remaining.getCount()));
	}
}
