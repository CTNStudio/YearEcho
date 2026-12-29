package top.ctnstudio.yearecho.food;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;
import top.ctnstudio.yearecho.registry.YearEchoItems;

/** 沿用原物品外观的菜肴。份数随物品保留，展示品不参与分食。 */
public enum TableDish {
	BEIJING_PORK(8, 1, Kind.MEAT),
	PINE_CORN(5, 1, Kind.VEGETABLE),
	GINGER_COLA(3, 1, Kind.SOUP),
	LIONS_HEAD(5, 4, Kind.MEAT),
	SWEET_POTATO(5, 1, Kind.VEGETABLE),
	PICKLED_GREENS(5, 1, Kind.VEGETABLE),
	PORK_SCAPES(7, 1, Kind.MEAT),
	BRAISED_CHICKEN(9, 1, Kind.MEAT),
	CRISPY_PORK(6, 1, Kind.MEAT),
	JIANFU_PORK(8, 1, Kind.MEAT),
	ROAST_CHICKEN(8, 1, Kind.MEAT);

	private final int nutrition;
	private final int portions;
	private final Kind kind;

	TableDish(int nutrition, int portions, Kind kind) {
		this.nutrition = nutrition;
		this.portions = portions;
		this.kind = kind;
	}

	@Nullable
	public static TableDish of(Item item) {
		if (item == YearEchoItems.BEIJING_SAUCE_PORK.get()) return BEIJING_PORK;
		if (item == YearEchoItems.PINE_NUT_CORN.get()) return PINE_CORN;
		if (item == YearEchoItems.GINGER_COLA.get()) return GINGER_COLA;
		if (item == YearEchoItems.BRAISED_LIONS_HEAD.get()) return LIONS_HEAD;
		if (item == YearEchoItems.CANDIED_SWEET_POTATO.get()) return SWEET_POTATO;
		if (item == YearEchoItems.GRANDMAS_PICKLED_GREENS.get()) return PICKLED_GREENS;
		if (item == YearEchoItems.LANGFANG_PORK_GARLIC_SCAPES.get()) return PORK_SCAPES;
		if (item == YearEchoItems.BAODING_BRAISED_CHICKEN.get()) return BRAISED_CHICKEN;
		if (item == YearEchoItems.CRISPY_PORK.get()) return CRISPY_PORK;
		if (item == YearEchoItems.JIANFU_PORK.get()) return JIANFU_PORK;
		if (item == YearEchoItems.ROAST_CHICKEN.get()) return ROAST_CHICKEN;
		return null;
	}

	public Block vessel() {
		return kind == Kind.SOUP ? YearEchoBlocks.PORCELAIN_BOWL.get() : YearEchoBlocks.PORCELAIN_PLATE.get();
	}

	public ItemStack serve(ItemStack dish, ServerPlayer player) {
		player.getFoodData().eat(nutrition, 0.6F);
		switch (kind) {
			case MEAT -> MealEffects.grant(player, MobEffects.STRENGTH, 400);
			case SOUP -> MealEffects.grant(player, MobEffects.REGENERATION, 200);
			case VEGETABLE -> MealEffects.grant(player, MobEffects.SPEED, 600);
		}
		int left = KitchenData.servings(dish, portions) - 1;
		if (left <= 0) return ItemStack.EMPTY;
		ItemStack rest = dish.copyWithCount(1);
		KitchenData.portions(rest, left);
		return rest;
	}

	private enum Kind {
		MEAT, SOUP, VEGETABLE
	}
}
