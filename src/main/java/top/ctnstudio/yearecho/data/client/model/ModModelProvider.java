package top.ctnstudio.yearecho.data.client.model;

import top.ctnstudio.yearecho.world.block.festival.RuralHearthBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.core.Direction;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.RedstoneSide;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ItemModelBuilder;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.client.model.generators.ModelProvider;
import net.neoforged.neoforge.client.model.generators.MultiPartBlockStateBuilder;
import net.neoforged.neoforge.client.model.generators.loaders.SeparateTransformsModelBuilder;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.registries.DeferredBlock;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.world.block.festival.FeastBlock;
import top.ctnstudio.yearecho.world.block.festival.GuzhengStandBlock;
import top.ctnstudio.yearecho.world.block.firecracker.FuseWireBlock;
import top.ctnstudio.yearecho.common.resource.ModGeoResources;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;
import top.ctnstudio.yearecho.registry.YearEchoItems;

import java.util.List;
import java.util.Set;

public class ModModelProvider extends BlockStateProvider {
	private static final String PLACEHOLDER = "block/common/unfinished";

	public ModModelProvider(PackOutput output, ExistingFileHelper existingFiles) {
		super(output, YearEcho.MOD_ID, existingFiles);
	}

	private static void fuseWireBox(
			BlockModelBuilder model,
			float minX, float minY, float minZ,
			float maxX, float maxY, float maxZ) {
		model.element().from(minX, minY, minZ).to(maxX, maxY, maxZ)
				.allFaces((direction, face) -> face.texture("#wire").uvs(0, 0, 16, 16).tintindex(0));
	}

	private static void fuseWireArm(MultiPartBlockStateBuilder parts, EnumProperty<RedstoneSide> direction,
	                                int rotation, ModelFile arm, ModelFile climb) {
		parts.part().modelFile(arm).rotationY(rotation).addModel()
				.condition(FuseWireBlock.LIT, false).condition(direction, RedstoneSide.SIDE).end();
		parts.part().modelFile(climb).rotationY(rotation).addModel()
				.condition(FuseWireBlock.LIT, false).condition(direction, RedstoneSide.UP).end();
	}

	@Override
	protected void registerStatesAndModels() {
		simpleBlock(YearEchoBlocks.TRASH_BIN.get(), blockModel("tool/trash_bin"));
		horizontalBlock(YearEchoBlocks.DUSTPAN.get(), blockModel("tool/dustpan"));
		horizontalBlock(YearEchoBlocks.FIREWORK_RACK.get(), blockModel("firework/firework_rack"));
		horizontalBlock(YearEchoBlocks.FIREWORK_WORKBENCH.get(), blockModel("firework/firework_workbench"));
		registerFuseWireBlocks();

		registerItemModels();
		registerKitchen();
		registerFestivalBlocks();
	}

	private void registerKitchen() {
		for (var block : List.of(YearEchoBlocks.PICKLING_JAR, YearEchoBlocks.GRILL, YearEchoBlocks.DEEP_FRYER,
				YearEchoBlocks.WOK, YearEchoBlocks.CLAY_POT, YearEchoBlocks.PORCELAIN_BOWL,
				YearEchoBlocks.WOODEN_BOWL)) {
			simpleBlock(block.get(), blockModel("food/" + block.getId().getPath()));
		}

		var hearth = getMultipartBuilder(YearEchoBlocks.RURAL_HEARTH.get());
		for (Direction facing : Direction.Plane.HORIZONTAL) {
			int rotation = ((int) facing.toYRot() + 180) % 360;
			for (boolean lit : List.of(false, true)) {
				String model = lit ? "rural_hearth_lit" : "rural_hearth";
				hearth.part().modelFile(blockModel("food/" + model)).rotationY(rotation).addModel()
						.condition(BlockStateProperties.HORIZONTAL_FACING, facing).condition(BlockStateProperties.LIT, lit).end();
			}
			hearth.part().modelFile(blockModel("food/rural_hearth_lid")).rotationY(rotation).addModel()
					.condition(BlockStateProperties.HORIZONTAL_FACING, facing).condition(RuralHearthBlock.LID, true).end();
		}
	}

