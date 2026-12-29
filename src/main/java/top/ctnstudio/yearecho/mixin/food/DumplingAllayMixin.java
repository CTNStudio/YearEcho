package top.ctnstudio.yearecho.mixin.food;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ctnstudio.yearecho.food.DumplingStack;

/** 悦灵确认空手接收后选出一只，仍由原交互扣量。 */
@Mixin(Allay.class)
public abstract class DumplingAllayMixin {
	@WrapOperation(method = "mobInteract", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/ItemStack;copyWithCount(I)Lnet/minecraft/world/item/ItemStack;"))
	private ItemStack yearecho$giveOne(ItemStack stack, int amount, Operation<ItemStack> original,
			Player player, InteractionHand hand) {
		if (amount == 1 && DumplingStack.mixed(stack)) {
			return DumplingStack.forDelivery(stack, player, !player.getAbilities().instabuild);
		}
		return original.call(stack, amount);
	}
}
