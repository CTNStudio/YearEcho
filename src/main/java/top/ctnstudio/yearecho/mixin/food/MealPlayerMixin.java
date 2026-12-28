package top.ctnstudio.yearecho.mixin.food;

import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ctnstudio.yearecho.food.MealBuff;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class MealPlayerMixin {
	@Inject(method = "canEat", at = @At("HEAD"), cancellable = true)
	private void yearEcho$appetite(boolean always, CallbackInfoReturnable<Boolean> result) {
		if (((Player)(Object)this).hasEffect(MealBuff.CHILI.get())) {
			result.setReturnValue(true);
		}
	}

	@Inject(method = "eat", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/player/Player;awardStat(Lnet/minecraft/stats/Stat;)V"))
	private void yearEcho$spring(Level level, ItemStack stack, CallbackInfoReturnable<ItemStack> result) {
		if ((Object)this instanceof ServerPlayer player) {
			top.ctnstudio.yearecho.food.MealEffects.afterFood(player, stack);
		}
	}
}
