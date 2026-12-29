package top.ctnstudio.yearecho.mixin.food;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DecoratedPotBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ctnstudio.yearecho.food.DumplingStack;

/** 只在陶罐通过原版容量检查后选取。非空罐在同次交互内完成合并，避免 grow 复制罐中旧馅。 */
@Mixin(DecoratedPotBlock.class)
public abstract class DumplingPotMixin {
	@WrapOperation(method = "useItemOn", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/ItemStack;isSameItemSameComponents(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"))
	private boolean yearecho$matchPot(ItemStack stored, ItemStack held, Operation<Boolean> original,
			@Share("dumplingPot") LocalRef<ItemStack> target) {
		if (!DumplingStack.compatible(held, stored)) return original.call(stored, held);
		target.set(stored);
		return true;
	}

	@WrapOperation(method = "useItemOn", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/ItemStack;consumeAndReturn(ILnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;"))
	private ItemStack yearecho$fillPot(ItemStack stack, int amount, LivingEntity owner, Operation<ItemStack> original,
			@Share("dumplingPot") LocalRef<ItemStack> target) {
		if (!(owner instanceof Player player) || amount != 1 || !DumplingStack.supports(stack)) {
			return original.call(stack, amount, owner);
		}
		ItemStack source = player.getAbilities().instabuild ? stack.copy() : stack;
		ItemStack stored = target.get();
		if (stored == null) return DumplingStack.take(source, player);
		ItemStack single = DumplingStack.select(source, player);
		DumplingStack.move(source, stored, stored.getMaxStackSize(), 1);
		return single;
	}

	@WrapOperation(method = "useItemOn", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/ItemStack;grow(I)V"))
	private void yearecho$growPot(ItemStack stored, int amount, Operation<Void> original,
			@Share("dumplingPot") LocalRef<ItemStack> target) {
		if (stored != target.get()) {
			original.call(stored, amount);
		}
	}
}
