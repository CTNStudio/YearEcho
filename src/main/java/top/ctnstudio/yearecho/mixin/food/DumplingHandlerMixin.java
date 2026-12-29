package top.ctnstudio.yearecho.mixin.food;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.VanillaInventoryCodeHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ctnstudio.yearecho.food.DumplingStack;
import top.ctnstudio.yearecho.food.DumplingTransfers;

/** 保留原逐槽循环、事务、准入和拒收回滚。只扩展已提取单只的混堆合并。 */
@Mixin(value = VanillaInventoryCodeHooks.class, remap = false)
public abstract class DumplingHandlerMixin {
	// 非标准处理器若仍提供整份混堆键，不能把整堆当一只交付；继续检查后面的槽。
	@WrapOperation(method = "extractHook", at = @At(value = "INVOKE",
			target = "Lnet/neoforged/neoforge/transfer/item/ItemResource;isEmpty()Z"))
	private static boolean yearEcho$skipUnsafe(ItemResource resource, Operation<Boolean> original) {
		return original.call(resource) || DumplingStack.mixed(resource.toStack());
	}

	@WrapOperation(method = "extractHook", at = @At(value = "INVOKE",
			target = "Lnet/neoforged/neoforge/transfer/item/ItemResource;matches(Lnet/minecraft/world/item/ItemStack;)Z"))
	private static boolean yearEcho$accepted(ItemResource resource, ItemStack target, Operation<Boolean> original,
			@Local(ordinal = 0) ItemStack unit) {
		return original.call(resource, target) || DumplingStack.compatible(unit, target);
	}

	@WrapOperation(method = "extractHook", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/ItemStack;grow(I)V"))
	private static void yearEcho$append(ItemStack target, int amount, Operation<Void> original,
			@Local(ordinal = 0) ItemStack unit) {
		if (amount == 1 && DumplingTransfers.append(unit, target)) return;

		original.call(target, amount);
	}
}
