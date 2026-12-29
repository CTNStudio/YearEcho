package top.ctnstudio.yearecho.common.recipe;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.registry.YearEchoRecipeSerializers;

public final class VinegarRecipe extends CustomRecipe {
	@Override
	public boolean matches(CraftingInput input, Level level) {
		boolean wheat = false;
		boolean water = false;
		for (int i = 0; i < input.size(); i++) {
			ItemStack stack = input.getItem(i);
			if (stack.isEmpty()) continue;
			if (!wheat && stack.is(Items.WHEAT)) {
				wheat = true;
				continue;
			}
			if (water || !isWater(stack)) return false;
			water = true;
		}
		return wheat && water;
	}

	private static boolean isWater(ItemStack stack) {
		return stack.is(Items.POTION) && stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.WATER);
	}

	@Override
	public ItemStack assemble(CraftingInput input) {
		return new ItemStack(YearEchoItems.VINEGAR.get());
	}

	@Override
	public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
		return NonNullList.withSize(input.size(), ItemStack.EMPTY);
	}

	@Override
	public RecipeSerializer<? extends CustomRecipe> getSerializer() {
		return YearEchoRecipeSerializers.VINEGAR.get();
	}
}