	private void registerFestivalBlocks() {
		simpleBlock(YearEchoBlocks.WHOLE_FISH.get(), blockModel("food/whole_fish_plate"));
		simpleBlock(YearEchoBlocks.RICE_CAKE.get(), blockModel("food/porcelain_plate"));
		simpleBlock(YearEchoBlocks.YUANXIAO_BOWL.get(), blockModel("food/porcelain_bowl"));
		simpleBlock(YearEchoBlocks.TANGYUAN_BOWL.get(), blockModel("food/porcelain_bowl"));
		simpleBlock(YearEchoBlocks.DRIED_RED_DATE.get(), blockModel("food/wooden_bowl"));
		simpleBlock(YearEchoBlocks.DUMPLING_PLATE.get(), blockModel("food/porcelain_plate"));
		simpleBlock(YearEchoBlocks.CIBA.get(), blockModel("food/ciba"));
		simpleBlock(YearEchoBlocks.LARGE_TANGYUAN_BOWL.get(), blockModel("food/porcelain_bowl"));
		simpleBlock(YearEchoBlocks.PULUO.get(), blockModel("food/porcelain_bowl"));
		simpleBlock(YearEchoBlocks.PITIER_MANGDA_SET.get(), blockModel("food/food_steamer"));
		simpleBlock(YearEchoBlocks.GEXI.get(), blockModel("food/porcelain_bowl"));
		simpleBlock(YearEchoBlocks.LANMAN.get(), blockModel("food/porcelain_bowl"));
		simpleBlock(YearEchoBlocks.QUQU_ER_SET.get(), blockModel("food/food_basket"));
		simpleBlock(YearEchoBlocks.YOUXIANG_SET.get(), blockModel("food/food_basket"));
		simpleBlock(YearEchoBlocks.SANZI_SET.get(), blockModel("food/food_basket"));
		simpleBlock(YearEchoBlocks.BABAO_TEA_SET.get(), blockModel("food/tea_pot"));
		simpleBlock(YearEchoBlocks.XUEGUAN_SOUP.get(), blockModel("food/porcelain_bowl"));
		simpleBlock(YearEchoBlocks.CHILI_BONE_SET.get(), blockModel("food/food_crock"));
		simpleBlock(YearEchoBlocks.GUIFENG_SOUP.get(), blockModel("food/porcelain_bowl"));
		simpleBlock(YearEchoBlocks.CHONG_TEA_SET.get(), blockModel("food/tea_pot"));
		simpleBlock(YearEchoBlocks.WANHUA_TEA_SET.get(), blockModel("food/tea_pot"));
		simpleBlock(YearEchoBlocks.MASHED_FISH.get(), blockModel("food/porcelain_plate"));
		simpleBlock(YearEchoBlocks.SOUR_FISH.get(), blockModel("food/porcelain_plate"));
		simpleBlock(YearEchoBlocks.STICKY_BEAN_BUN_SET.get(), blockModel("food/food_steamer"));
		simpleBlock(YearEchoBlocks.MAN_MEAT_SET.get(), blockModel("food/food_pot"));
		simpleBlock(YearEchoBlocks.AIJIGE_BO_SET.get(), blockModel("food/porcelain_plate"));
		simpleBlock(YearEchoBlocks.FOOD_STEAMER.get(), blockModel("food/food_steamer"));
		simpleBlock(YearEchoBlocks.FOOD_BASKET.get(), blockModel("food/food_basket"));
		simpleBlock(YearEchoBlocks.TEA_POT.get(), blockModel("food/tea_pot"));
		simpleBlock(YearEchoBlocks.FOOD_CROCK.get(), blockModel("food/food_crock"));
		simpleBlock(YearEchoBlocks.FOOD_POT.get(), blockModel("food/food_pot"));
		simpleBlock(YearEchoBlocks.SPRING_ROLL_PLATE.get(), blockModel("food/porcelain_plate"));
		simpleBlock(YearEchoBlocks.DUMPLINGS.get(), blockModel("food/porcelain_bowl"));
		simpleBlock(YearEchoBlocks.SAUCE_DISH.get(), blockModel("food/sauce_dish"));
		simpleBlock(YearEchoBlocks.SAUCE_DISH_WITH_SAUCE.get(), blockModel("food/sauce_dish"));
		simpleBlock(YearEchoBlocks.SAUCE_DISH_WITH_VINEGAR.get(), blockModel("food/sauce_dish"));
		simpleBlock(YearEchoBlocks.FRIED_RICE_CAKE.get(), blockModel("food/porcelain_plate"));
		simpleBlock(YearEchoBlocks.RICE_CAKE_WITH_SAUCE.get(), blockModel("food/porcelain_plate"));
		simpleBlock(YearEchoBlocks.FRIED_RICE_CAKE_WITH_SAUCE.get(), blockModel("food/porcelain_plate"));
		simpleBlock(YearEchoBlocks.KITCHEN_GOD_CANDY.get(), blockModel("food/sugar_melon_plate"));
		simpleBlock(YearEchoBlocks.LABA_GARLIC.get(), blockModel("food/porcelain_bowl"));
		simpleBlock(YearEchoBlocks.LABA_PORRIDGE.get(), blockModel("food/porcelain_bowl"));
		for (var dish : List.of(YearEchoBlocks.POON_CHOI)) {
			getVariantBuilder(dish.get()).forAllStates(state -> ConfiguredModel.builder()
					.modelFile(blockModel("food/" + dish.getId().getPath() + "_" + state.getValue(FeastBlock.SERVINGS))).build());
		}
		simpleBlock(YearEchoBlocks.PORCELAIN_PLATE.get(), blockModel("food/porcelain_plate"));
		simpleBlock(YearEchoBlocks.KITCHEN_GOD_ALTAR.get(), blockModel("decoration/kitchen_god_altar"));
		horizontalBlock(YearEchoBlocks.CAISHEN_STATUE.get(), blockModel("decoration/caishen_statue"));
		horizontalBlock(YearEchoBlocks.GUZHENG_STAND.get(), state ->
				blockModel(state.getValue(GuzhengStandBlock.HAS_GUZHENG) ? "decoration/guzheng_playing" : "decoration/guzheng_stand"));
		registerFixture(YearEchoBlocks.RED_LANTERN, "lantern_round");
		registerFixture(YearEchoBlocks.MEDIUM_RED_LANTERN, "lantern_round");
		registerFixture(YearEchoBlocks.LARGE_RED_LANTERN, "lantern_round");
		registerFixture(YearEchoBlocks.MEDIUM_FESTIVAL_LANTERN, "festival_lantern");
		registerFixture(YearEchoBlocks.LARGE_FESTIVAL_LANTERN, "festival_lantern");
		registerFixture(YearEchoBlocks.FESTIVAL_LANTERN, "festival_lantern");
		registerFixture(YearEchoBlocks.INCENSE_BURNER, "incense_burner");
		registerFixture(YearEchoBlocks.INCENSE, "incense");
	}

