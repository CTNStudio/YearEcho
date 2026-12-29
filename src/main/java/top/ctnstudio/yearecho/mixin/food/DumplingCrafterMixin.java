package top.ctnstudio.yearecho.mixin.food;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CrafterBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ctnstudio.yearecho.food.DumplingStack;

/** 合成器逐件送入下游窄槽时仅复制有效尾段。拒收不动来源，成功沿用原版扣量。 */
@Mixin(CrafterBlock.class)
public abstract class DumplingCrafterMixin {
	@WrapOperation(method = "dispenseItem", require = 1, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/ItemStack;copyWithCount(I)Lnet/minecraft/world/item/ItemStack;"))
	private ItemStack yearecho$offerTail(ItemStack stack, int amount, Operation<ItemStack> original) {
		return DumplingStack.mixed(stack) ? DumplingStack.tail(stack, amount) : original.call(stack, amount);
	}

	@WrapOperation(method = "dispenseItem", require = 1, allow = 1, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"))
	private void yearecho$dispensed(ItemStack stack, int amount, Operation<Void> original) {
		original.call(stack, amount);
		DumplingStack.compact(stack);
	}
}
