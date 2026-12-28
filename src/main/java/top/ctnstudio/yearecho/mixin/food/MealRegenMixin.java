package top.ctnstudio.yearecho.mixin.food;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ctnstudio.yearecho.food.MealBuff;

@Mixin(FoodData.class)
public abstract class MealRegenMixin {
	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;heal(F)V"))
	private void yearEcho$naturalHealing(Player player, float amount, Operation<Void> original) {
		original.call(player, player.hasEffect(MealBuff.BLOOD) ? amount * 2 : amount);
	}
}