	private ModelFile blockModel(String path) {
		return models().getExistingFile(modLoc("block/" + path));
	}

	private void registerFixture(DeferredBlock<? extends Block> block, String particle) {
		var model = models().getBuilder("block/decoration/" + block.getId().getPath()).texture("particle", modLoc("block/decoration/" + particle));
		simpleBlock(block.get(), model);
	}

	private void registerFuseWireBlocks() {
		float inner = 8.0F - FuseWireBlock.MODEL_HALF_WIDTH;
		float outer = 8.0F + FuseWireBlock.MODEL_HALF_WIDTH;
		float base = FuseWireBlock.MODEL_BASE_Y;
		float top = base + FuseWireBlock.MODEL_HEIGHT;
		var center = fuseWireModel("center");
		fuseWireBox(center, inner, base, inner, outer, top, outer);
		var arm = fuseWireModel("arm");
		fuseWireBox(arm, inner, base, 0.0F, outer, top, inner);
		var climb = fuseWireModel("climb");
		fuseWireBox(climb, inner, base, 0.0F, outer, top, inner);
		fuseWireBox(climb, inner, top, 0.0F, outer, top + 16.0F, FuseWireBlock.MODEL_HEIGHT);
		var lit = fuseWireModel("lit");

		for (var block : new FuseWireBlock[]{YearEchoBlocks.GREEN_FUSE.get(), YearEchoBlocks.YELLOW_FUSE.get(), YearEchoBlocks.RED_FUSE.get(), YearEchoBlocks.WHITE_FUSE.get()}) {
			var parts = getMultipartBuilder(block);
			parts.part().modelFile(center).addModel().condition(FuseWireBlock.LIT, false).end();
			parts.part().modelFile(lit).addModel().condition(FuseWireBlock.LIT, true).end();
			fuseWireArm(parts, FuseWireBlock.NORTH, 0, arm, climb);
			fuseWireArm(parts, FuseWireBlock.EAST, 90, arm, climb);
			fuseWireArm(parts, FuseWireBlock.SOUTH, 180, arm, climb);
			fuseWireArm(parts, FuseWireBlock.WEST, 270, arm, climb);
		}
	}

	private BlockModelBuilder fuseWireModel(String part) {
		var texture = modLoc("block/firework/fuse_wire");
		return models().getBuilder("block/fuse_wire_" + part).ao(false)
				.texture("particle", texture).texture("wire", texture);
	}

	private void registerItemModels() {
		var instruments = Set.of(YearEchoItems.GUZHENG, YearEchoItems.DIZI, YearEchoItems.SUONA,
				YearEchoItems.DALUO, YearEchoItems.NAOBO, YearEchoItems.XIAOLUO, YearEchoItems.ERHU);
		var special = Set.of(YearEchoItems.GRAIN_SHOVEL, YearEchoItems.RED_LANTERN,
				YearEchoItems.FESTIVAL_LANTERN, YearEchoItems.INCENSE_BURNER);

		for (var item : YearEchoItems.ITEMS.getEntries()) {
			String path = item.getId().getPath();
			if (instruments.contains(item)) {
				itemModels().withExistingParent(path, modLoc("festival/instrument/" + path));
				continue;
			}
			if (special.contains(item)) {
				itemModels().withExistingParent(path, modLoc("item/" + ModGeoResources.path(path)));
				continue;
			}
			registerItemModel(path);
		}
	}

