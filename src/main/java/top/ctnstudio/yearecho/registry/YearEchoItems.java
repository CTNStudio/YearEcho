package top.ctnstudio.yearecho.registry;

import top.ctnstudio.yearecho.world.block.crop.IngredientCrops;
import top.ctnstudio.yearecho.world.block.decoration.WindowCutout;
import top.ctnstudio.yearecho.world.item.festival.RawDumplingItem;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.item.DyeColor;
import top.ctnstudio.yearecho.common.item.instrument.InstrumentItem;
import top.ctnstudio.yearecho.common.item.instrument.SheetMusicItem;
import top.ctnstudio.yearecho.common.item.instrument.EnsembleScoreItem;
import top.ctnstudio.yearecho.common.music.GoldenSnakeScore;
import top.ctnstudio.yearecho.common.music.InstrumentType;
import top.ctnstudio.yearecho.world.item.firecracker.LargeFirecrackerItem;
import top.ctnstudio.yearecho.world.item.firecracker.FirecrackerChainItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.world.block.decoration.ClusterLantern;
import top.ctnstudio.yearecho.world.item.decoration.IncenseItem;
import top.ctnstudio.yearecho.world.item.decoration.PaperItem;
import top.ctnstudio.yearecho.world.item.firework.LongFireworkTubeItem;
import top.ctnstudio.yearecho.world.item.granular.GrainTool;
import top.ctnstudio.yearecho.world.item.firework.RocketChairItem;
import top.ctnstudio.yearecho.world.item.festival.FestivalGuideItem;
import top.ctnstudio.yearecho.world.item.festival.FestivalPerformanceItem;
import top.ctnstudio.yearecho.world.item.festival.LanternRiddleItem;
import top.ctnstudio.yearecho.world.item.festival.RedEnvelopeItem;
import top.ctnstudio.yearecho.world.item.festival.ReunionFoodItem;
import top.ctnstudio.yearecho.world.item.firecracker.BigRedFirecrackerItem;
import top.ctnstudio.yearecho.world.item.firecracker.FirecrackerItem;
import top.ctnstudio.yearecho.world.item.firecracker.FirecrackerPropItem;
import top.ctnstudio.yearecho.world.item.firecracker.IronBasinItem;
import top.ctnstudio.yearecho.world.item.firecracker.LighterItem;
import top.ctnstudio.yearecho.world.item.firecracker.SnapCrackerItem;
import top.ctnstudio.yearecho.world.item.firecracker.SparklerItem;

public class YearEchoItems {
	public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(YearEcho.MOD_ID);

