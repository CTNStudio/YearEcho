package top.ctnstudio.yearecho.mixin.food;

import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import top.ctnstudio.yearecho.food.DumplingStack;

@Mixin(ItemStack.class)
public abstract class DumplingSplitMixin {
	@WrapOperation(method = "split", require = 1, allow = 1, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/ItemStack;copyWithCount(I)Lnet/minecraft/world/item/ItemStack;"))
	private ItemStack yearEcho$splitDumplings(ItemStack source, int amount, Operation<ItemStack> original) {
		if (amount > 0 && DumplingStack.mixed(source)) return DumplingStack.tail(source, amount);
		return original.call(source, amount);
	}

	// 临时 shrink 后可原量回滚，不在通用数量变化时改写记录。
	@Inject(method = "split", at = @At("RETURN"))
	private void yearEcho$trimSplit(int amount, CallbackInfoReturnable<ItemStack> callback) {
		if (amount > 0 && !callback.getReturnValue().isEmpty()) {
			DumplingStack.compact((ItemStack) (Object) this);
		}
	}
}
