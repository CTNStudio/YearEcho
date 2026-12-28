package top.ctnstudio.yearecho.common.recipe;

import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.registry.YearEchoRecipeSerializers;
import top.ctnstudio.yearecho.world.item.firecracker.SparklerItem;

public class SparklerDyeRecipe extends ShapelessRecipe {
	public SparklerDyeRecipe(ResourceLocation id, CraftingBookCategory category) {
		this(id, category, DyeColor.byName(id.getPath().substring("firework_sparkler_".length()), null));
	}

	private SparklerDyeRecipe(ResourceLocation id, CraftingBookCategory category, DyeColor color) {
		super(id, "", category, new ItemStack(YearEchoItems.SPARKLERS.get(color).get()),
				NonNullList.of(Ingredient.EMPTY, Ingredient.of(YearEchoItems.FIREWORK_SPARKLER.get()), Ingredient.of(DyeItem.byColor(color))));
	}

	@Override
	public boolean matches(CraftingContainer input, Level level) {
		if (!super.matches(input, level)) return false;
		for (int i = 0; i < input.getContainerSize(); i++) {
			var stack = input.getItem(i);
			if (stack.is(YearEchoItems.FIREWORK_SPARKLER.get())) {
				return !SparklerItem.isLit(stack) && !YearEchoDataComponents.SPARKLER_REMAINING.has(stack);
			}
		}
		return false;
	}

	@Override
	public RecipeSerializer<?> getSerializer() {
		return YearEchoRecipeSerializers.SPARKLER_DYE.get();
	}
}