	public static final DeferredItem<FirecrackerItem> FIRECRACKER_NORMAL = ITEMS.register("firecracker_normal",
			id -> new FirecrackerItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id))));
	public static final DeferredItem<FirecrackerItem> FIRECRACKER_MATCH = ITEMS.register("firecracker_match",
			id -> new FirecrackerItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id))));
	public static final DeferredItem<FirecrackerPropItem> FIRECRACKER_TWO_STAGE = ITEMS.register("firecracker_two_stage",
			id -> new FirecrackerPropItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id))));
	public static final DeferredItem<SnapCrackerItem> FIRECRACKER_SNAP =
			ITEMS.register("firecracker_snap", id -> new SnapCrackerItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id))));
	public static final DeferredItem<SparklerItem> FIREWORK_SPARKLER =
			sparkler("firework_sparkler", DyeColor.WHITE);
	public static final Map<DyeColor, DeferredItem<SparklerItem>> SPARKLERS = sparklers();

	public static final DeferredItem<FirecrackerPropItem> FIREWORK_TUBE_NORMAL = ITEMS.register("firework_tube_normal",
			id -> new FirecrackerPropItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id))));
	public static final DeferredItem<FirecrackerPropItem> FIREWORK_TUBE_LARGE = ITEMS.register("firework_tube_large",
			id -> new FirecrackerPropItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id))));
	public static final DeferredItem<RocketChairItem> OAK_ROCKET_CHAIR =
			ITEMS.register("oak_rocket_chair", id -> new RocketChairItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)), false));
	public static final DeferredItem<RocketChairItem> BAMBOO_ROCKET_CHAIR =
			ITEMS.register("bamboo_rocket_chair", id -> new RocketChairItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)), true));
	public static final DeferredItem<BigRedFirecrackerItem> BIG_RED_FIRECRACKER =
			ITEMS.register("big_red_firecracker", id -> new BigRedFirecrackerItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id))));
	public static final DeferredItem<IronBasinItem> IRON_BASIN = ITEMS.register(
			"iron_basin", id -> new IronBasinItem(new Item.Properties().stacksTo(64).setId(ResourceKey.create(Registries.ITEM, id))));
	public static final DeferredItem<LighterItem> LIGHTER = ITEMS.register(
			"lighter",
			id -> new LighterItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id))));
	public static final DeferredItem<FirecrackerChainItem> FIRECRACKER_CHAIN = ITEMS.register("firecracker_chain",
			id -> new FirecrackerChainItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id))));
	public static final DeferredItem<BlockItem> GREEN_FUSE = ITEMS.registerSimpleBlockItem(YearEchoBlocks.GREEN_FUSE);
	public static final DeferredItem<BlockItem> YELLOW_FUSE = ITEMS.registerSimpleBlockItem(YearEchoBlocks.YELLOW_FUSE);
	public static final DeferredItem<BlockItem> RED_FUSE = ITEMS.registerSimpleBlockItem(YearEchoBlocks.RED_FUSE);
	public static final DeferredItem<BlockItem> WHITE_FUSE = ITEMS.registerSimpleBlockItem(YearEchoBlocks.WHITE_FUSE);

	public static final DeferredItem<FestivalGuideItem> FESTIVAL_GUIDE =
			ITEMS.register("festival_guide", id -> new FestivalGuideItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1)));
	public static final DeferredItem<Item> GLUTINOUS_RICE = ITEMS.registerItem("glutinous_rice",
			props -> IngredientCrops.seed(IngredientCrops.RICE.get(), props));
	public static final DeferredItem<Item> GARLIC_SCAPES = ITEMS.registerSimpleItem("garlic_scapes");
	public static final DeferredItem<Item> GARLIC = ITEMS.registerItem("garlic",
			props -> IngredientCrops.seed(IngredientCrops.GARLIC.get(), props));
	public static final DeferredItem<Item> CORN = ITEMS.registerItem("corn",
			props -> IngredientCrops.seed(IngredientCrops.CORN.get(), props));
	public static final DeferredItem<Item> GINGER = ITEMS.registerItem("ginger",
			props -> IngredientCrops.seed(IngredientCrops.GINGER.get(), props));
	public static final DeferredItem<Item> PINE_NUTS = ITEMS.registerSimpleItem("pine_nuts");
	public static final DeferredItem<Item> SALT = ITEMS.registerSimpleItem("salt");
	public static final DeferredItem<Item> SOY_SAUCE = ITEMS.registerSimpleItem("soy_sauce");
	public static final DeferredItem<Item> VINEGAR = ITEMS.registerSimpleItem("vinegar", properties -> properties.craftRemainder(Items.GLASS_BOTTLE));
	public static final DeferredItem<Item> COOKING_OIL = ITEMS.registerSimpleItem("cooking_oil");
	public static final DeferredItem<Item> FERMENTED_TOFU = ITEMS.registerSimpleItem("fermented_tofu");
	public static final DeferredItem<Item> SAUCE = ITEMS.registerSimpleItem("sauce");
	public static final DeferredItem<Item> ROLLING_PIN = ITEMS.registerSimpleItem("rolling_pin");
	public static final DeferredItem<Item> CLEAVER = ITEMS.registerSimpleItem("cleaver");
	public static final DeferredItem<BlockItem> PICKLING_JAR = ITEMS.registerSimpleBlockItem(YearEchoBlocks.PICKLING_JAR);
	public static final DeferredItem<BlockItem> GRILL = ITEMS.registerSimpleBlockItem(YearEchoBlocks.GRILL);
	public static final DeferredItem<BlockItem> DEEP_FRYER = ITEMS.registerSimpleBlockItem(YearEchoBlocks.DEEP_FRYER);
	public static final DeferredItem<BlockItem> WOK = ITEMS.registerSimpleBlockItem(YearEchoBlocks.WOK);
	public static final DeferredItem<BlockItem> CLAY_POT = ITEMS.registerSimpleBlockItem(YearEchoBlocks.CLAY_POT);
	public static final DeferredItem<BlockItem> PORCELAIN_BOWL = ITEMS.registerSimpleBlockItem(YearEchoBlocks.PORCELAIN_BOWL);
	public static final DeferredItem<BlockItem> RURAL_HEARTH = ITEMS.registerSimpleBlockItem(YearEchoBlocks.RURAL_HEARTH);

	public static final DeferredItem<Item> LABA_PORRIDGE = ITEMS.registerSimpleItem("laba_porridge");
	public static final DeferredItem<Item> LABA_GARLIC = ITEMS.registerSimpleItem("laba_garlic");
	public static final DeferredItem<Item> KITCHEN_GOD_CANDY =
			ITEMS.register("kitchen_god_candy", id -> new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id))));

	public static final DeferredItem<Item> FIRECRACKER_LARGE = ITEMS.register("firecracker_large", id -> new LargeFirecrackerItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id))));
	public static final DeferredItem<Item> SKY_MONKEY =
			ITEMS.register("sky_monkey", id -> new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id))));
	public static final DeferredItem<GrainTool> BROOM = ITEMS.registerItem("broom", GrainTool::new, properties -> properties.stacksTo(1));
	public static final DeferredItem<GrainTool> GRAIN_SHOVEL = ITEMS.registerItem("grain_shovel", GrainTool::new, properties -> properties.stacksTo(1));
	public static final DeferredItem<GrainTool> DUSTPAN = ITEMS.registerItem("dustpan", GrainTool::new, properties -> properties.stacksTo(1));
	public static final DeferredItem<Item> RED_PAPER = ITEMS.registerSimpleItem("red_paper");
	public static final DeferredItem<Item> FIREWORK_BLUEPRINT = ITEMS.registerSimpleItem("firework_blueprint");
	public static final DeferredItem<Item> TEA_LEAF = ITEMS.registerSimpleItem("tea_leaf");
	public static final DeferredItem<Item> TEA_CUTTING = ITEMS.registerItem("tea_cutting",
			props -> IngredientCrops.seed(IngredientCrops.TEA.get(), props));
	public static final DeferredItem<Item> WRITING_BRUSH = ITEMS.registerSimpleItem("writing_brush");
	public static final DeferredItem<InstrumentItem> GUZHENG = instrument(InstrumentType.GUZHENG);
	public static final DeferredItem<InstrumentItem> ERHU = instrument(InstrumentType.ERHU);
	public static final DeferredItem<InstrumentItem> XIAOLUO = instrument(InstrumentType.XIAOLUO);
	public static final DeferredItem<InstrumentItem> DIZI = instrument(InstrumentType.DIZI);
	public static final DeferredItem<InstrumentItem> SUONA = instrument(InstrumentType.SUONA);
	public static final DeferredItem<InstrumentItem> DALUO = instrument(InstrumentType.DALUO);
	public static final DeferredItem<InstrumentItem> NAOBO = instrument(InstrumentType.NAOBO);
	public static final DeferredItem<SheetMusicItem> SHEET_MUSIC = ITEMS.register("sheet_music", id -> new SheetMusicItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1)));
	public static final DeferredItem<EnsembleScoreItem> GOLDEN_SNAKE_SCORE = ITEMS.register("golden_snake_score",
			id -> new EnsembleScoreItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1), GoldenSnakeScore.create()));
	public static final DeferredItem<EnsembleScoreItem> ENSEMBLE_SCORE = ITEMS.register("ensemble_score", id -> new EnsembleScoreItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1)));
	public static final DeferredItem<Item> DUMPLING = dish("dumpling", 2, 0.6F);
	public static final DeferredItem<Item> CANDY = dish("candy", 1, 0.1F);
	public static final DeferredItem<Item> RED_DATE = dish("red_date", 2, 0.3F);
	public static final DeferredItem<Item> TANGYUAN = dish("tangyuan", 4, 0.6F, Items.BOWL);
	public static final DeferredItem<Item> YUANXIAO = dish("yuanxiao", 6, 0.6F);
	public static final DeferredItem<Item> LANTERN_RIDDLE = ITEMS.register("lantern_riddle",
			id -> new LanternRiddleItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1)));
	public static final DeferredItem<Item> IRON_FLOWER = ITEMS.register("iron_flower",
			id -> new FestivalPerformanceItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1)));
	public static final DeferredItem<Item> DRAGON_DANCE = ITEMS.register("dragon_dance",
			id -> new FestivalPerformanceItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1)));
	public static final DeferredItem<Item> LION_DANCE = ITEMS.register("lion_dance",
			id -> new FestivalPerformanceItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1)));
	public static final DeferredItem<Item> RED_ENVELOPE = ITEMS.register("red_envelope", id -> new RedEnvelopeItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id))));
	public static final DeferredItem<Item> RAW_DUMPLING = ITEMS.register("raw_dumpling", id -> new RawDumplingItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id))));
	public static final DeferredItem<Item> COPPER_COIN = ITEMS.registerSimpleItem("copper_coin");
	public static final DeferredItem<Item> GOLD_INGOT_SYCEE = ITEMS.registerSimpleItem("gold_ingot_sycee");
	public static final DeferredItem<Item> LUCKY_MONEY = ITEMS.register("lucky_money", id -> new RedEnvelopeItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id))));
	public static final DeferredItem<Item> LION_DANCE_TOKEN = ITEMS.registerSimpleItem("lion_dance_token");
	public static final DeferredItem<Item> GRANDMAS_PICKLED_GREENS = dish("grandmas_pickled_greens", 5, 0.5F);
	public static final DeferredItem<Item> BEIJING_SAUCE_PORK = dish("beijing_sauce_pork", 8, 0.8F);
	public static final DeferredItem<Item> PINE_NUT_CORN = dish("pine_nut_corn", 5, 0.5F);
	public static final DeferredItem<Item> GINGER_COLA = dish("ginger_cola", 3, 0.3F);
	public static final DeferredItem<Item> BRAISED_LIONS_HEAD = dish("braised_lions_head", 5, 0.8F);
	public static final DeferredItem<Item> CANDIED_SWEET_POTATO = dish("candied_sweet_potato", 5, 0.5F);
	public static final DeferredItem<Item> LANGFANG_PORK_GARLIC_SCAPES = dish("langfang_pork_garlic_scapes", 7, 0.7F);
	public static final DeferredItem<Item> BAODING_BRAISED_CHICKEN = dish("baoding_braised_chicken", 9, 0.8F);
	public static final DeferredItem<Item> CRISPY_PORK = dish("crispy_pork", 6, 0.7F);
	public static final DeferredItem<Item> JIANFU_PORK = dish("jianfu_pork", 8, 0.8F);
	public static final DeferredItem<Item> ROAST_CHICKEN = dish("roast_chicken", 8, 0.8F);

	public static final DeferredItem<BlockItem> FIREWORK_RACK = ITEMS.registerSimpleBlockItem(YearEchoBlocks.FIREWORK_RACK);
	public static final DeferredItem<BlockItem> FIREWORK_WORKBENCH = ITEMS.registerSimpleBlockItem(YearEchoBlocks.FIREWORK_WORKBENCH);
	public static final DeferredItem<LongFireworkTubeItem> FIREWORK_TUBE_LONG =
			ITEMS.register("firework_tube_long", id -> new LongFireworkTubeItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id))));
	public static final DeferredItem<BlockItem> RED_LANTERN = lanternItem(YearEchoBlocks.RED_LANTERN);
	public static final DeferredItem<BlockItem> INCENSE_BURNER = ITEMS.registerSimpleBlockItem(YearEchoBlocks.INCENSE_BURNER);
	public static final DeferredItem<IncenseItem> INCENSE = ITEMS.register(
			YearEchoBlocks.INCENSE.getId().getPath(), id -> new IncenseItem(YearEchoBlocks.INCENSE.get(),
					new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).useBlockDescriptionPrefix()));
	public static final DeferredItem<BlockItem> PAPER_CUT = ITEMS.register("paper_cut", id -> new WindowCutout.Placement(YearEchoBlocks.PAPER_CUT.get(),
			new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id))));
	public static final DeferredItem<BlockItem> VERTICAL_COUPLET = paperItem(YearEchoBlocks.VERTICAL_COUPLET);
	public static final DeferredItem<BlockItem> COUPLET_BANNER = paperItem(YearEchoBlocks.COUPLET_BANNER);
	public static final DeferredItem<BlockItem> FU = paperItem(YearEchoBlocks.FU);
	public static final DeferredItem<BlockItem> DIAMOND_PAINTING = paperItem(YearEchoBlocks.DIAMOND_PAINTING);
	public static final DeferredItem<BlockItem> QIN_QIONG_PRINT = paperItem(YearEchoBlocks.QIN_QIONG_PRINT);
	public static final DeferredItem<BlockItem> YUCHI_GONG_PRINT = paperItem(YearEchoBlocks.YUCHI_GONG_PRINT);
	public static final DeferredItem<BlockItem> ZHONG_KUI_PRINT = paperItem(YearEchoBlocks.ZHONG_KUI_PRINT);
	public static final DeferredItem<BlockItem> CAISHEN_PRINT = paperItem(YearEchoBlocks.CAISHEN_PRINT);
	public static final DeferredItem<BlockItem> PORCELAIN_PLATE = ITEMS.registerSimpleBlockItem(YearEchoBlocks.PORCELAIN_PLATE);
	public static final DeferredItem<BlockItem> WHOLE_FISH = ITEMS.registerSimpleBlockItem(YearEchoBlocks.WHOLE_FISH);
	public static final DeferredItem<BlockItem> POON_CHOI = ITEMS.registerSimpleBlockItem(YearEchoBlocks.POON_CHOI);
	public static final DeferredItem<BlockItem> RICE_CAKE = ITEMS.register("rice_cake",
			id -> new BlockItem(YearEchoBlocks.RICE_CAKE.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(16)));
	public static final DeferredItem<BlockItem> DRIED_RED_DATE = ITEMS.registerSimpleBlockItem(YearEchoBlocks.DRIED_RED_DATE);
	public static final DeferredItem<BlockItem> DUMPLING_PLATE = ITEMS.register("dumpling_plate",
			id -> new BlockItem(YearEchoBlocks.DUMPLING_PLATE.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1)));
	public static final DeferredItem<BlockItem> CIBA = ITEMS.register("ciba",
			id -> new top.ctnstudio.yearecho.food.EdibleDish(YearEchoBlocks.CIBA.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(8).food(new FoodProperties.Builder().nutrition(8).saturationModifier(0.6F).build())));
	public static final DeferredItem<BlockItem> LARGE_TANGYUAN_BOWL = ITEMS.register("large_tangyuan_bowl",
			id -> new BlockItem(YearEchoBlocks.LARGE_TANGYUAN_BOWL.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1)));
	public static final DeferredItem<BlockItem> PULUO = ITEMS.register("puluo",
			id -> new top.ctnstudio.yearecho.food.EdibleDish(YearEchoBlocks.PULUO.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1).food(new FoodProperties.Builder().nutrition(17).saturationModifier(0.6F).build())));
	public static final DeferredItem<Item> PITIER_MANGDA = dish("pitier_mangda", 3, 0.6F);
	public static final DeferredItem<BlockItem> PITIER_MANGDA_SET = ITEMS.register("pitier_mangda_set",
			id -> new BlockItem(YearEchoBlocks.PITIER_MANGDA_SET.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1)));
	public static final DeferredItem<BlockItem> GEXI = ITEMS.register("gexi",
			id -> new top.ctnstudio.yearecho.food.EdibleDish(YearEchoBlocks.GEXI.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1).food(new FoodProperties.Builder().nutrition(15).saturationModifier(0.6F).build())));
	public static final DeferredItem<BlockItem> LANMAN = ITEMS.register("lanman",
			id -> new top.ctnstudio.yearecho.food.EdibleDish(YearEchoBlocks.LANMAN.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1).food(new FoodProperties.Builder().nutrition(14).saturationModifier(0.6F).build())));
	public static final DeferredItem<Item> QUQU_ER = dish("ququ_er", 5, 0.6F);
	public static final DeferredItem<BlockItem> QUQU_ER_SET = ITEMS.register("ququ_er_set",
			id -> new BlockItem(YearEchoBlocks.QUQU_ER_SET.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1)));
	public static final DeferredItem<Item> YOUXIANG = dish("youxiang", 6, 0.6F);
	public static final DeferredItem<BlockItem> YOUXIANG_SET = ITEMS.register("youxiang_set",
			id -> new BlockItem(YearEchoBlocks.YOUXIANG_SET.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1)));
	public static final DeferredItem<Item> SANZI = dish("sanzi", 3, 0.6F);
	public static final DeferredItem<BlockItem> SANZI_SET = ITEMS.register("sanzi_set",
			id -> new BlockItem(YearEchoBlocks.SANZI_SET.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1)));
	public static final DeferredItem<Item> BABAO_TEA = dish("babao_tea", 2, 0.6F);
	public static final DeferredItem<BlockItem> BABAO_TEA_SET = ITEMS.register("babao_tea_set",
			id -> new BlockItem(YearEchoBlocks.BABAO_TEA_SET.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1)));
	public static final DeferredItem<BlockItem> XUEGUAN_SOUP = ITEMS.register("xueguan_soup",
			id -> new top.ctnstudio.yearecho.food.EdibleDish(YearEchoBlocks.XUEGUAN_SOUP.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1).food(new FoodProperties.Builder().nutrition(8).saturationModifier(0.6F).build())));
	public static final DeferredItem<Item> CHILI_BONE = dish("chili_bone", 10, 0.6F);
	public static final DeferredItem<BlockItem> CHILI_BONE_SET = ITEMS.register("chili_bone_set",
			id -> new BlockItem(YearEchoBlocks.CHILI_BONE_SET.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1)));
	public static final DeferredItem<BlockItem> GUIFENG_SOUP = ITEMS.register("guifeng_soup",
			id -> new top.ctnstudio.yearecho.food.EdibleDish(YearEchoBlocks.GUIFENG_SOUP.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1).food(new FoodProperties.Builder().nutrition(7).saturationModifier(0.6F).build())));
	public static final DeferredItem<Item> MIANCAI_BA = dish("miancai_ba", 8, 0.6F);
	public static final DeferredItem<Item> CHONG_TEA = dish("chong_tea", 0, 0.6F);
	public static final DeferredItem<BlockItem> CHONG_TEA_SET = ITEMS.register("chong_tea_set",
			id -> new BlockItem(YearEchoBlocks.CHONG_TEA_SET.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1)));
	public static final DeferredItem<Item> WANHUA_TEA = dish("wanhua_tea", 2, 0.6F);
	public static final DeferredItem<BlockItem> WANHUA_TEA_SET = ITEMS.register("wanhua_tea_set",
			id -> new BlockItem(YearEchoBlocks.WANHUA_TEA_SET.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1)));
	public static final DeferredItem<BlockItem> MASHED_FISH = ITEMS.register("mashed_fish",
			id -> new top.ctnstudio.yearecho.food.EdibleDish(YearEchoBlocks.MASHED_FISH.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1).food(new FoodProperties.Builder().nutrition(12).saturationModifier(0.6F).build())));
	public static final DeferredItem<BlockItem> SOUR_FISH = ITEMS.register("sour_fish",
			id -> new top.ctnstudio.yearecho.food.EdibleDish(YearEchoBlocks.SOUR_FISH.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1).food(new FoodProperties.Builder().nutrition(13).saturationModifier(0.6F).build())));
	public static final DeferredItem<Item> STICKY_BEAN_BUN = dish("sticky_bean_bun", 2, 0.6F);
	public static final DeferredItem<BlockItem> STICKY_BEAN_BUN_SET = ITEMS.register("sticky_bean_bun_set",
			id -> new BlockItem(YearEchoBlocks.STICKY_BEAN_BUN_SET.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1)));
	public static final DeferredItem<Item> MAN_MEAT = dish("man_meat", 11, 0.6F);
	public static final DeferredItem<BlockItem> MAN_MEAT_SET = ITEMS.register("man_meat_set",
			id -> new BlockItem(YearEchoBlocks.MAN_MEAT_SET.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1)));
	public static final DeferredItem<Item> SPRING_ROLL = dish("spring_roll", 4, 0.6F);
	public static final DeferredItem<BlockItem> SPRING_ROLL_PLATE = ITEMS.register("spring_roll_plate",
			id -> new BlockItem(YearEchoBlocks.SPRING_ROLL_PLATE.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1)));
	public static final DeferredItem<Item> AIJIGE_BO = dish("aijige_bo", 4, 0.6F);
	public static final DeferredItem<BlockItem> AIJIGE_BO_SET = ITEMS.register("aijige_bo_set",
			id -> new BlockItem(YearEchoBlocks.AIJIGE_BO_SET.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1)));
	public static final DeferredItem<BlockItem> FOOD_STEAMER = ITEMS.register("food_steamer",
			id -> new BlockItem(YearEchoBlocks.FOOD_STEAMER.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(16)));
	public static final DeferredItem<BlockItem> FOOD_BASKET = ITEMS.register("food_basket",
			id -> new BlockItem(YearEchoBlocks.FOOD_BASKET.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(16)));
	public static final DeferredItem<BlockItem> TEA_POT = ITEMS.register("tea_pot",
			id -> new BlockItem(YearEchoBlocks.TEA_POT.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(16)));
	public static final DeferredItem<BlockItem> FOOD_CROCK = ITEMS.register("food_crock",
			id -> new BlockItem(YearEchoBlocks.FOOD_CROCK.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(16)));
	public static final DeferredItem<BlockItem> FOOD_POT = ITEMS.register("food_pot",
			id -> new BlockItem(YearEchoBlocks.FOOD_POT.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(16)));
	public static final DeferredItem<BlockItem> DUMPLINGS = ITEMS.register("dumplings",
			id -> new BlockItem(YearEchoBlocks.DUMPLINGS.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1)));
	public static final DeferredItem<BlockItem> SAUCE_DISH = ITEMS.registerSimpleBlockItem(YearEchoBlocks.SAUCE_DISH);
	public static final DeferredItem<BlockItem> SAUCE_DISH_WITH_SAUCE = ITEMS.registerSimpleBlockItem(YearEchoBlocks.SAUCE_DISH_WITH_SAUCE);
	public static final DeferredItem<BlockItem> SAUCE_DISH_WITH_VINEGAR = ITEMS.registerSimpleBlockItem(YearEchoBlocks.SAUCE_DISH_WITH_VINEGAR);
	public static final DeferredItem<BlockItem> YUANXIAO_BOWL = ITEMS.registerSimpleBlockItem(YearEchoBlocks.YUANXIAO_BOWL);
	public static final DeferredItem<BlockItem> TANGYUAN_BOWL = ITEMS.register("tangyuan_bowl",
			id -> new BlockItem(YearEchoBlocks.TANGYUAN_BOWL.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1)));
	public static final DeferredItem<BlockItem> FRIED_RICE_CAKE = ITEMS.register("fried_rice_cake",
			id -> new BlockItem(YearEchoBlocks.FRIED_RICE_CAKE.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(16)));
	public static final DeferredItem<BlockItem> RICE_CAKE_WITH_SAUCE = ITEMS.register("rice_cake_with_sauce",
			id -> new BlockItem(YearEchoBlocks.RICE_CAKE_WITH_SAUCE.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(16)));
	public static final DeferredItem<BlockItem> FRIED_RICE_CAKE_WITH_SAUCE = ITEMS.register("fried_rice_cake_with_sauce",
			id -> new BlockItem(YearEchoBlocks.FRIED_RICE_CAKE_WITH_SAUCE.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(16)));
	public static final DeferredItem<BlockItem> KITCHEN_GOD_ALTAR = ITEMS.registerSimpleBlockItem(YearEchoBlocks.KITCHEN_GOD_ALTAR);
	public static final DeferredItem<BlockItem> CAISHEN_STATUE = ITEMS.registerSimpleBlockItem(YearEchoBlocks.CAISHEN_STATUE);
	public static final DeferredItem<BlockItem> GUZHENG_STAND = ITEMS.registerSimpleBlockItem(YearEchoBlocks.GUZHENG_STAND);
	public static final DeferredItem<BlockItem> FESTIVAL_LANTERN = lanternItem(YearEchoBlocks.FESTIVAL_LANTERN);
	public static final DeferredItem<BlockItem> MEDIUM_RED_LANTERN = lanternItem(YearEchoBlocks.MEDIUM_RED_LANTERN);
	public static final DeferredItem<BlockItem> LARGE_RED_LANTERN = lanternItem(YearEchoBlocks.LARGE_RED_LANTERN);
	public static final DeferredItem<BlockItem> MEDIUM_FESTIVAL_LANTERN = lanternItem(YearEchoBlocks.MEDIUM_FESTIVAL_LANTERN);
	public static final DeferredItem<BlockItem> LARGE_FESTIVAL_LANTERN = lanternItem(YearEchoBlocks.LARGE_FESTIVAL_LANTERN);

	private static DeferredItem<SparklerItem> sparkler(String name, DyeColor color) {
		return ITEMS.register(name, id -> new SparklerItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)), color));
	}

	private static Map<DyeColor, DeferredItem<SparklerItem>> sparklers() {
		var items = new EnumMap<DyeColor, DeferredItem<SparklerItem>>(DyeColor.class);
		for (var color : DyeColor.values()) {
			items.put(color, color == DyeColor.WHITE ? FIREWORK_SPARKLER : sparkler("firework_sparkler_" + color.getName(), color));
		}
		return Collections.unmodifiableMap(items);
	}

	private static DeferredItem<Item> dish(String name, int nutrition, float saturation) {
		return dish(name, nutrition, saturation, null);
	}

	private static DeferredItem<Item> dish(String name, int nutrition, float saturation, @Nullable Item container) {
		return ITEMS.register(name, id -> {
			var food = new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).alwaysEdible();
			var properties = new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(switch (name) {
				case "dumpling" -> 20;
				case "tangyuan", "miancai_ba", "spring_roll" -> 8;
				default -> 16;
			});
			if (container != null) { properties.usingConvertsTo(container); }
			if (container == Items.GLASS_BOTTLE) { properties.food(food.build(), Consumables.DEFAULT_DRINK); }
			else { properties.food(food.build()); }
			return new ReunionFoodItem(properties);
		});
	}

	private static DeferredItem<BlockItem> lanternItem(DeferredBlock<? extends Block> block) {
		return ITEMS.register(block.getId().getPath(), id -> new ClusterLantern.Placement(block.get(),
				new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).useBlockDescriptionPrefix()));
	}

	private static DeferredItem<BlockItem> paperItem(DeferredBlock<? extends Block> block) {
		return ITEMS.register(block.getId().getPath(), id -> new PaperItem(block.get(),
				new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).useBlockDescriptionPrefix()));
	}

	private static DeferredItem<InstrumentItem> instrument(InstrumentType type) {
		return ITEMS.register(type.id(), id -> new InstrumentItem(type, new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1)));
	}
}
