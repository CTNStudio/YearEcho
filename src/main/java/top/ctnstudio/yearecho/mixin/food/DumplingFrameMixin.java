package top.ctnstudio.yearecho.mixin.food;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ctnstudio.yearecho.food.DumplingStack;

/** 普通框与荧光框共用交付点。旋转、拒收和读取存档不抽取。 */
@Mixin(ItemFrame.class)
public abstract class DumplingFrameMixin {
	@WrapOperation(method = "interact", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/decoration/ItemFrame;setItem(Lnet/minecraft/world/item/ItemStack;)V"))
	private void yearecho$giveOne(ItemFrame frame, ItemStack stack, Operation<Void> original,
			Player player, InteractionHand hand, Vec3 location) {
		ItemStack shown = stack;
		if (DumplingStack.mixed(stack)) {
			shown = DumplingStack.forDelivery(stack, player, !player.getAbilities().instabuild);
		}
		original.call(frame, shown);
	}
}
