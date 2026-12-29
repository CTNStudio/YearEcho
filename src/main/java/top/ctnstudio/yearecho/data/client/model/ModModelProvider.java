package top.ctnstudio.yearecho.data.client.model;

import top.ctnstudio.yearecho.world.block.crop.IngredientCropBlock;
import top.ctnstudio.yearecho.events.client.FuseWireColorEvents.PaperTint;
import top.ctnstudio.yearecho.events.client.FuseWireColorEvents.Wrapped;
import top.ctnstudio.yearecho.world.block.festival.RuralHearthBlock;
import com.geckolib.renderer.internal.GeckolibItemSpecialRenderer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import top.ctnstudio.yearecho.world.block.festival.FeastBlock;
import top.ctnstudio.yearecho.world.block.festival.GuzhengStandBlock;
import top.ctnstudio.yearecho.world.block.decoration.FestivalFixture;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import top.ctnstudio.yearecho.world.block.decoration.PaperBlock;
import top.ctnstudio.yearecho.world.block.decoration.WindowCutout;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.math.Quadrant;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.ConditionBuilder;
import net.minecraft.client.data.models.blockstates.MultiPartGenerator;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelInstance;
import net.minecraft.client.renderer.block.dispatch.VariantMutator;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.properties.select.DisplayContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.RedstoneSide;
import net.neoforged.neoforge.registries.DeferredBlock;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.world.block.firecracker.FuseWireBlock;
import top.ctnstudio.yearecho.common.resource.ModGeoResources;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.registry.YearEchoItems;

import java.util.List;

public final class ModModelProvider extends ModelProvider {
	private static final Identifier PLACEHOLDER = YearEcho.id("block/unfinished");
	private static final String[] FACE_DIRECTIONS = {"down", "up", "north", "south", "east", "west"};

	public ModModelProvider(PackOutput output) {
		super(output, YearEcho.MOD_ID);
	}

	@Override
	protected Stream<? extends Holder<Block>> getKnownBlocks() {
		return super.getKnownBlocks().filter(holder -> !(holder.value() instanceof PaperBlock)
				&& !(holder.value() instanceof WindowCutout)
				&& !(holder.value() instanceof IngredientCropBlock));
	}

