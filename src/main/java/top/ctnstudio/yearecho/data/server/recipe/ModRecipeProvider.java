package top.ctnstudio.yearecho.data.server.recipe;

import top.ctnstudio.yearecho.common.recipe.WindowCutoutRecipe;
import top.ctnstudio.yearecho.common.recipe.LongTubeRecipe;
import top.ctnstudio.yearecho.common.recipe.BlueprintCopyRecipe;
import top.ctnstudio.yearecho.common.recipe.SparklerDyeRecipe;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.world.level.ItemLike;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.ItemTags;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.SpecialRecipeBuilder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.crafting.ConditionalRecipeOutput;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.common.recipe.FixedOrientationRecipe;
import top.ctnstudio.yearecho.common.recipe.StickyFirecrackerRecipe;
import top.ctnstudio.yearecho.common.recipe.SkyMonkeyRecipe;
import top.ctnstudio.yearecho.common.recipe.UnwaxingRecipe;
import top.ctnstudio.yearecho.common.recipe.WaxingRecipe;
import top.ctnstudio.yearecho.registry.YearEchoItems;

import java.util.concurrent.CompletableFuture;

public final class ModRecipeProvider extends RecipeProvider {
	private ModRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
		super(registries, output);
	}

	@Override
	protected void buildRecipes() {
		buildFestivalPrepRecipes();

		shapeless(RecipeCategory.MISC, YearEchoItems.FIREWORK_RACK.get())
				.requires(Items.STICK)
				.requires(Items.STICK)
				.requires(ItemTags.PLANKS)
				.unlockedBy("has_material", has(ItemTags.PLANKS))
				.save(output);

		shapeless(RecipeCategory.MISC, YearEchoItems.FIREWORK_WORKBENCH.get())
				.requires(Items.CRAFTING_TABLE)
				.requires(YearEchoItems.RED_PAPER.get())
				.requires(Items.FIREWORK_ROCKET)
				.unlockedBy("has_material", has(Items.FIREWORK_ROCKET))
				.save(output);

		buildFirecrackerRecipes();
		buildDirectionalRecipes();
		buildFuseRecipes();
		fireworkTube(YearEchoItems.FIREWORK_TUBE_NORMAL.get(), 2, 1);
		fireworkTube(YearEchoItems.FIREWORK_TUBE_LARGE.get(), 4, 2);
		rocketChair(YearEchoItems.OAK_ROCKET_CHAIR.get(), Items.OAK_PLANKS);
		rocketChair(YearEchoItems.BAMBOO_ROCKET_CHAIR.get(), Items.BAMBOO);

		shaped(RecipeCategory.MISC, YearEchoItems.FIRECRACKER_MATCH.get(), 4)
				.pattern("P").pattern("S").pattern("G")
				.define('P', YearEchoItems.RED_PAPER.get())
				.define('G', Tags.Items.GUNPOWDERS)
				.define('S', Items.STICK)
				.unlockedBy("has_gunpowder", has(Tags.Items.GUNPOWDERS))
				.save(output);

		shaped(RecipeCategory.MISC, YearEchoItems.FIREWORK_SPARKLER.get(), 4)
				.pattern("S")
				.pattern("P")
				.pattern("G")
				.define('G', Tags.Items.GUNPOWDERS)
				.define('P', Items.PAPER)
				.define('S', Tags.Items.RODS_WOODEN)
				.unlockedBy("has_gunpowder", has(Tags.Items.GUNPOWDERS))
				.save(output);


		shaped(RecipeCategory.MISC, YearEchoItems.IRON_BASIN.get())
				.pattern("P P")
				.pattern(" P ")
				.define('P', Items.HEAVY_WEIGHTED_PRESSURE_PLATE)
				.unlockedBy("has_heavy_weighted_pressure_plate", has(Items.HEAVY_WEIGHTED_PRESSURE_PLATE))
				.save(output);

		shaped(RecipeCategory.TOOLS, YearEchoItems.GRAIN_SHOVEL.get())
				.pattern("III").pattern(" I ").pattern(" S ").define('I', Items.IRON_INGOT).define('S', Items.STICK)
				.unlockedBy("has_iron", has(Items.IRON_INGOT)).save(output);
		shaped(RecipeCategory.TOOLS, YearEchoItems.DUSTPAN.get())
				.pattern("S S").pattern("WWW")
				.define('S', Items.STICK).define('W', ItemTags.PLANKS)
				.unlockedBy("has_planks", has(ItemTags.PLANKS)).save(output);
		shaped(RecipeCategory.DECORATIONS, YearEchoItems.TRASH_BIN.get())
				.pattern("I I").pattern("I I").pattern("WWW").define('I', Items.IRON_INGOT).define('W', Items.OAK_SLAB)
				.unlockedBy("has_iron", has(Items.IRON_INGOT)).save(output);

		shaped(RecipeCategory.TOOLS, YearEchoItems.BROOM.get())
				.pattern(" S ")
				.pattern(" S ")
				.pattern("WWW")
				.define('S', Items.STICK)
				.define('W', Items.WHEAT)
				.unlockedBy("has_wheat", has(Items.WHEAT))
				.save(output);

		SpecialRecipeBuilder.special(SparklerDyeRecipe::new)
				.save(output, YearEcho.id("sparkler_dye").toString());
		SpecialRecipeBuilder.special(WindowCutoutRecipe::new)
				.save(output, YearEcho.id("paper_cut").toString());
		SpecialRecipeBuilder.special(BlueprintCopyRecipe::new)
				.save(output, YearEcho.id("blueprint_copy").toString());
		SpecialRecipeBuilder.special(LongTubeRecipe::new)
				.save(output, YearEcho.id("firework_tube_long").toString());
		SpecialRecipeBuilder.special(StickyFirecrackerRecipe::new)
				.save(output, YearEcho.id("sticky_firecracker").toString());
		SpecialRecipeBuilder.special(SkyMonkeyRecipe::new)
				.save(output, YearEcho.id("sky_monkey").toString());
		SpecialRecipeBuilder.special(WaxingRecipe::new)
				.save(output, YearEcho.id("waxing").toString());
		SpecialRecipeBuilder.special(UnwaxingRecipe::new)
				.save(output, YearEcho.id("unwaxing").toString());
	}


	private void buildFirecrackerRecipes() {
		shaped(RecipeCategory.MISC, YearEchoItems.FIRECRACKER_NORMAL.get(), 4)
				.pattern("P").pattern("G")
				.define('P', YearEchoItems.RED_PAPER.get())
				.define('G', Tags.Items.GUNPOWDERS)
				.unlockedBy("has_gunpowder", has(Tags.Items.GUNPOWDERS))
				.save(output);

		shapeless(RecipeCategory.MISC, YearEchoItems.FIRECRACKER_SNAP.get(), 8)
				.requires(Items.PAPER, 2)
				.requires(Tags.Items.GUNPOWDERS)
				.unlockedBy("has_gunpowder", has(Tags.Items.GUNPOWDERS))
				.save(output);

		shaped(RecipeCategory.MISC, YearEchoItems.FIRECRACKER_LARGE.get(), 4)
				.pattern("PP").pattern("GG")
				.define('P', YearEchoItems.RED_PAPER.get())
				.define('G', Tags.Items.GUNPOWDERS)
				.unlockedBy("has_gunpowder", has(Tags.Items.GUNPOWDERS))
				.save(output);

		var firecracker = YearEchoItems.FIRECRACKER_NORMAL.get();
		shapeless(RecipeCategory.MISC, YearEchoItems.FIRECRACKER_LARGE.get())
				.requires(firecracker, 2)
				.unlockedBy("has_firecracker", has(firecracker))
				.save(output, YearEcho.id("firecracker_large_from_crackers").toString());

		shapeless(RecipeCategory.MISC, YearEchoItems.FIRECRACKER_CHAIN.get())
				.requires(Items.STRING)
				.requires(firecracker, 4)
				.unlockedBy("has_firecracker", has(firecracker))
				.save(output);

		shaped(RecipeCategory.MISC, YearEchoItems.BIG_RED_FIRECRACKER.get())
				.pattern("FFF").pattern("FSF").pattern("FFF")
				.define('F', firecracker)
				.define('S', Items.STRING)
				.unlockedBy("has_firecracker", has(firecracker))
				.save(output);
	}

	private void buildDirectionalRecipes() {
		RecipeOutput fixed = new ConditionalRecipeOutput(output, new ICondition[0]) {
			@Override
			public void accept(ResourceKey<Recipe<?>> id, Recipe<?> recipe, @Nullable AdvancementHolder advancement, ICondition... conditions) {
				super.accept(id, new FixedOrientationRecipe((ShapedRecipe) recipe), advancement, conditions);
			}
		};

		shaped(RecipeCategory.MISC, YearEchoItems.FIRECRACKER_TWO_STAGE.get(), 4)
				.pattern("G").pattern("P").pattern("G")
				.define('P', YearEchoItems.RED_PAPER.get())
				.define('G', Tags.Items.GUNPOWDERS)
				.unlockedBy("has_gunpowder", has(Tags.Items.GUNPOWDERS))
				.save(fixed);

		shaped(RecipeCategory.TOOLS, YearEchoItems.LIGHTER.get())
				.pattern("IF")
				.pattern("II")
				.define('I', Tags.Items.INGOTS_IRON)
				.define('F', Items.FLINT)
				.unlockedBy("has_iron_ingot", has(Tags.Items.INGOTS_IRON))
				.save(fixed);
	}

	private void buildFuseRecipes() {
		shaped(RecipeCategory.MISC, YearEchoItems.WHITE_FUSE.get(), 16)
				.pattern("PP")
				.pattern("GG")
				.define('P', Items.PAPER)
				.define('G', Tags.Items.GUNPOWDERS)
				.unlockedBy("has_gunpowder", has(Tags.Items.GUNPOWDERS))
				.save(output);

		dyeFuse(output, "red_fuse", YearEchoItems.RED_FUSE.get(), Items.RED_DYE);
		dyeFuse(output, "yellow_fuse", YearEchoItems.YELLOW_FUSE.get(), Items.YELLOW_DYE);
		dyeFuse(output, "green_fuse", YearEchoItems.GREEN_FUSE.get(), Items.GREEN_DYE);
	}

	private void dyeFuse(RecipeOutput recipes, String name, ItemLike result, ItemLike dye) {
		for (int count = 1; count <= 8; count++) {
			ShapelessRecipeBuilder recipe = shapeless(RecipeCategory.MISC, result, count)
					.group("yearecho:" + name)
					.requires(YearEchoItems.WHITE_FUSE.get(), count)
					.requires(dye)
					.unlockedBy("has_white_fuse", has(YearEchoItems.WHITE_FUSE.get()));
			if (count == 1) {
				recipe.save(recipes);
			} else {
				recipe.save(recipes, YearEcho.id(name + "_" + count).toString());
			}
		}
	}

	private void fireworkTube(ItemLike tube, int paper, int gunpowder) {
		var recipe = shapeless(RecipeCategory.MISC, tube)
				.requires(Items.PAPER, paper)
				.requires(Tags.Items.DYES_RED)
				.requires(Tags.Items.DYES_YELLOW);
		for (int i = 0; i < gunpowder; i++) {
			recipe.requires(Tags.Items.GUNPOWDERS);
		}
		recipe.unlockedBy("has_gunpowder", has(Tags.Items.GUNPOWDERS)).save(output);
	}

	private void rocketChair(ItemLike chair, ItemLike material) {
		shaped(RecipeCategory.MISC, chair)
				.pattern("W  ")
				.pattern("WWW")
				.pattern("R R")
				.define('W', material)
				.define('R', Items.FIREWORK_ROCKET)
				.unlockedBy("has_firework_rocket", has(Items.FIREWORK_ROCKET))
				.save(output);
	}

	private void festivalRecipe(ItemLike result, int count, ItemLike... ingredients) {
		ShapelessRecipeBuilder recipe = shapeless(RecipeCategory.MISC, result, count);
		for (ItemLike ingredient : ingredients) { recipe.requires(ingredient); }
		recipe.unlockedBy("has_material", has(ingredients[0])).save(output);
	}

	private void buildFestivalPrepRecipes() {
		festivalRecipe(YearEchoItems.RED_PAPER.get(), 1, Items.PAPER, Items.RED_DYE);
		shaped(RecipeCategory.MISC, YearEchoItems.WRITING_BRUSH.get(), 1)
				.pattern("F").pattern("S")
				.define('F', Items.FEATHER)
				.define('S', Items.STICK)
				.unlockedBy("has_material", has(Items.FEATHER)).save(output);
		shaped(RecipeCategory.MISC, YearEchoItems.VERTICAL_COUPLET.get(), 2)
				.pattern("P").pattern("P")
				.define('P', YearEchoItems.RED_PAPER.get())
				.unlockedBy("has_material", has(YearEchoItems.RED_PAPER.get())).save(output);
		shaped(RecipeCategory.MISC, YearEchoItems.COUPLET_BANNER.get(), 2)
				.pattern("PP")
				.define('P', YearEchoItems.RED_PAPER.get())
				.unlockedBy("has_material", has(YearEchoItems.RED_PAPER.get())).save(output);
		festivalRecipe(YearEchoItems.FU.get(), 1, YearEchoItems.DIAMOND_PAINTING.get(), Items.INK_SAC);
		festivalRecipe(YearEchoItems.DIAMOND_PAINTING.get(), 1, YearEchoItems.RED_PAPER.get());
		festivalRecipe(YearEchoItems.ZHONG_KUI_PRINT.get(), 1, YearEchoItems.RED_PAPER.get(), Items.INK_SAC);
		shaped(RecipeCategory.MISC, YearEchoItems.RED_LANTERN.get(), 1)
				.pattern(" P ").pattern("PTP").pattern(" P ")
				.define('P', YearEchoItems.RED_PAPER.get())
				.define('T', Items.TORCH)
				.unlockedBy("has_material", has(YearEchoItems.RED_PAPER.get())).save(output);
		festivalRecipe(YearEchoItems.FESTIVAL_LANTERN.get(), 1, YearEchoItems.RED_PAPER.get(), Items.GLOWSTONE_DUST, Items.STRING);
		festivalRecipe(YearEchoItems.MEDIUM_RED_LANTERN.get(), 1, YearEchoItems.RED_LANTERN.get(), YearEchoItems.RED_LANTERN.get(), Items.BAMBOO);
		festivalRecipe(YearEchoItems.LARGE_RED_LANTERN.get(), 1, YearEchoItems.MEDIUM_RED_LANTERN.get(), YearEchoItems.RED_LANTERN.get(), Items.BAMBOO);
		festivalRecipe(YearEchoItems.MEDIUM_FESTIVAL_LANTERN.get(), 1, YearEchoItems.FESTIVAL_LANTERN.get(), YearEchoItems.FESTIVAL_LANTERN.get(), Items.BAMBOO);
		festivalRecipe(YearEchoItems.LARGE_FESTIVAL_LANTERN.get(), 1, YearEchoItems.MEDIUM_FESTIVAL_LANTERN.get(), YearEchoItems.FESTIVAL_LANTERN.get(), Items.BAMBOO);
		shaped(RecipeCategory.MISC, YearEchoItems.INCENSE.get(), 3)
				.pattern("D").pattern("S")
				.define('D', Items.YELLOW_DYE)
				.define('S', Items.STICK)
				.unlockedBy("has_material", has(Items.STICK))
				.save(output);
		festivalRecipe(YearEchoItems.INCENSE_BURNER.get(), 1, Items.BRICK, Items.BRICK, Items.BOWL);
		shaped(RecipeCategory.MISC, YearEchoItems.KITCHEN_GOD_ALTAR.get(), 1)
				.pattern(" P ").pattern(" D ").pattern("BBB")
				.define('P', YearEchoItems.RED_PAPER.get())
				.define('D', YearEchoItems.PORCELAIN_PLATE.get())
				.define('B', Items.BRICK)
				.unlockedBy("has_material", has(YearEchoItems.RED_PAPER.get())).save(output);
		shaped(RecipeCategory.MISC, YearEchoItems.CAISHEN_STATUE.get(), 1)
				.pattern(" G ").pattern("SSS")
				.define('G', Items.GOLD_BLOCK)
				.define('S', Items.STONE)
				.unlockedBy("has_material", has(Items.GOLD_BLOCK)).save(output);
		festivalRecipe(YearEchoItems.GUZHENG.get(), 1, Items.STRING, Items.STRING, Items.STRING, Items.OAK_SLAB, Items.BAMBOO);
		festivalRecipe(YearEchoItems.GUZHENG_STAND.get(), 1, Items.OAK_SLAB, Items.STICK, Items.STICK);
		festivalRecipe(YearEchoItems.RED_ENVELOPE.get(), 1, YearEchoItems.RED_PAPER.get(), Items.GOLD_NUGGET);
		festivalRecipe(YearEchoItems.GOLD_INGOT_SYCEE.get(), 1, Items.GOLD_INGOT, Items.GOLD_INGOT, Items.GOLD_NUGGET);
		festivalRecipe(YearEchoItems.LANTERN_RIDDLE.get(), 1, Items.PAPER, Items.INK_SAC, Items.STRING);
		festivalRecipe(YearEchoItems.IRON_FLOWER.get(), 1, Items.IRON_NUGGET, Items.BLAZE_POWDER, Items.STICK);
		festivalRecipe(YearEchoItems.DRAGON_DANCE.get(), 1, YearEchoItems.RED_PAPER.get(), Items.BAMBOO, Items.STRING, Items.GOLD_NUGGET);
		festivalRecipe(YearEchoItems.LION_DANCE.get(), 1, YearEchoItems.RED_PAPER.get(), Items.BAMBOO, Items.STRING, Items.RED_DYE);
		festivalRecipe(YearEchoItems.CANDY.get(), 2, Items.SUGAR, Items.HONEY_BOTTLE);
		festivalRecipe(YearEchoItems.RED_DATE.get(), 2, Items.SWEET_BERRIES, Items.SUGAR);
		festivalRecipe(YearEchoItems.TANGYUAN.get(), 1, Items.WHEAT, Items.SUGAR, Items.BOWL);
		festivalRecipe(YearEchoItems.YUANXIAO.get(), 1, Items.WHEAT, Items.SUGAR, Items.COCOA_BEANS);
	}

	public static final class Runner extends RecipeProvider.Runner {
		public Runner(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
			return new ModRecipeProvider(registries, output);
		}

		@Override
		public @NotNull String getName() {
			return "YearEcho Recipes";
		}
	}
}
