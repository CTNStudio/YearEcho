package top.ctnstudio.yearecho.mixin.container;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.ctnstudio.yearecho.server.firecracker.HopperTransfer;

/** 原版与处理器均从漏斗分出实际待投单件。只有当前输出中的源漏斗会登记。 */
@Mixin(HopperBlockEntity.class)
public abstract class HopperHandlerMixin {
	@Inject(method = "removeItem", at = @At("RETURN"))
	private void yearEcho$removed(int slot, int amount, CallbackInfoReturnable<ItemStack> result) {
		HopperTransfer.removed((HopperBlockEntity) (Object) this, slot, result.getReturnValue());
	}
}
