package top.ctnstudio.yearecho.mixin.food;

import net.minecraft.world.food.FoodData;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ctnstudio.yearecho.food.MealBuff;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(FoodData.class)
public abstract class MealRegenMixin {
	@ModifyArgs(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;heal(F)V"))
	private void yearEcho$naturalHealing(Args args, ServerPlayer player) {
		if (player.hasEffect(MealBuff.BLOOD)) {
			args.set(0, (float)args.get(0) * 2);
		}
	}
}
