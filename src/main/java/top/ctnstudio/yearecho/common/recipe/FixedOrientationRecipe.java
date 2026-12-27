package top.ctnstudio.yearecho.common.recipe;

import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import top.ctnstudio.yearecho.registry.YearEchoRecipeSerializers;

public class FixedOrientationRecipe extends ShapedRecipe {
	public FixedOrientationRecipe(ShapedRecipe recipe) {
		// 数据生成时物品组件尚未绑定，直接保留有序配方的产物模板。
		super(new CommonInfo(recipe.showNotification()), new CraftingBookInfo(recipe.category(), recipe.group()),
				recipe.pattern, ((SlotDisplay.ItemStackSlotDisplay) recipe.display().getFirst().result()).stack());
	}

	@Override
	public boolean matches(CraftingInput input, @NotNull Level level) {
		// CraftingInput 已裁掉外围空格，逐格按原方向检查即可。
		if (input.width() != getWidth() || input.height() != getHeight()) return false;

		var ingredients = getIngredients();
		for (int slot = 0; slot < input.size(); slot++) {
			if (!Ingredient.testOptionalIngredient(ingredients.get(slot), input.getItem(slot))) return false;
		}
		return true;
	}

	@Override
	public @NotNull RecipeSerializer<ShapedRecipe> getSerializer() {
		return YearEchoRecipeSerializers.FIXED_ORIENTATION.get();
	}

	public static RecipeSerializer<ShapedRecipe> createSerializer() {
		return new RecipeSerializer<>(
				ShapedRecipe.MAP_CODEC.xmap(FixedOrientationRecipe::new, recipe -> recipe),
				ShapedRecipe.STREAM_CODEC.map(FixedOrientationRecipe::new, recipe -> recipe));
	}
}