	@Override
	protected void registerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
		for (var block : List.of(YearEchoBlocks.FIREWORK_RACK, YearEchoBlocks.FIREWORK_WORKBENCH)) {
			blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(block.get(),
					BlockModelGenerators.plainVariant(blockModel(block))).with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
		}
		registerKitchen(blockModels);
		registerFestivalBlocks(blockModels);
		registerFuseWireBlocks(blockModels);
		registerFlatItems(blockModels, itemModels);
		registerSparkler(blockModels, itemModels);
	}

	private static Identifier festival(String name) {
		return YearEcho.id("block/festival/" + name);
	}

	private void registerKitchen(BlockModelGenerators blockModels) {
		for (var block : List.of(YearEchoBlocks.PICKLING_JAR, YearEchoBlocks.GRILL, YearEchoBlocks.DEEP_FRYER,
				YearEchoBlocks.WOK, YearEchoBlocks.CLAY_POT, YearEchoBlocks.PORCELAIN_BOWL,
				YearEchoBlocks.WOODEN_BOWL)) {
			simpleBlock(blockModels, block.get(), YearEcho.id("block/food/" + block.getId().getPath()));
		}

		var hearth = MultiPartGenerator.multiPart(YearEchoBlocks.RURAL_HEARTH.get());
		for (Direction facing : Direction.Plane.HORIZONTAL) {
			Quadrant rotation = switch (facing) {
				case EAST -> Quadrant.R90;
				case SOUTH -> Quadrant.R180;
				case WEST -> Quadrant.R270;
				default -> Quadrant.R0;
			};
			for (boolean lit : List.of(false, true)) {
				String model = lit ? "rural_hearth_lit" : "rural_hearth";
				hearth.with(new ConditionBuilder().term(BlockStateProperties.HORIZONTAL_FACING, facing)
						.term(BlockStateProperties.LIT, lit).build(),
						BlockModelGenerators.plainVariant(YearEcho.id("block/food/" + model)).with(VariantMutator.Y_ROT.withValue(rotation)));
			}
			hearth.with(new ConditionBuilder().term(BlockStateProperties.HORIZONTAL_FACING, facing)
					.term(RuralHearthBlock.LID, true).build(),
					BlockModelGenerators.plainVariant(YearEcho.id("block/food/rural_hearth_lid")).with(VariantMutator.Y_ROT.withValue(rotation)));
		}
		blockModels.blockStateOutput.accept(hearth);
	}

	private void registerFestivalBlocks(BlockModelGenerators blockModels) {
		simpleBlock(blockModels, YearEchoBlocks.WHOLE_FISH.get(), festival("whole_fish_plate"));
		simpleBlock(blockModels, YearEchoBlocks.RICE_CAKE.get(), YearEcho.id("block/food/porcelain_plate"));
		simpleBlock(blockModels, YearEchoBlocks.DRIED_RED_DATE.get(), YearEcho.id("block/food/wooden_bowl"));
		simpleBlock(blockModels, YearEchoBlocks.DUMPLING_PLATE.get(), YearEcho.id("block/food/porcelain_plate"));
		simpleBlock(blockModels, YearEchoBlocks.CIBA.get(), YearEcho.id("block/food/ciba"));
		simpleBlock(blockModels, YearEchoBlocks.LARGE_TANGYUAN_BOWL.get(), YearEcho.id("block/food/porcelain_bowl"));
		simpleBlock(blockModels, YearEchoBlocks.PULUO.get(), YearEcho.id("block/food/porcelain_bowl"));
		simpleBlock(blockModels, YearEchoBlocks.PITIER_MANGDA_SET.get(), YearEcho.id("block/food/food_steamer"));
		simpleBlock(blockModels, YearEchoBlocks.GEXI.get(), YearEcho.id("block/food/porcelain_bowl"));
		simpleBlock(blockModels, YearEchoBlocks.LANMAN.get(), YearEcho.id("block/food/porcelain_bowl"));
		simpleBlock(blockModels, YearEchoBlocks.QUQU_ER_SET.get(), YearEcho.id("block/food/food_basket"));
		simpleBlock(blockModels, YearEchoBlocks.YOUXIANG_SET.get(), YearEcho.id("block/food/food_basket"));
		simpleBlock(blockModels, YearEchoBlocks.SANZI_SET.get(), YearEcho.id("block/food/food_basket"));
		simpleBlock(blockModels, YearEchoBlocks.BABAO_TEA_SET.get(), YearEcho.id("block/food/tea_pot"));
		simpleBlock(blockModels, YearEchoBlocks.XUEGUAN_SOUP.get(), YearEcho.id("block/food/porcelain_bowl"));
		simpleBlock(blockModels, YearEchoBlocks.CHILI_BONE_SET.get(), YearEcho.id("block/food/food_crock"));
		simpleBlock(blockModels, YearEchoBlocks.GUIFENG_SOUP.get(), YearEcho.id("block/food/porcelain_bowl"));
		simpleBlock(blockModels, YearEchoBlocks.CHONG_TEA_SET.get(), YearEcho.id("block/food/tea_pot"));
		simpleBlock(blockModels, YearEchoBlocks.WANHUA_TEA_SET.get(), YearEcho.id("block/food/tea_pot"));
		simpleBlock(blockModels, YearEchoBlocks.MASHED_FISH.get(), YearEcho.id("block/food/porcelain_plate"));
		simpleBlock(blockModels, YearEchoBlocks.SOUR_FISH.get(), YearEcho.id("block/food/porcelain_plate"));
		simpleBlock(blockModels, YearEchoBlocks.STICKY_BEAN_BUN_SET.get(), YearEcho.id("block/food/food_steamer"));
		simpleBlock(blockModels, YearEchoBlocks.MAN_MEAT_SET.get(), YearEcho.id("block/food/food_pot"));
		simpleBlock(blockModels, YearEchoBlocks.AIJIGE_BO_SET.get(), YearEcho.id("block/food/porcelain_plate"));
		simpleBlock(blockModels, YearEchoBlocks.FOOD_STEAMER.get(), YearEcho.id("block/food/food_steamer"));
		simpleBlock(blockModels, YearEchoBlocks.FOOD_BASKET.get(), YearEcho.id("block/food/food_basket"));
		simpleBlock(blockModels, YearEchoBlocks.TEA_POT.get(), YearEcho.id("block/food/tea_pot"));
		simpleBlock(blockModels, YearEchoBlocks.FOOD_CROCK.get(), YearEcho.id("block/food/food_crock"));
		simpleBlock(blockModels, YearEchoBlocks.FOOD_POT.get(), YearEcho.id("block/food/food_pot"));
		simpleBlock(blockModels, YearEchoBlocks.SPRING_ROLL_PLATE.get(), YearEcho.id("block/food/porcelain_plate"));
		simpleBlock(blockModels, YearEchoBlocks.DUMPLINGS.get(), YearEcho.id("block/food/porcelain_bowl"));
		simpleBlock(blockModels, YearEchoBlocks.SAUCE_DISH.get(), YearEcho.id("block/food/sauce_dish"));
		simpleBlock(blockModels, YearEchoBlocks.SAUCE_DISH_WITH_SAUCE.get(), YearEcho.id("block/food/sauce_dish"));
		simpleBlock(blockModels, YearEchoBlocks.SAUCE_DISH_WITH_VINEGAR.get(), YearEcho.id("block/food/sauce_dish"));
		simpleBlock(blockModels, YearEchoBlocks.YUANXIAO_BOWL.get(), YearEcho.id("block/food/porcelain_bowl"));
		simpleBlock(blockModels, YearEchoBlocks.TANGYUAN_BOWL.get(), YearEcho.id("block/food/porcelain_bowl"));
		simpleBlock(blockModels, YearEchoBlocks.FRIED_RICE_CAKE.get(), YearEcho.id("block/food/porcelain_plate"));
		simpleBlock(blockModels, YearEchoBlocks.RICE_CAKE_WITH_SAUCE.get(), YearEcho.id("block/food/porcelain_plate"));
		simpleBlock(blockModels, YearEchoBlocks.FRIED_RICE_CAKE_WITH_SAUCE.get(), YearEcho.id("block/food/porcelain_plate"));
		simpleBlock(blockModels, YearEchoBlocks.KITCHEN_GOD_CANDY.get(), YearEcho.id("block/food/sugar_melon_plate"));
		simpleBlock(blockModels, YearEchoBlocks.LABA_GARLIC.get(), YearEcho.id("block/food/porcelain_bowl"));
		simpleBlock(blockModels, YearEchoBlocks.LABA_PORRIDGE.get(), YearEcho.id("block/food/porcelain_bowl"));
		for (var dish : List.of(YearEchoBlocks.POON_CHOI)) {
			MultiPartGenerator servings = MultiPartGenerator.multiPart(dish.get());
			for (int n = 1; n <= 4; n++) {
				servings.with(new ConditionBuilder().term(FeastBlock.SERVINGS, n).build(),
						BlockModelGenerators.plainVariant(festival(dish.getId().getPath() + "_" + n)));
			}
			blockModels.blockStateOutput.accept(servings);
		}
		simpleBlock(blockModels, YearEchoBlocks.KITCHEN_GOD_ALTAR.get(), festival("kitchen_god_altar"));
		simpleBlock(blockModels, YearEchoBlocks.PORCELAIN_PLATE.get(), YearEcho.id("block/food/porcelain_plate"));
		MultiPartGenerator pan = MultiPartGenerator.multiPart(YearEchoBlocks.DUSTPAN.get());
		MultiPartGenerator statue = MultiPartGenerator.multiPart(YearEchoBlocks.CAISHEN_STATUE.get());
		MultiPartGenerator stand = MultiPartGenerator.multiPart(YearEchoBlocks.GUZHENG_STAND.get());
		for (Direction facing : Direction.Plane.HORIZONTAL) {
			Quadrant rotation = switch (facing) {
				case EAST -> Quadrant.R90;
				case SOUTH -> Quadrant.R180;
				case WEST -> Quadrant.R270;
				default -> Quadrant.R0;
			};
			pan.with(new ConditionBuilder().term(BlockStateProperties.HORIZONTAL_FACING, facing).build(),
					BlockModelGenerators.plainVariant(YearEcho.id("block/dustpan")).with(VariantMutator.Y_ROT.withValue(rotation)));
			statue.with(new ConditionBuilder().term(BlockStateProperties.HORIZONTAL_FACING, facing).build(),
					BlockModelGenerators.plainVariant(festival("caishen_statue")).with(VariantMutator.Y_ROT.withValue(rotation)));
			for (boolean installed : List.of(false, true)) {
				String model = installed ? "guzheng_playing" : "guzheng_stand";
				stand.with(new ConditionBuilder().term(BlockStateProperties.HORIZONTAL_FACING, facing)
						.term(GuzhengStandBlock.HAS_GUZHENG, installed).build(),
						BlockModelGenerators.plainVariant(festival(model)).with(VariantMutator.Y_ROT.withValue(rotation)));
			}
		}
		blockModels.blockStateOutput.accept(pan);
		blockModels.blockStateOutput.accept(statue);
		blockModels.blockStateOutput.accept(stand);
		for (var block : List.of(
				YearEchoBlocks.RED_LANTERN,
				YearEchoBlocks.MEDIUM_RED_LANTERN, YearEchoBlocks.LARGE_RED_LANTERN,
				YearEchoBlocks.MEDIUM_FESTIVAL_LANTERN, YearEchoBlocks.LARGE_FESTIVAL_LANTERN,
				YearEchoBlocks.FESTIVAL_LANTERN, YearEchoBlocks.INCENSE_BURNER, YearEchoBlocks.INCENSE)) {
			Identifier model = blockModel(block);
			if (block.get() instanceof FestivalFixture) {
				Identifier particle = switch (block.getId().getPath()) {
					case "red_lantern", "medium_red_lantern", "large_red_lantern" -> YearEcho.id("block/lantern_round");
					case "medium_festival_lantern", "large_festival_lantern" -> YearEcho.id("block/festival_lantern");
					default -> model;
				};
				blockModels.modelOutput.accept(model, particleOnlyModel(particle));
			} else {
				blockModels.modelOutput.accept(model, texturedModel("minecraft:block/cube_all", "all", model));
			}
			simpleBlock(blockModels, block.get(), model);
		}
	}

	private void registerFuseWireBlocks(BlockModelGenerators blockModels) {
		float inner = 8.0F - FuseWireBlock.MODEL_HALF_WIDTH;
		float outer = 8.0F + FuseWireBlock.MODEL_HALF_WIDTH;
		float base = FuseWireBlock.MODEL_BASE_Y;
		float top = base + FuseWireBlock.MODEL_HEIGHT;
		float climbTop = top + 16.0F;
		float climbDepth = FuseWireBlock.MODEL_HEIGHT;

		Identifier texture = YearEcho.id("block/fuse_wire");
		Identifier center = YearEcho.id("block/fuse_wire_center");
		Identifier arm = YearEcho.id("block/fuse_wire_arm");
		Identifier climb = YearEcho.id("block/fuse_wire_climb");
		Identifier lit = YearEcho.id("block/fuse_wire_lit");

		blockModels.modelOutput.accept(center,
				wireModel(texture, new float[][]{{inner, base, inner, outer, top, outer}}));
		blockModels.modelOutput.accept(arm,
				wireModel(texture, new float[][]{{inner, base, 0.0F, outer, top, inner}}));
		blockModels.modelOutput.accept(climb,
				wireModel(texture, new float[][]{
						{inner, base, 0.0F, outer, top, inner},
						{inner, top, 0.0F, outer, climbTop, climbDepth}}));
		blockModels.modelOutput.accept(lit, wireModel(texture, new float[0][]));

		for (var block : List.of(YearEchoBlocks.GREEN_FUSE, YearEchoBlocks.YELLOW_FUSE, YearEchoBlocks.RED_FUSE, YearEchoBlocks.WHITE_FUSE)) {
			MultiPartGenerator parts = MultiPartGenerator.multiPart(block.get());
			parts.with(new ConditionBuilder().term(FuseWireBlock.LIT, false).build(),
					BlockModelGenerators.plainVariant(center));
			parts.with(new ConditionBuilder().term(FuseWireBlock.LIT, true).build(),
					BlockModelGenerators.plainVariant(lit));
			fuseWireArm(parts, FuseWireBlock.NORTH, Quadrant.R0, arm, climb);
			fuseWireArm(parts, FuseWireBlock.EAST, Quadrant.R90, arm, climb);
			fuseWireArm(parts, FuseWireBlock.SOUTH, Quadrant.R180, arm, climb);
			fuseWireArm(parts, FuseWireBlock.WEST, Quadrant.R270, arm, climb);
			blockModels.blockStateOutput.accept(parts);
		}
	}

	private void fuseWireArm(MultiPartGenerator parts, EnumProperty<RedstoneSide> side, Quadrant rotation,
	                         Identifier arm, Identifier climb) {
		MultiVariant sideModel = BlockModelGenerators.plainVariant(arm)
				.with(VariantMutator.Y_ROT.withValue(rotation));
		MultiVariant climbModel = BlockModelGenerators.plainVariant(climb)
				.with(VariantMutator.Y_ROT.withValue(rotation));
		parts.with(new ConditionBuilder().term(FuseWireBlock.LIT, false)
				.term(side, RedstoneSide.SIDE).build(), sideModel);
		parts.with(new ConditionBuilder().term(FuseWireBlock.LIT, false)
				.term(side, RedstoneSide.UP).build(), climbModel);
	}

	private void registerFlatItems(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
		for (var entry : YearEchoItems.ITEMS.getEntries()) {
			if (YearEchoItems.SPARKLERS.containsValue(entry)) continue;
			Identifier model = YearEcho.id("item/" + entry.getId().getPath());
			var definition = flatDefinition(blockModels, entry.get(), model, entry.getId().getPath());
			itemModels.itemModelOutput.accept(entry.get(), definition);
		}
	}

	private static ItemModel.Unbaked flatDefinition(BlockModelGenerators blocks, Item item, Identifier model, String path) {
		if (item == YearEchoItems.OAK_ROCKET_CHAIR.get() || item == YearEchoItems.BAMBOO_ROCKET_CHAIR.get()) {
			String wood = item == YearEchoItems.BAMBOO_ROCKET_CHAIR.get() ? "bamboo" : "oak";
			blocks.modelOutput.accept(model, texturedModel("yearecho:item/firework/rocket_chair", "particle",
					Identifier.withDefaultNamespace("block/" + wood + "_planks")));
			return ItemModelUtils.specialModel(model, new GeckolibItemSpecialRenderer.Unbaked<>());
		}
		if (item == YearEchoItems.INCENSE.get()) {
			Identifier lit = YearEcho.id("item/incense_lit");
			blocks.modelOutput.accept(model, fixtureItem("incense"));
			blocks.modelOutput.accept(lit, fixtureItem("incense_lit"));
			return ItemModelUtils.conditional(ItemModelUtils.hasComponent(YearEchoDataComponents.INCENSE_LIT.get()),
					heldModel(lit), heldModel(model));
		}
		if (item == YearEchoItems.RED_ENVELOPE.get()) {
			Identifier sealed = YearEcho.id("item/red_envelope_sealed");
			blocks.modelOutput.accept(sealed, flatIcon(sealed));
			blocks.modelOutput.accept(model, flatIcon(YearEcho.id("item/red_envelope_open")));
			return ItemModelUtils.conditional(ItemModelUtils.hasComponent(DataComponents.CONTAINER),
					ItemModelUtils.plainModel(sealed), ItemModelUtils.plainModel(model));
		}
		blocks.modelOutput.accept(model, flatModel(item, model, path));
		if (path.startsWith("firecracker_") || path.equals("big_red_firecracker")) {
			String icon = path.equals("big_red_firecracker") ? "big_red" : path.replace("firecracker_", "");
			return ItemModelUtils.conditional(new Wrapped(), ItemModelUtils.tintedModel(YearEcho.id("item/wrapper/" + icon),
					ItemModelUtils.constantTint(-1), new PaperTint()), ItemModelUtils.plainModel(model));
		}
		return item == YearEchoItems.BROOM.get() ? heldModel(model) : ItemModelUtils.plainModel(model);
	}

	private static ModelInstance flatModel(Item item, Identifier model, String path) {
		if (item == YearEchoItems.FIREWORK_RACK.get() || item == YearEchoItems.FIREWORK_WORKBENCH.get()) {
			return parentModel(YearEcho.id("block/" + path));
		}
		ModelInstance food = foodModel(path);
		return food != null ? food : specialModel(item, model, path);
	}

	private static ModelInstance foodModel(String path) {
		switch (path) {
			case "porcelain_plate", "dried_red_date", "dumplings",
					"dumpling_plate",
					"ciba",
					"large_tangyuan_bowl",
					"puluo",
					"pitier_mangda",
					"pitier_mangda_set",
					"gexi",
					"lanman",
					"ququ_er",
					"ququ_er_set",
					"youxiang",
					"youxiang_set",
					"sanzi",
					"sanzi_set",
					"babao_tea",
					"babao_tea_set",
					"xueguan_soup",
					"chili_bone",
					"chili_bone_set",
					"guifeng_soup",
					"miancai_ba",
					"chong_tea",
					"chong_tea_set",
					"wanhua_tea",
					"wanhua_tea_set",
					"mashed_fish",
					"sour_fish",
					"sticky_bean_bun",
					"sticky_bean_bun_set",
					"man_meat",
					"man_meat_set",
					"aijige_bo",
					"aijige_bo_set",
					"food_steamer",
					"food_basket",
					"tea_pot",
					"food_crock",
					"food_pot",
					"spring_roll",
					"spring_roll_plate",
					 "sauce_dish", "sauce_dish_with_sauce", "sauce_dish_with_vinegar",
					"yuanxiao_bowl", "tangyuan_bowl",
					"glutinous_rice", "garlic_scapes", "garlic", "corn", "ginger", "pine_nuts", "salt",
					"soy_sauce", "vinegar", "cooking_oil", "fermented_tofu", "sauce" -> {
				return flatIcon(YearEcho.id("item/food/" + path));
			}
			case "rolling_pin", "cleaver" -> {
				return texturedModel("minecraft:item/handheld", "layer0", YearEcho.id("item/food/" + path));
			}
			case "pickling_jar", "grill", "deep_fryer", "wok", "clay_pot", "porcelain_bowl" -> {
				return parentModel(YearEcho.id("block/food/" + path));
			}
			case "rural_hearth" -> {
				return parentModel(YearEcho.id("block/food/rural_hearth_covered"));
			}
		}
		return null;
	}

	private static ModelInstance specialModel(Item item, Identifier model, String path) {
		if (item instanceof top.ctnstudio.yearecho.common.item.instrument.InstrumentItem) {
			return parentModel(YearEcho.id("festival/instrument/" + path));
		}
		if (item == YearEchoItems.FIREWORK_BLUEPRINT.get()) return flatIcon(Identifier.withDefaultNamespace("item/paper"));
		if (item == YearEchoItems.RAW_DUMPLING.get()) return flatIcon(YearEcho.id("item/dumpling"));
		if (item == YearEchoItems.TEA_CUTTING.get()) return parentModel(Identifier.withDefaultNamespace("block/azalea"));
		if (item == YearEchoItems.TEA_LEAF.get()) return flatIcon(Identifier.withDefaultNamespace("item/kelp"));
		if (item == YearEchoItems.GOLDEN_SNAKE_SCORE.get()) return flatIcon(YearEcho.id("item/ensemble_score"));

		if (item == YearEchoItems.DUSTPAN.get() || item == YearEchoItems.GRAIN_SHOVEL.get()) {
			String folder = item == YearEchoItems.GRAIN_SHOVEL.get() ? "festival/" : "block/";
			return parentModel(YearEcho.id(folder + path));
		}
		if (item == YearEchoItems.WHOLE_FISH.get()) return flatIcon(model);
		if (isLantern(item)) return fixtureItem(path.replaceFirst("^(medium|large)_", ""));
		if (item == YearEchoItems.BROOM.get() || item == YearEchoItems.INCENSE_BURNER.get()) return fixtureItem(path);
		return defaultModel(item, model, path);
	}

	private static ModelInstance defaultModel(Item item, Identifier model, String path) {
		Identifier icon = model.withPath("item/" + ModGeoResources.path(path));
		String texture = "/assets/" + model.getNamespace() + "/textures/" + icon.getPath() + ".png";
		Identifier sprite = ModModelProvider.class.getResource(texture) == null ? PLACEHOLDER : icon;
		return item == YearEchoItems.WRITING_BRUSH.get()
				? texturedModel(YearEcho.id("festival/brush_handheld").toString(), "layer0", sprite) : flatIcon(sprite);
	}

	private static boolean isLantern(Item item) {
		return item == YearEchoItems.RED_LANTERN.get() || item == YearEchoItems.FESTIVAL_LANTERN.get()
				|| item == YearEchoItems.MEDIUM_RED_LANTERN.get() || item == YearEchoItems.LARGE_RED_LANTERN.get()
				|| item == YearEchoItems.MEDIUM_FESTIVAL_LANTERN.get() || item == YearEchoItems.LARGE_FESTIVAL_LANTERN.get();
	}

	private static ModelInstance flatIcon(Identifier sprite) {
		return texturedModel("minecraft:item/generated", "layer0", sprite);
	}

	private void registerSparkler(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
		YearEchoItems.SPARKLERS.values().forEach(entry -> sparklerModels(blockModels, itemModels, entry.get(), entry.getId().getPath()));
	}

	private static void sparklerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels, Item sparkler, String name) {
		Identifier plain = YearEcho.id("item/" + name);
		Identifier lit = YearEcho.id("item/" + name + "_lit");
		blockModels.modelOutput.accept(plain, fixtureItem(name));
		blockModels.modelOutput.accept(lit, fixtureItem(name + "_lit"));
		itemModels.itemModelOutput.accept(sparkler, ItemModelUtils.conditional(
				ItemModelUtils.hasComponent(YearEchoDataComponents.FUSE.get()),
				heldModel(lit), heldModel(plain)));
	}

	private static ItemModel.Unbaked heldModel(Identifier model) {
		Identifier icon = model.withPath(path -> "festival/gui/" + ModGeoResources.path(path.substring(5)));
		return ItemModelUtils.select(new DisplayContext(), ItemModelUtils.plainModel(model),
				ItemModelUtils.when(ItemDisplayContext.GUI, ItemModelUtils.plainModel(icon)));
	}

	private static ModelInstance fixtureItem(String name) {
		return parentModel(YearEcho.id("festival/" + ModGeoResources.path(name)));
	}

	private static ModelInstance parentModel(Identifier parent) {
		return () -> {
			JsonObject model = new JsonObject();
			model.addProperty("parent", parent.toString());
			return model;
		};
	}

	private static void simpleBlock(BlockModelGenerators blockModels, Block block, Identifier model) {
		blockModels.blockStateOutput.accept(
				MultiVariantGenerator.dispatch(block, BlockModelGenerators.plainVariant(model)));
	}

	private static Identifier blockModel(DeferredBlock<? extends Block> block) {
		return YearEcho.id("block/" + block.getId().getPath());
	}

	private static ModelInstance particleOnlyModel(Identifier sprite) {
		return () -> {
			JsonObject model = new JsonObject();
			JsonObject textures = new JsonObject();
			textures.addProperty("particle", sprite.toString());
			model.add("textures", textures);
			return model;
		};
	}

	private static ModelInstance texturedModel(String parent, String layer, Identifier texture) {
		return () -> {
			JsonObject model = new JsonObject();
			model.addProperty("parent", parent);
			JsonObject textures = new JsonObject();
			textures.addProperty(layer, texture.toString());
			model.add("textures", textures);
			return model;
		};
	}

	private static ModelInstance wireModel(Identifier texture, float[][] boxes) {
		return () -> {
			JsonObject model = new JsonObject();
			model.addProperty("ambientocclusion", false);
			JsonArray elements = new JsonArray();
			for (float[] box : boxes) {
				elements.add(wireElement(box));
			}
			model.add("elements", elements);
			JsonObject textures = new JsonObject();
			textures.addProperty("particle", texture.toString());
			textures.addProperty("wire", texture.toString());
			model.add("textures", textures);
			return model;
		};
	}

	private static JsonObject wireElement(float[] box) {
		JsonObject element = new JsonObject();
		JsonArray from = new JsonArray();
		from.add(box[0]);
		from.add(box[1]);
		from.add(box[2]);
		element.add("from", from);
		JsonArray to = new JsonArray();
		to.add(box[3]);
		to.add(box[4]);
		to.add(box[5]);
		element.add("to", to);
		JsonObject faces = new JsonObject();
		for (String direction : FACE_DIRECTIONS) {
			JsonObject face = new JsonObject();
			face.addProperty("texture", "#wire");
			face.addProperty("tintindex", 0);
			JsonArray uv = new JsonArray();
			uv.add(0);
			uv.add(0);
			uv.add(16);
			uv.add(16);
			face.add("uv", uv);
			faces.add(direction, face);
		}
		element.add("faces", faces);
		return element;
	}
}
