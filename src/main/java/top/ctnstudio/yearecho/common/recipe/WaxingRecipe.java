package top.ctnstudio.yearecho.common.recipe;

import top.ctnstudio.yearecho.registry.YearEchoItemTags;
import top.ctnstudio.yearecho.registry.YearEchoRecipeSerializers;
import top.ctnstudio.yearecho.util.firecracker.FirecrackerWaterproof;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public final class WaxingRecipe extends CustomRecipe {

	@Override
	public boolean matches(CraftingInput input, @NotNull Level level) {
		return !target(input).isEmpty();
	}

	@Override
	public @NotNull ItemStack assemble(CraftingInput input) {
		ItemStack batch = target(input);
		if (batch.isEmpty()) return ItemStack.EMPTY;
		return FirecrackerWaterproof.applyCoating(batch).copyWithCount(batch.getCount());
	}

	private static ItemStack target(CraftingInput input) {
		return FirecrackerBatch.collect(input, stack -> stack.is(Items.HONEYCOMB),
				stack -> stack.is(YearEchoItemTags.WAXABLE_ITEMS) && !FirecrackerWaterproof.hasCoating(stack));
	}

	@Override
	public @NotNull RecipeSerializer<? extends CustomRecipe> getSerializer() {
		return YearEchoRecipeSerializers.WAXING.get();
	}
}
