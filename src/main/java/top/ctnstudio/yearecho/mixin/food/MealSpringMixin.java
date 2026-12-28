package top.ctnstudio.yearecho.mixin.food;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.food.FoodProperties;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ctnstudio.yearecho.food.MealBuff;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FoodProperties.class)
public abstract class MealSpringMixin {
	@Inject(method = "onConsume", at = @At("HEAD"))
	private void yearEcho$spring(Level level, LivingEntity user, ItemStack stack,
			net.minecraft.world.item.component.Consumable consumable, CallbackInfo result) {
		if (!(user instanceof ServerPlayer player) || !player.hasEffect(MealBuff.SPRING)
				|| stack.is(YearEchoItems.SPRING_ROLL.get())) return;
		if (stack.is(net.neoforged.neoforge.common.Tags.Items.FOODS_VEGETABLE)
				|| stack.is(Items.CARROT) || stack.is(Items.POTATO) || stack.is(Items.BEETROOT)
				|| stack.is(Items.BAKED_POTATO) || stack.is(YearEchoItems.LABA_GARLIC.get())) {
			if (player.removeEffect(MealBuff.SPRING)) {
				player.getFoodData().eat(2, 0);
			}
		}
	}
}
