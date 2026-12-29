package top.ctnstudio.yearecho.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import top.ctnstudio.yearecho.food.DumplingStack;

/** 仅对容器拖放的选格与预览补充混馅判断，不改通用栈比较。 */
@Mixin(AbstractContainerScreen.class)
public abstract class DumplingDragMixin {
	@Shadow
	private int quickCraftingType;

	@WrapOperation(method = "shouldAddSlotToQuickCraft", require = 1, allow = 1,
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/AbstractContainerMenu;canItemQuickReplace(Lnet/minecraft/world/inventory/Slot;Lnet/minecraft/world/item/ItemStack;Z)Z"))
	private boolean yearecho$canDragToStack(Slot slot, ItemStack stack, boolean ignoreSize, Operation<Boolean> original) {
		if (original.call(slot, stack, ignoreSize)) return true;
		// 原选格入口会对接收槽调用一次 mayPlace。
		return DumplingStack.canAppend(slot, stack, ignoreSize, quickCraftingType);
	}

	@WrapOperation(method = "extractSlot", require = 1, allow = 1,
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/AbstractContainerMenu;canItemQuickReplace(Lnet/minecraft/world/inventory/Slot;Lnet/minecraft/world/item/ItemStack;Z)Z"))
	private boolean yearecho$canPreviewStack(Slot slot, ItemStack stack, boolean ignoreSize, Operation<Boolean> original) {
		if (original.call(slot, stack, ignoreSize)) return true;
		return DumplingStack.canAppend(slot, stack, ignoreSize, quickCraftingType) && slot.mayPlace(stack);
	}
}
