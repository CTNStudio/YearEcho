package top.ctnstudio.yearecho.registry;

import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredRegister;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.common.recipe.HearthRecipe;

public final class HearthRecipes {
	public static final DeferredRegister<RecipeType<?>> PUBLIC_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, "c");
	public static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, YearEcho.MOD_ID);
	public static final DeferredRegister<RecipeSerializer<?>> PUBLIC_SERIALIZERS =
			DeferredRegister.create(Registries.RECIPE_SERIALIZER, "c");

	public static final Supplier<RecipeType<HearthRecipe>> COMMON = PUBLIC_TYPES.register("cooking", () -> new RecipeType<HearthRecipe>() {});
	public static final Supplier<RecipeType<HearthRecipe>> LOCAL = TYPES.register("cooking", () -> new RecipeType<HearthRecipe>() {});
	public static final Supplier<RecipeSerializer<HearthRecipe>> COMMON_SERIALIZER =
			PUBLIC_SERIALIZERS.register("cooking", () -> HearthRecipe.serializer(true));
	public static final Supplier<RecipeSerializer<HearthRecipe>> LOCAL_SERIALIZER =
			YearEchoRecipeSerializers.SERIALIZERS.register("cooking", () -> HearthRecipe.serializer(false));

	private HearthRecipes() {}
}
