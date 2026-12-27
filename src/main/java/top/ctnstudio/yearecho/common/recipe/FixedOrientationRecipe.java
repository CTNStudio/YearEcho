package top.ctnstudio.yearecho.common.recipe;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import top.ctnstudio.yearecho.registry.YearEchoRecipeSerializers;

public class FixedOrientationRecipe extends ShapedRecipe {
	public FixedOrientationRecipe(ShapedRecipe recipe) {
		super(recipe.getGroup(), recipe.category(), recipe.pattern, recipe.getResultItem(RegistryAccess.EMPTY),
				recipe.showNotification());
	}

	@Override
	public boolean matches(CraftingInput input, @NotNull Level level) {
		// CraftingInput 已裁掉外围空格，逐格按原方向检查即可。
		if (input.width() != getWidth() || input.height() != getHeight()) return false;

		var ingredients = getIngredients();
		for (int slot = 0; slot < input.size(); slot++) {
			if (!ingredients.get(slot).test(input.getItem(slot))) return false;
		}
		return true;
	}

	@Override
	public @NotNull RecipeSerializer<ShapedRecipe> getSerializer() {
		return YearEchoRecipeSerializers.FIXED_ORIENTATION.get();
	}

	public static class Serializer extends ShapedRecipe.Serializer {
		private final MapCodec<ShapedRecipe> codec = super.codec().xmap(FixedOrientationRecipe::new, recipe -> recipe);
		private final StreamCodec<RegistryFriendlyByteBuf, ShapedRecipe> streamCodec =
				super.streamCodec().map(FixedOrientationRecipe::new, recipe -> recipe);

		@Override
		public @NotNull MapCodec<ShapedRecipe> codec() {
			return codec;
		}

		@Override
		public @NotNull StreamCodec<RegistryFriendlyByteBuf, ShapedRecipe> streamCodec() {
			return streamCodec;
		}
	}
}
