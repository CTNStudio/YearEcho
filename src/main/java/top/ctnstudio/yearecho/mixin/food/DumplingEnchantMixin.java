package top.ctnstudio.yearecho.mixin.food;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ctnstudio.yearecho.food.DumplingStack;

/** 附魔台首格确认可接收后才选一只，保留原版缩堆及关窗返还。 */
@Mixin(EnchantmentMenu.class)
public abstract class DumplingEnchantMixin {
	@WrapOperation(method = "quickMoveStack", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/ItemStack;copyWithCount(I)Lnet/minecraft/world/item/ItemStack;"))
	private ItemStack yearecho$giveOne(ItemStack stack, int amount, Operation<ItemStack> original,
			Player player, int index) {
		if (amount == 1 && DumplingStack.mixed(stack)) {
			return DumplingStack.forDelivery(stack, player, true);
		}
		return original.call(stack, amount);
	}
}
