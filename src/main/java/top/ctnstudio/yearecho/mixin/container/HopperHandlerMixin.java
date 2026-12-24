package top.ctnstudio.yearecho.mixin.container;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ctnstudio.yearecho.server.firecracker.PyroProgress;
import com.llamalad7.mixinextras.sugar.Local;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.VanillaInventoryCodeHooks;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(VanillaInventoryCodeHooks.class)
public abstract class HopperHandlerMixin {
	@Inject(method = "insertHook", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
			target = "Lnet/neoforged/neoforge/transfer/transaction/Transaction;commit()V"))
	private static void yearEcho$trackInsert(HopperBlockEntity hopper, ResourceHandler<ItemResource> handler,
			CallbackInfoReturnable<Boolean> result, @Local(name = "insertStack") ItemStack inserted) {
		if (hopper.getLevel() instanceof ServerLevel level) {
			PyroProgress.containerRoute(level, inserted);
		}
	}
}
