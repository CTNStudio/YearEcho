package top.ctnstudio.yearecho.world.item.festival;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.level.Level;
import top.ctnstudio.yearecho.food.DumplingStack;
import top.ctnstudio.yearecho.food.Dumplings;
import top.ctnstudio.yearecho.food.Meal;
import top.ctnstudio.yearecho.food.MealEffects;
import top.ctnstudio.yearecho.food.MealServing;
import top.ctnstudio.yearecho.food.TableDish;
import top.ctnstudio.yearecho.registry.YearEchoItems;

public class ReunionFoodItem extends Item {
	public ReunionFoodItem(Properties properties) {
		super(properties);
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
		TableDish dish = TableDish.of(this);
		if (dish != null && user instanceof ServerPlayer diner) {
			ItemStack rest = dish.serve(stack, diner);
			if (rest.isEmpty()) {
				rest = new ItemStack(dish.vessel());
			}
			return ItemUtils.createFilledResult(stack, diner, rest);
		}
		ItemStack single = this == YearEchoItems.DUMPLING.get() && user instanceof ServerPlayer eater
				? DumplingStack.select(stack, eater) : stack.copyWithCount(1);
		int before = user instanceof Player eater ? eater.getFoodData().getFoodLevel() : 0;
		int originalCount = stack.getCount();
		ItemStack remaining = super.finishUsingItem(stack, level, user);
		if (remaining == stack && remaining.getCount() < originalCount) {
			DumplingStack.compact(remaining);
		}
		if (user instanceof ServerPlayer player) {
			if (this == YearEchoItems.DUMPLING.get()) {
				Dumplings.eat(player, single);
			}
			Meal meal = Meal.of(this);
			MealEffects.consume(player, meal, before);
			MealServing.extra(player, single);
			if ((meal == Meal.WANHUA_TEA || meal == Meal.BABAO_TEA || meal == Meal.CHONG_TEA)
					&& !player.getAbilities().instabuild) {
				ItemStack bowl = new ItemStack(YearEchoItems.PORCELAIN_BOWL.get());
				if (remaining.isEmpty()) return bowl;
				player.getInventory().placeItemBackInInventory(bowl);
			}
		}
		return remaining;
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity user) {
		return this == YearEchoItems.DUMPLING.get() || this == YearEchoItems.STICKY_BEAN_BUN.get()
				? MealEffects.FAST : super.getUseDuration(stack, user);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (this != YearEchoItems.STICKY_BEAN_BUN.get()) return super.use(level, player, hand);
		if (player instanceof ServerPlayer diner) {
			MealEffects.startBun(diner, player.getItemInHand(hand));
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean overrideStackedOnOther(ItemStack stack, Slot slot, ClickAction action, Player player) {
		return DumplingStack.click(stack, slot, action, player) || super.overrideStackedOnOther(stack, slot, action, player);
	}
}
