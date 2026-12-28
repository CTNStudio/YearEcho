package top.ctnstudio.yearecho.common.recipe;

import net.minecraft.world.item.Items;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.registry.YearEchoRecipeSerializers;
import top.ctnstudio.yearecho.common.firework.ShowItems;
import top.ctnstudio.yearecho.api.firework.FireworkProgram;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public class SkyMonkeyRecipe extends CustomRecipe {

	@Override
	public boolean matches(CraftingInput input, @NotNull Level level) {
		return !target(input).isEmpty();
	}

	@Override
	public @NotNull ItemStack assemble(CraftingInput input) {
		ItemStack rocket = target(input);
		if (rocket.isEmpty()) return ItemStack.EMPTY;

		var result = new ItemStack(YearEchoItems.SKY_MONKEY.get(), 4);
		result.copyFrom(DataComponents.FIREWORKS, rocket);
		String show = ShowItems.data(rocket);
		if (FireworkProgram.decode(show) != null) {
			ShowItems.write(result, show);
		}
		return result;
	}

	private static ItemStack target(CraftingInput input) {
		ItemStack target = ItemStack.EMPTY;
		boolean hasStick = false;
		for (int slot = 0; slot < input.size(); slot++) {
			ItemStack stack = input.getItem(slot);
			if (stack.isEmpty()) continue;
			if (!hasStick && stack.is(Items.STICK)) {
				hasStick = true;
				continue;
			}
			if (!target.isEmpty() || !stack.is(Items.FIREWORK_ROCKET)) return ItemStack.EMPTY;
			target = stack;
		}
		return hasStick ? target : ItemStack.EMPTY;
	}

	@Override
	public @NotNull RecipeSerializer<? extends CustomRecipe> getSerializer() {
		return YearEchoRecipeSerializers.SKY_MONKEY.get();
	}
}
