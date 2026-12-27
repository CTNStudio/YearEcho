package top.ctnstudio.yearecho.common.recipe;

import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import top.ctnstudio.yearecho.registry.YearEchoRecipeSerializers;

public class FixedOrientationRecipe extends ShapedRecipe {
	private FixedOrientationRecipe(ShapedRecipe recipe) {
		super(recipe.getId(), recipe.getGroup(), recipe.category(), recipe.getWidth(), recipe.getHeight(),
				recipe.getIngredients(), recipe.getResultItem(RegistryAccess.EMPTY), recipe.showNotification());
	}

	@Override
	public boolean matches(CraftingContainer input, @NotNull Level level) {
		// 1.20.1 传入完整网格，允许平移，但不翻转图案。
		for (int y = 0; y <= input.getHeight() - getHeight(); y++) {
			for (int x = 0; x <= input.getWidth() - getWidth(); x++) {
				if (matchesAt(input, x, y)) return true;
			}
		}
		return false;
	}

	private boolean matchesAt(CraftingContainer input, int left, int top) {
		for (int slot = 0; slot < input.getContainerSize(); slot++) {
			int x = slot % input.getWidth() - left;
			int y = slot / input.getWidth() - top;
			Ingredient ingredient = x >= 0 && x < getWidth() && y >= 0 && y < getHeight()
					? getIngredients().get(y * getWidth() + x) : Ingredient.EMPTY;
			if (!ingredient.test(input.getItem(slot))) return false;
		}
		return true;
	}

	@Override
	public @NotNull RecipeSerializer<?> getSerializer() {
		return YearEchoRecipeSerializers.FIXED_ORIENTATION.get();
	}

	public static class Serializer extends ShapedRecipe.Serializer {
		@Override
		public @NotNull ShapedRecipe fromJson(@NotNull ResourceLocation id, @NotNull JsonObject json) {
			return new FixedOrientationRecipe(super.fromJson(id, json));
		}

		@Override
		public @NotNull ShapedRecipe fromNetwork(@NotNull ResourceLocation id, @NotNull FriendlyByteBuf buffer) {
			return new FixedOrientationRecipe(super.fromNetwork(id, buffer));
		}
	}
}
