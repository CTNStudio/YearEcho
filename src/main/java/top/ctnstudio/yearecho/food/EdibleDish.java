package top.ctnstudio.yearecho.food;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

public final class EdibleDish extends BlockItem {
	public EdibleDish(Block block, Properties properties) {
		super(block, properties);
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
		int before = user instanceof ServerPlayer eater ? eater.getFoodData().getFoodLevel() : 0;
		int portions = KitchenData.servings(stack, Meal.CIBA.nutrition);
		ItemStack left = super.finishUsingItem(stack, level, user);
		if (user instanceof ServerPlayer player) {
			Meal meal = Meal.of(this);
			if (meal == Meal.CIBA && portions < Meal.CIBA.nutrition) {
				FoodData food = player.getFoodData();
				food.setFoodLevel(Math.min(food.getFoodLevel(), before + portions));
				food.setSaturation(Math.min(food.getFoodLevel(), food.getSaturationLevel()));
			}
			MealEffects.consume(player, meal, before);
			if (meal != Meal.CIBA && !player.getAbilities().instabuild) {
				return new ItemStack(meal.empty());
			}
		}
		return left;
	}
}
