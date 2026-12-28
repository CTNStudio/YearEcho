package top.ctnstudio.yearecho.mixin.food;

import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ctnstudio.yearecho.food.MealBuff;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Villager.class)
public abstract class MealVillagerMixin {
	@Inject(method = "updateSpecialPrices", at = @At("TAIL"))
	private void yearEcho$discount(Player player, CallbackInfo callback) {
		if (!player.hasEffect(MealBuff.FORTUNE)) return;
		for (var offer : ((Villager)(Object)this).getOffers()) {
			offer.addToSpecialPriceDiff(-Math.max(1, (int)Math.floor(0.3 * offer.getBaseCostA().getCount())));
		}
	}
}
