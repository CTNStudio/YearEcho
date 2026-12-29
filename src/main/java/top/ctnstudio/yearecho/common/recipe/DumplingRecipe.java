package top.ctnstudio.yearecho.common.recipe;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import top.ctnstudio.yearecho.food.DumplingStack;
import top.ctnstudio.yearecho.food.KitchenData;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.registry.YearEchoRecipeSerializers;

public final class DumplingRecipe extends CustomRecipe {
	@Override
	public boolean matches(CraftingInput input, Level level) {
		int count = 0;
		boolean wheat = false;
		for (int slot = 0; slot < input.size(); slot++) {
			ItemStack ingredient = input.getItem(slot);
			if (ingredient.isEmpty()) continue;
			if (!wheat && ingredient.is(Items.WHEAT)) {
				wheat = true;
			} else {
				count++;
			}
		}
		if (!wheat || count < 1 || count > 3) return false;
		return available(input, level);
	}

	private boolean available(CraftingInput input, Level level) {
		if (!(level instanceof ServerLevel server)) return false;
		return server.recipeAccess().recipeMap().byType(RecipeType.CRAFTING).stream()
				.map(entry -> entry.value())
				.noneMatch(recipe -> !(recipe instanceof DumplingRecipe) && recipe.matches(input, level));
	}

	@Override
	public ItemStack assemble(CraftingInput input) {
		List<ItemStack> fillings = new ArrayList<ItemStack>();
		boolean wrapped = false;
		for (int i = 0; i < input.size(); i++) {
			ItemStack item = input.getItem(i);
			if (item.isEmpty()) continue;
			if (!wrapped && item.is(Items.WHEAT)) {
				wrapped = true;
			} else {
				fillings.add(DumplingStack.supports(item) ? DumplingStack.tail(item, 1) : item.copyWithCount(1));
			}
		}
		if (!wrapped || fillings.isEmpty() || fillings.size() > 3) return ItemStack.EMPTY;
		ItemStack raw = new ItemStack(YearEchoItems.RAW_DUMPLING.get());
		KitchenData.pack(raw, fillings);
		return raw;
	}

	@Override
	public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
		return NonNullList.withSize(input.size(), ItemStack.EMPTY);
	}

	@Override
	public RecipeSerializer<? extends CustomRecipe> getSerializer() {
		return YearEchoRecipeSerializers.RAW_DUMPLING.get();
	}
}
