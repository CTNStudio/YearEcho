package top.ctnstudio.yearecho.common.recipe;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import top.ctnstudio.yearecho.common.firework.ShowItems;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.registry.YearEchoRecipeSerializers;

public final class BlueprintCopyRecipe extends CustomRecipe {
	private static ItemStack result(CraftingInput input) {
		ItemStack original = ItemStack.EMPTY;
		int paper = 0;
		for (int i = 0; i < input.size(); i++) {
			var stack = input.getItem(i);
			if (stack.isEmpty()) continue;
			if (stack.is(Items.PAPER)) {
				paper++;
			} else {
				if (original.isEmpty() && stack.is(YearEchoItems.FIREWORK_BLUEPRINT.get()) && !ShowItems.data(stack).isEmpty()) {
					original = stack;
				} else {
					return ItemStack.EMPTY;
				}
			}
		}
		return original.isEmpty() || paper < 1 || paper > 8 ? ItemStack.EMPTY : original.copyWithCount(paper);
	}

	@Override
	public @NotNull NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
		var remaining = NonNullList.withSize(input.size(), ItemStack.EMPTY);
		for (int i = 0; i < input.size(); i++) {
			var stack = input.getItem(i);
			if (stack.is(YearEchoItems.FIREWORK_BLUEPRINT.get())) {
				remaining.set(i, stack.copyWithCount(1));
			}
		}
		return remaining;
	}

	@Override
	public boolean matches(@NotNull CraftingInput input, @NotNull Level level) {
		return !result(input).isEmpty();
	}

	@Override
	public @NotNull ItemStack assemble(@NotNull CraftingInput input) {
		return result(input);
	}

	@Override
	public @NotNull RecipeSerializer<? extends CustomRecipe> getSerializer() {
		return YearEchoRecipeSerializers.BLUEPRINT_COPY.get();
	}
}
