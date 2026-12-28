package top.ctnstudio.yearecho.common.recipe;

import net.minecraft.world.item.component.Fireworks;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import top.ctnstudio.yearecho.api.firework.FireworkProgram;
import top.ctnstudio.yearecho.common.firework.ShowItems;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.registry.YearEchoRecipeSerializers;

public class SkyMonkeyRecipe extends CustomRecipe {
	public static final int OUTPUT = 4;

	public SkyMonkeyRecipe(CraftingBookCategory category) {
		super(category);
	}

	private static ItemStack rocket(CraftingInput input) {
		if (input.ingredientCount() != 2) return ItemStack.EMPTY;

		ItemStack result = ItemStack.EMPTY;
		boolean stick = false;
		for (int i = 0; i < input.size(); i++) {
			ItemStack stack = input.getItem(i);
			if (stack.is(Items.STICK)) {
				stick = true;
			}
			if (stack.is(Items.FIREWORK_ROCKET)) {
				result = stack;
			}
		}
		return stick ? result : ItemStack.EMPTY;
	}

	@Override
	public boolean matches(CraftingInput input, @NotNull Level level) {
		return !rocket(input).isEmpty();
	}

	@Override
	public @NotNull ItemStack assemble(CraftingInput input, HolderLookup.@NotNull Provider registries) {
		ItemStack source = rocket(input);
		if (source.isEmpty()) return ItemStack.EMPTY;

		ItemStack result = new ItemStack(YearEchoItems.SKY_MONKEY.get(), OUTPUT);
		Fireworks fireworks = ShowItems.inherited(source);
		if (fireworks != null) {
			result.set(DataComponents.FIREWORKS, fireworks);
		}
		String encoded = ShowItems.data(source);
		FireworkProgram show = FireworkProgram.decode(encoded);
		if (show != null && show.shots().size() == 1) {
			result.set(YearEchoDataComponents.FIREWORK_SHOW.get(), encoded);
		}
		return result;
	}

	@Override
	public boolean canCraftInDimensions(int width, int height) {
		return width * height >= 2;
	}

	@Override
	public @NotNull RecipeSerializer<?> getSerializer() {
		return YearEchoRecipeSerializers.SKY_MONKEY.get();
	}
}
