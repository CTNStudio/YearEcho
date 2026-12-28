package top.ctnstudio.yearecho.registry;

import top.ctnstudio.yearecho.common.recipe.SkyMonkeyRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.common.recipe.FixedOrientationRecipe;
import top.ctnstudio.yearecho.common.recipe.StickyFirecrackerRecipe;
import top.ctnstudio.yearecho.common.recipe.UnwaxingRecipe;
import top.ctnstudio.yearecho.common.recipe.WaxingRecipe;

public class YearEchoRecipeSerializers {
	public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
			DeferredRegister.create(Registries.RECIPE_SERIALIZER, YearEcho.MOD_ID);

	public static final DeferredHolder<RecipeSerializer<?>, FixedOrientationRecipe.Serializer> FIXED_ORIENTATION =
			SERIALIZERS.register("fixed_orientation", FixedOrientationRecipe.Serializer::new);

	public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<StickyFirecrackerRecipe>> STICKY_FIRECRACKER =
			SERIALIZERS.register("sticky_firecracker", () -> new SimpleCraftingRecipeSerializer<>(StickyFirecrackerRecipe::new));
	public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<SkyMonkeyRecipe>> SKY_MONKEY =
			SERIALIZERS.register("sky_monkey", () -> new SimpleCraftingRecipeSerializer<>(SkyMonkeyRecipe::new));
	public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<WaxingRecipe>> WAXING =
			SERIALIZERS.register("waxing", () -> new SimpleCraftingRecipeSerializer<>(WaxingRecipe::new));
	public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<UnwaxingRecipe>> UNWAXING =
			SERIALIZERS.register("unwaxing", () -> new SimpleCraftingRecipeSerializer<>(UnwaxingRecipe::new));
}
