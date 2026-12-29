package top.ctnstudio.yearecho.food;

import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;
import top.ctnstudio.yearecho.registry.YearEchoItems;

public enum Meal {
	SPRING_ROLL(4, () -> YearEchoBlocks.PORCELAIN_PLATE.get()),
	RICE_CAKE(5, () -> YearEchoBlocks.PORCELAIN_PLATE.get()),
	DUMPLING(2, () -> YearEchoBlocks.PORCELAIN_PLATE.get()),
	CIBA(8, () -> Blocks.AIR),
	TANGYUAN(4, () -> YearEchoBlocks.PORCELAIN_BOWL.get()),
	PULUO(17, () -> YearEchoBlocks.PORCELAIN_BOWL.get()),
	PITIER_MANGDA(3, () -> YearEchoBlocks.FOOD_STEAMER.get()),
	GEXI(15, () -> YearEchoBlocks.PORCELAIN_BOWL.get()),
	LANMAN(14, () -> YearEchoBlocks.PORCELAIN_BOWL.get()),
	QUQU_ER(5, () -> YearEchoBlocks.FOOD_BASKET.get()),
	YOUXIANG(6, () -> YearEchoBlocks.FOOD_BASKET.get()),
	SANZI(3, () -> YearEchoBlocks.FOOD_BASKET.get()),
	BABAO_TEA(2, () -> YearEchoBlocks.TEA_POT.get()),
	XUEGUAN_SOUP(8, () -> YearEchoBlocks.PORCELAIN_BOWL.get()),
	CHILI_BONE(10, () -> YearEchoBlocks.FOOD_CROCK.get()),
	GUIFENG_SOUP(7, () -> YearEchoBlocks.PORCELAIN_BOWL.get()),
	MIANCAI_BA(8, () -> Blocks.AIR),
	CHONG_TEA(0, () -> YearEchoBlocks.TEA_POT.get()),
	WANHUA_TEA(2, () -> YearEchoBlocks.TEA_POT.get()),
	MASHED_FISH(12, () -> YearEchoBlocks.PORCELAIN_PLATE.get()),
	SOUR_FISH(13, () -> YearEchoBlocks.PORCELAIN_PLATE.get()),
	STICKY_BEAN_BUN(2, () -> YearEchoBlocks.FOOD_STEAMER.get()),
	MAN_MEAT(11, () -> YearEchoBlocks.FOOD_POT.get()),
	AIJIGE_BO(4, () -> YearEchoBlocks.PORCELAIN_PLATE.get());

	public final int nutrition;
	private final Supplier<Block> container;

	Meal(int nutrition, Supplier<Block> container) {
		this.nutrition = nutrition;
		this.container = container;
	}

	public Block empty() {
		return container.get();
	}

	public static Meal of(Item item) {
		var key = BuiltInRegistries.ITEM.getKey(item);
		if (!YearEcho.MOD_ID.equals(key.getNamespace())) return null;
		return switch (key.getPath()) {
			case "spring_roll", "spring_roll_plate" -> SPRING_ROLL;
			case "rice_cake", "fried_rice_cake", "rice_cake_with_sauce", "fried_rice_cake_with_sauce" -> RICE_CAKE;
			case "dumpling", "dumpling_plate", "dumplings" -> DUMPLING;
			case "ciba" -> CIBA;
			case "tangyuan", "large_tangyuan_bowl", "tangyuan_bowl" -> TANGYUAN;
			case "puluo" -> PULUO;
			case "pitier_mangda", "pitier_mangda_set" -> PITIER_MANGDA;
			case "gexi" -> GEXI;
			case "lanman" -> LANMAN;
			case "ququ_er", "ququ_er_set" -> QUQU_ER;
			case "youxiang", "youxiang_set" -> YOUXIANG;
			case "sanzi", "sanzi_set" -> SANZI;
			case "babao_tea", "babao_tea_set" -> BABAO_TEA;
			case "xueguan_soup" -> XUEGUAN_SOUP;
			case "chili_bone", "chili_bone_set" -> CHILI_BONE;
			case "guifeng_soup" -> GUIFENG_SOUP;
			case "miancai_ba" -> MIANCAI_BA;
			case "chong_tea", "chong_tea_set" -> CHONG_TEA;
			case "wanhua_tea", "wanhua_tea_set" -> WANHUA_TEA;
			case "mashed_fish" -> MASHED_FISH;
			case "sour_fish" -> SOUR_FISH;
			case "sticky_bean_bun", "sticky_bean_bun_set" -> STICKY_BEAN_BUN;
			case "man_meat", "man_meat_set" -> MAN_MEAT;
			case "aijige_bo", "aijige_bo_set" -> AIJIGE_BO;
			default -> null;
		};
	}

	public void serve(Player player) {
		if (!(player instanceof ServerPlayer diner)) return;
		if (this == DUMPLING || this == TANGYUAN) {
			var item = this == DUMPLING ? YearEchoItems.DUMPLING.get() : YearEchoItems.TANGYUAN.get();
			new ItemStack(item).finishUsingItem(player.level(), player);
			return;
		}
		int before = player.getFoodData().getFoodLevel();
		player.getFoodData().eat(this == CIBA ? 1 : nutrition, 0.6F);
		MealEffects.consume(diner, this, before);
	}
}
