package top.ctnstudio.yearecho.mixin.food;

import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.ctnstudio.yearecho.food.DumplingStack;

@Mixin(HopperBlockEntity.class)
public abstract class DumplingHopperMixin {
	@Shadow
	private static boolean canPlaceItemInContainer(Container container, ItemStack stack, int slot, @Nullable Direction direction) {
		throw new AssertionError();
	}

	@Inject(method = "tryMoveInItem", at = @At("HEAD"), cancellable = true)
	private static void yearEcho$insert(@Nullable Container source, Container destination, ItemStack stack,
			int slot, @Nullable Direction direction, CallbackInfoReturnable<ItemStack> callback) {
		if (!DumplingStack.supports(stack)) return;
		ItemStack target = destination.getItem(slot);
		if (!DumplingStack.compatible(stack, target) || !canPlaceItemInContainer(destination, stack, slot, direction)) return;
		if (DumplingStack.move(stack, target, destination.getMaxStackSize(target), stack.getCount()) > 0) {
			destination.setChanged();
		}
		callback.setReturnValue(stack);
	}

	// 原版两处拒收仅恢复数量。拆单已裁掉尾部记录，必须把该次退回的一只也放回。
	@WrapOperation(method = {"ejectItems", "tryTakeInItemFromSlot"}, require = 2,
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;setCount(I)V"))
	private static void yearEcho$restore(ItemStack source, int count, Operation<Void> original,
			@Local(ordinal = 1) ItemStack rejected) {
		original.call(source, count);
		if (count > 1 && DumplingStack.mixed(source) && rejected.getCount() == 1 && rejected.is(source.getItem())) {
			DumplingStack.restoreLast(source, rejected);
		}
	}
}
