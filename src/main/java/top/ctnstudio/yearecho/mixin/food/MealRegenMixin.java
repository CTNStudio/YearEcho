package top.ctnstudio.yearecho.mixin.food;

import net.minecraft.world.food.FoodData;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ctnstudio.yearecho.food.MealBuff;

@Mixin(FoodData.class)
public abstract class MealRegenMixin {
	@Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;heal(F)V"))
	private void yearEcho$naturalHealing(Player player, float amount) {
		player.heal(player.hasEffect(MealBuff.BLOOD.get()) ? amount * 2 : amount);
	}
}
