package top.ctnstudio.yearecho.mixin.container;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.ctnstudio.yearecho.server.firecracker.FirecrackerScheduler;
import top.ctnstudio.yearecho.server.firecracker.HopperTransfer;

@Mixin(HopperBlockEntity.class)
public abstract class FirecrackerHopperMixin {
	@WrapMethod(method = "ejectItems")
	private static boolean yearEcho$eject(Level level, BlockPos pos, HopperBlockEntity hopper, Operation<Boolean> original) {
		if (!(level instanceof ServerLevel server)) return original.call(level, pos, hopper);

		return HopperTransfer.eject(server, hopper, () -> original.call(level, pos, hopper));
	}

	@Inject(method = "setItem(ILnet/minecraft/world/item/ItemStack;)V", at = @At("RETURN"))
	private void yearEcho$trackSlotChange(int slot, ItemStack stack, CallbackInfo callback) {
		HopperBlockEntity hopper = (HopperBlockEntity) (Object) this;
		if (hopper.getLevel() instanceof ServerLevel level && level.getServer().isSameThread()) {
			FirecrackerScheduler.containerChanged(level, hopper.getBlockPos(), hopper);
		}
	}
}
