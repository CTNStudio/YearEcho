package top.ctnstudio.yearecho.common.recipe;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.registry.YearEchoRecipeSerializers;
import top.ctnstudio.yearecho.world.item.firecracker.SparklerItem;

public final class SparklerDyeRecipe extends CustomRecipe {
	private static ItemStack result(CraftingInput input) {
		DyeColor dye = null;
		int count = 0;
		for (int i = 0; i < input.size(); i++) {
			var stack = input.getItem(i);
			if (stack.isEmpty()) continue;
			if (stack.has(DataComponents.DYE) && dye == null) {
				dye = stack.get(DataComponents.DYE);
			} else {
				if (stack.getItem() instanceof SparklerItem && !SparklerItem.isLit(stack)
						&& !stack.has(YearEchoDataComponents.SPARKLER_REMAINING.get())) {
					count++;
				} else {
					return ItemStack.EMPTY;
				}
			}
		}
		return dye == null || count < 1 || count > 8 ? ItemStack.EMPTY
				: new ItemStack(YearEchoItems.SPARKLERS.get(dye).get(), count);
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
		return YearEchoRecipeSerializers.SPARKLER_DYE.get();
	}
}
