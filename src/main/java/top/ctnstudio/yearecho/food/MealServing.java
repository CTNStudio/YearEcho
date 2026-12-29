package top.ctnstudio.yearecho.food;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.world.block.festival.FeastBlock;

public final class MealServing {
	private MealServing() {}

	public static Item vessel(ItemStack result) {
		TableDish dish = TableDish.of(result.getItem());
		if (dish != null) return dish.vessel().asItem();
		if (result.is(YearEchoItems.LABA_PORRIDGE.get()) || result.is(YearEchoItems.LABA_GARLIC.get())) {
			return YearEchoItems.PORCELAIN_BOWL.get();
		}
		if (result.is(YearEchoItems.DUMPLING.get()) || result.is(YearEchoItems.KITCHEN_GOD_CANDY.get())) {
			return YearEchoItems.PORCELAIN_PLATE.get();
		}
		if (!(result.getItem() instanceof BlockItem item) || !(item.getBlock() instanceof FeastBlock)) return Items.AIR;
		Meal meal = Meal.of(item);
		return meal == null ? YearEchoItems.PORCELAIN_PLATE.get() : meal.empty().asItem();
	}

	public static void serve(Player player, Item dish) {
		if (!(player instanceof ServerPlayer diner)) return;
		if (dish == YearEchoItems.KITCHEN_GOD_CANDY.get()) {
			// Vanilla adds nutrition × saturation modifier × 2, capped by the new food level.
			diner.getFoodData().eat(2, 0.5F);
			return;
		}
		Meal meal = Meal.of(dish);
		if (meal != null) {
			meal.serve(player);
			return;
		}
		boolean garlic = dish == YearEchoItems.LABA_GARLIC.get();
		boolean porridge = dish == YearEchoItems.LABA_PORRIDGE.get();
		int nutrition = garlic ? 1 : porridge ? 2 : 4;
		if (dish == YearEchoItems.WHOLE_FISH.get()) {
			nutrition = 8;
		}
		if (dish == YearEchoItems.POON_CHOI.get()) {
			nutrition = 6;
		}
		diner.getFoodData().eat(nutrition, 0.6F);
		if (garlic) {
			MealEffects.grant(diner, MobEffects.SPEED, 600);
			return;
		}
		if (porridge) {
			MealEffects.grant(diner, MobEffects.REGENERATION, 200);
			return;
		}
		if (dish == YearEchoItems.WHOLE_FISH.get() || dish == YearEchoItems.POON_CHOI.get()) {
			MealEffects.grant(diner, MobEffects.STRENGTH, 400);
		}
	}

	public static void saturate(Player player) {
		FoodData food = player.getFoodData();
		food.setSaturation(Math.min(food.getFoodLevel(), food.getSaturationLevel() + 2));
	}

	public static void tea(Player player) {
		player.removeEffect(MobEffects.POISON);
		player.removeEffect(MobEffects.NAUSEA);
	}

	public static void extra(ServerPlayer player, ItemStack food) {
		if (food.is(YearEchoItems.YUANXIAO.get()) || food.is(YearEchoItems.TANGYUAN.get())) {
			saturate(player);
		}
	}
}
