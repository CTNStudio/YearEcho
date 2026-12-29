package top.ctnstudio.yearecho.registry;

import top.ctnstudio.yearecho.common.recipe.WindowCutoutRecipe;
import top.ctnstudio.yearecho.common.recipe.VinegarRecipe;
import top.ctnstudio.yearecho.common.recipe.DumplingRecipe;
import top.ctnstudio.yearecho.common.recipe.SparklerDyeRecipe;
import top.ctnstudio.yearecho.common.recipe.BlueprintCopyRecipe;
import top.ctnstudio.yearecho.common.recipe.LongTubeRecipe;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.common.recipe.FixedOrientationRecipe;
import top.ctnstudio.yearecho.common.recipe.StickyFirecrackerRecipe;
import top.ctnstudio.yearecho.common.recipe.SkyMonkeyRecipe;
import top.ctnstudio.yearecho.common.recipe.UnwaxingRecipe;
import top.ctnstudio.yearecho.common.recipe.WaxingRecipe;

public class YearEchoRecipeSerializers {
	public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
			DeferredRegister.create(Registries.RECIPE_SERIALIZER, YearEcho.MOD_ID);

	public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ShapedRecipe>> FIXED_ORIENTATION =
			SERIALIZERS.register("fixed_orientation", FixedOrientationRecipe::createSerializer);

	public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<StickyFirecrackerRecipe>> STICKY_FIRECRACKER =
			SERIALIZERS.register("sticky_firecracker", () -> stateless(new StickyFirecrackerRecipe()));
	public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SkyMonkeyRecipe>> SKY_MONKEY =
			SERIALIZERS.register("sky_monkey", () -> stateless(new SkyMonkeyRecipe()));
	public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<WindowCutoutRecipe>> PAPER_CUT =
			SERIALIZERS.register("paper_cut", () -> stateless(new WindowCutoutRecipe()));
	public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<VinegarRecipe>> VINEGAR =
			SERIALIZERS.register("vinegar", () -> stateless(new VinegarRecipe()));
	public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<DumplingRecipe>> RAW_DUMPLING =
			SERIALIZERS.register("raw_dumpling", () -> stateless(new DumplingRecipe()));
	public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SparklerDyeRecipe>> SPARKLER_DYE =
			SERIALIZERS.register("sparkler_dye", () -> stateless(new SparklerDyeRecipe()));
	public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<BlueprintCopyRecipe>> BLUEPRINT_COPY =
			SERIALIZERS.register("blueprint_copy", () -> stateless(new BlueprintCopyRecipe()));
	public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<LongTubeRecipe>> LONG_TUBE =
			SERIALIZERS.register("long_tube", () -> stateless(new LongTubeRecipe()));
	public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<WaxingRecipe>> WAXING =
			SERIALIZERS.register("waxing", () -> stateless(new WaxingRecipe()));
	public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<UnwaxingRecipe>> UNWAXING =
			SERIALIZERS.register("unwaxing", () -> stateless(new UnwaxingRecipe()));

	// StreamCodec.unit 会校验实例，数据包加载和网络同步必须共用同一个无状态配方。
	private static <T extends CustomRecipe> RecipeSerializer<T> stateless(T recipe) {
		return new RecipeSerializer<>(MapCodec.unit(recipe), StreamCodec.unit(recipe));
	}
}
