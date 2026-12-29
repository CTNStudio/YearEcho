package top.ctnstudio.yearecho.mixin.food;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import top.ctnstudio.yearecho.food.DumplingTransfers;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemStackResourceHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import top.ctnstudio.yearecho.food.DumplingStack;

/** 事务已保存原堆后，只整理提取分支写回的新堆。撤销时加载器按原快照还原。 */
@Mixin(value = ItemStackResourceHandler.class, remap = false)
public abstract class DumplingResourceMixin {
	// extract 的第一次读取用于验证资源键和计算数量。快照之后的第二次读取仍操作真实整堆。
	@ModifyExpressionValue(method = {
			"getResource(I)Lnet/neoforged/neoforge/transfer/item/ItemResource;",
			"getAmountAsLong(I)J",
			"extract(ILnet/neoforged/neoforge/transfer/item/ItemResource;ILnet/neoforged/neoforge/transfer/transaction/TransactionContext;)I"
	}, require = 3, allow = 3, at = @At(value = "INVOKE", ordinal = 0,
			target = "Lnet/neoforged/neoforge/transfer/item/ItemStackResourceHandler;getStack()Lnet/minecraft/world/item/ItemStack;"))
	private ItemStack yearEcho$visibleUnit(ItemStack stack) {
		return DumplingTransfers.exposed(stack);
	}

	@ModifyArg(method = "extract", index = 0, at = @At(value = "INVOKE",
			target = "Lnet/neoforged/neoforge/transfer/item/ItemStackResourceHandler;setStack(Lnet/minecraft/world/item/ItemStack;)V"))
	private ItemStack yearEcho$extracted(ItemStack stack) {
		DumplingStack.compact(stack);
		return stack;
	}
}
