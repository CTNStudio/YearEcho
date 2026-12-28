package top.ctnstudio.yearecho.food;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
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
		ItemStack left = super.finishUsingItem(stack, level, user);
		if (user instanceof ServerPlayer player) {
			Meal meal = Meal.of(this);
			MealEffects.consume(player, meal, before);
			if (meal != Meal.CIBA && !player.getAbilities().instabuild) {
				return new ItemStack(meal.empty());
			}
		}
		return left;
	}
}