	private void registerItemModel(String path) {
		if (path.startsWith("firework_sparkler")) {
			ItemModelBuilder lit = heldModel(path + "_lit");
			heldModel(path).override().predicate(modLoc("lit"), 1.0F).model(lit).end();
			return;
		}
		switch (path) {
			case "firework_rack", "firework_workbench" -> itemModels().withExistingParent(path, modLoc("block/firework/" + path));
			case "firecracker_normal", "firecracker_large", "firecracker_snap", "firecracker_match",
					"firecracker_two_stage", "firecracker_chain", "big_red_firecracker" -> {
				String icon = path.equals("big_red_firecracker") ? "big_red" : path.replace("firecracker_", "");
				itemModels().withExistingParent(path, mcLoc("item/generated"))
						.texture("layer0", modLoc("item/" + ModGeoResources.path(path)))
						.override().predicate(modLoc("wrapped"), 1.0F)
						.model(new ModelFile.UncheckedModelFile(modLoc("item/wrapper/" + icon))).end();
			}
			case "yuanxiao_bowl", "tangyuan_bowl", "dried_red_date", "dumplings",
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
					"glutinous_rice", "garlic_scapes", "garlic", "corn", "ginger", "pine_nuts", "salt",
					"soy_sauce", "vinegar", "cooking_oil", "fermented_tofu", "sauce" -> itemModels()
					.withExistingParent(path, mcLoc("item/generated")).texture("layer0", modLoc("item/food/" + path));
			case "rolling_pin", "cleaver" -> itemModels().withExistingParent(path, mcLoc("item/handheld"))
					.texture("layer0", modLoc("item/food/" + path));
			case "pickling_jar", "grill", "deep_fryer", "wok", "clay_pot", "porcelain_bowl" ->
					itemModels().withExistingParent(path, modLoc("block/food/" + path));
			case "rural_hearth" -> itemModels().withExistingParent(path, modLoc("block/food/rural_hearth_covered"));
			case "incense" -> {
				var lit = heldModel(path + "_lit");
				heldModel(path).override().predicate(modLoc("lit"), 1.0F).model(lit).end();
			}
			case "golden_snake_score" -> itemModels().withExistingParent(path, mcLoc("item/generated"))
					.texture("layer0", modLoc("item/ensemble_score"));
			case "red_envelope" -> registerEnvelope(path);
			case "oak_rocket_chair", "bamboo_rocket_chair" -> itemModels().withExistingParent(path, modLoc("item/firework/rocket_chair"))
					.texture("particle", mcLoc(path.equals("oak_rocket_chair") ? "block/oak_planks" : "block/bamboo_planks"));
			case "dustpan", "trash_bin" -> itemModels().withExistingParent(path, modLoc("block/tool/" + path));
			case "writing_brush" -> itemModels().withExistingParent(path, modLoc("item/tool/writing_brush_handheld"))
					.texture("layer0", modLoc("item/tool/" + path));
			case "broom" -> heldModel(path);
			case "medium_red_lantern", "large_red_lantern" -> itemModels().withExistingParent(path, modLoc("item/decoration/red_lantern"));
			case "medium_festival_lantern", "large_festival_lantern" -> itemModels().withExistingParent(path, modLoc("item/decoration/festival_lantern"));
			default -> {
				var texture = modLoc("item/" + ModGeoResources.path(path));
				itemModels().withExistingParent(path, mcLoc("item/generated"))
						.texture("layer0", itemModels().existingFileHelper.exists(texture, ModelProvider.TEXTURE) ? texture : modLoc(PLACEHOLDER));
			}
		}
	}

	private void registerEnvelope(String path) {
		var sealed = itemModels().withExistingParent("red_envelope_sealed", mcLoc("item/generated"))
				.texture("layer0", modLoc("item/tradition/red_envelope_sealed"));
		itemModels().withExistingParent(path, mcLoc("item/generated"))
				.texture("layer0", modLoc("item/tradition/red_envelope_open"))
				.override().predicate(modLoc("sealed"), 1.0F).model(sealed).end();
	}

	private ItemModelBuilder heldModel(String name) {
		var models = itemModels();
		String path = ModGeoResources.path(name);
		return models.getBuilder(name).guiLight(BlockModel.GuiLight.FRONT)
				.texture("particle", modLoc("item/" + path))
				.customLoader(SeparateTransformsModelBuilder::begin)
				.base(models.nested().parent(models.getExistingFile(modLoc("item/" + path))))
				.perspective(ItemDisplayContext.GUI, models.nested().parent(models.getExistingFile(modLoc("item/gui/" + path))))
				.end();
	}
}
