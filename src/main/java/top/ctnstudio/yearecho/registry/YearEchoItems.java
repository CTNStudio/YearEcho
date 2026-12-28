package top.ctnstudio.yearecho.registry;

import top.ctnstudio.yearecho.common.item.instrument.InstrumentItem;
import top.ctnstudio.yearecho.common.item.instrument.SheetMusicItem;
import top.ctnstudio.yearecho.common.item.instrument.EnsembleScoreItem;
import top.ctnstudio.yearecho.common.music.GoldenSnakeScore;
import top.ctnstudio.yearecho.common.music.InstrumentType;
import top.ctnstudio.yearecho.world.item.firecracker.LargeFirecrackerItem;
import top.ctnstudio.yearecho.world.item.firecracker.FirecrackerChainItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.world.block.decoration.ClusterLantern;
import top.ctnstudio.yearecho.world.item.decoration.IncenseItem;
import top.ctnstudio.yearecho.world.item.decoration.PaperItem;
import top.ctnstudio.yearecho.world.item.firework.LongFireworkTubeItem;
import top.ctnstudio.yearecho.world.item.granular.GrainTool;
import top.ctnstudio.yearecho.world.item.firework.RocketChairItem;
import top.ctnstudio.yearecho.world.item.festival.FestivalFoodItem;
import top.ctnstudio.yearecho.world.item.festival.FestivalGuideItem;
import top.ctnstudio.yearecho.world.item.festival.FestivalPerformanceItem;
import top.ctnstudio.yearecho.world.item.festival.LanternRiddleItem;
import top.ctnstudio.yearecho.world.item.festival.RedEnvelopeItem;
import top.ctnstudio.yearecho.world.item.festival.ReunionFoodItem;
import top.ctnstudio.yearecho.world.item.festival.SkyMonkeyItem;
import top.ctnstudio.yearecho.world.item.firecracker.BigRedFirecrackerItem;
import top.ctnstudio.yearecho.world.item.firecracker.FirecrackerItem;
import top.ctnstudio.yearecho.world.item.firecracker.FirecrackerPropItem;
import top.ctnstudio.yearecho.world.item.firecracker.IronBasinItem;
import top.ctnstudio.yearecho.world.item.firecracker.LighterItem;
import top.ctnstudio.yearecho.world.item.firecracker.SnapCrackerItem;
import top.ctnstudio.yearecho.world.item.firecracker.SparklerItem;

public class YearEchoItems {
	public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, YearEcho.MOD_ID);

	public static final RegistryObject<FirecrackerItem> FIRECRACKER_NORMAL = ITEMS.register("firecracker_normal",
			() -> new FirecrackerItem(new Item.Properties()));
	public static final RegistryObject<FirecrackerItem> FIRECRACKER_MATCH = ITEMS.register("firecracker_match",
			() -> new FirecrackerItem(new Item.Properties()));
	public static final RegistryObject<FirecrackerPropItem> FIRECRACKER_TWO_STAGE = ITEMS.register("firecracker_two_stage",
			() -> new FirecrackerPropItem(new Item.Properties()));
	public static final RegistryObject<SnapCrackerItem> FIRECRACKER_SNAP =
			ITEMS.register("firecracker_snap", () -> new SnapCrackerItem(new Item.Properties()));
	public static final RegistryObject<SparklerItem> FIREWORK_SPARKLER =
			ITEMS.register("firework_sparkler", () -> new SparklerItem(new Item.Properties()));
	public static final RegistryObject<FirecrackerPropItem> FIREWORK_TUBE_NORMAL = ITEMS.register("firework_tube_normal",
			() -> new FirecrackerPropItem(new Item.Properties()));
	public static final RegistryObject<FirecrackerPropItem> FIREWORK_TUBE_LARGE = ITEMS.register("firework_tube_large",
			() -> new FirecrackerPropItem(new Item.Properties()));
	public static final RegistryObject<RocketChairItem> OAK_ROCKET_CHAIR =
			ITEMS.register("oak_rocket_chair", () -> new RocketChairItem(new Item.Properties(), false));
	public static final RegistryObject<RocketChairItem> BAMBOO_ROCKET_CHAIR =
			ITEMS.register("bamboo_rocket_chair", () -> new RocketChairItem(new Item.Properties(), true));
	public static final RegistryObject<BigRedFirecrackerItem> BIG_RED_FIRECRACKER =
			ITEMS.register("big_red_firecracker", () -> new BigRedFirecrackerItem(new Item.Properties()));
	public static final RegistryObject<IronBasinItem> IRON_BASIN = ITEMS.register(
			"iron_basin", () -> new IronBasinItem(new Item.Properties().stacksTo(64)));
	public static final RegistryObject<LighterItem> LIGHTER = ITEMS.register(
			"lighter",
			() -> new LighterItem(new Item.Properties()));
	public static final RegistryObject<FirecrackerChainItem> FIRECRACKER_CHAIN = ITEMS.register("firecracker_chain",
			() -> new FirecrackerChainItem(new Item.Properties()));
	public static final RegistryObject<BlockItem> GREEN_FUSE = blockItem(YearEchoBlocks.GREEN_FUSE);
	public static final RegistryObject<BlockItem> YELLOW_FUSE = blockItem(YearEchoBlocks.YELLOW_FUSE);
	public static final RegistryObject<BlockItem> RED_FUSE = blockItem(YearEchoBlocks.RED_FUSE);
	public static final RegistryObject<BlockItem> WHITE_FUSE = blockItem(YearEchoBlocks.WHITE_FUSE);

	public static final RegistryObject<FestivalGuideItem> FESTIVAL_GUIDE =
			ITEMS.register("festival_guide", () -> new FestivalGuideItem(new Item.Properties().stacksTo(1)));
	public static final RegistryObject<Item> GLUTINOUS_RICE = ITEMS.register("glutinous_rice", () -> new Item(new Item.Properties()));
	public static final RegistryObject<Item> GARLIC_SCAPES = ITEMS.register("garlic_scapes", () -> new Item(new Item.Properties()));
	public static final RegistryObject<Item> GARLIC = ITEMS.register("garlic", () -> new Item(new Item.Properties()));
	public static final RegistryObject<Item> CORN = ITEMS.register("corn", () -> new Item(new Item.Properties()));
	public static final RegistryObject<Item> GINGER = ITEMS.register("ginger", () -> new Item(new Item.Properties()));
	public static final RegistryObject<Item> PINE_NUTS = ITEMS.register("pine_nuts", () -> new Item(new Item.Properties()));
	public static final RegistryObject<Item> SALT = ITEMS.register("salt", () -> new Item(new Item.Properties()));
	public static final RegistryObject<Item> SOY_SAUCE = ITEMS.register("soy_sauce", () -> new Item(new Item.Properties()));
	public static final RegistryObject<Item> VINEGAR = ITEMS.register("vinegar", () -> new Item(new Item.Properties()));
	public static final RegistryObject<Item> COOKING_OIL = ITEMS.register("cooking_oil", () -> new Item(new Item.Properties()));
	public static final RegistryObject<Item> FERMENTED_TOFU = ITEMS.register("fermented_tofu", () -> new Item(new Item.Properties()));
	public static final RegistryObject<Item> SAUCE = ITEMS.register("sauce", () -> new Item(new Item.Properties()));
	public static final RegistryObject<Item> ROLLING_PIN = ITEMS.register("rolling_pin", () -> new Item(new Item.Properties()));
	public static final RegistryObject<Item> CLEAVER = ITEMS.register("cleaver", () -> new Item(new Item.Properties()));
	public static final RegistryObject<BlockItem> PICKLING_JAR = blockItem(YearEchoBlocks.PICKLING_JAR);
	public static final RegistryObject<BlockItem> GRILL = blockItem(YearEchoBlocks.GRILL);
	public static final RegistryObject<BlockItem> DEEP_FRYER = blockItem(YearEchoBlocks.DEEP_FRYER);
	public static final RegistryObject<BlockItem> WOK = blockItem(YearEchoBlocks.WOK);
	public static final RegistryObject<BlockItem> CLAY_POT = blockItem(YearEchoBlocks.CLAY_POT);
	public static final RegistryObject<BlockItem> PORCELAIN_BOWL = blockItem(YearEchoBlocks.PORCELAIN_BOWL);
	public static final RegistryObject<BlockItem> RURAL_HEARTH = blockItem(YearEchoBlocks.RURAL_HEARTH);

	public static final RegistryObject<Item> LABA_PORRIDGE = ITEMS.register("laba_porridge", () -> new FestivalFoodItem(PORCELAIN_BOWL.get(),
			new Item.Properties().stacksTo(16).food(new FoodProperties.Builder()
					.nutrition(6).saturationMod(0.6F).alwaysEat().build())));
	public static final RegistryObject<Item> LABA_GARLIC = ITEMS.register("laba_garlic", () -> new FestivalFoodItem(Items.GLASS_BOTTLE,
			new Item.Properties().stacksTo(16).food(new FoodProperties.Builder()
					.nutrition(3).saturationMod(0.3F).alwaysEat().build())));
	public static final RegistryObject<Item> KITCHEN_GOD_CANDY =
			ITEMS.register("kitchen_god_candy", () -> new Item(new Item.Properties()));

	public static final RegistryObject<Item> FIRECRACKER_LARGE = ITEMS.register("firecracker_large", () -> new LargeFirecrackerItem(new Item.Properties()));
	public static final RegistryObject<SkyMonkeyItem> SKY_MONKEY =
			ITEMS.register("sky_monkey", () -> new SkyMonkeyItem(new Item.Properties()));
	public static final RegistryObject<GrainTool> BROOM = ITEMS.register("broom", GrainTool::new);
	public static final RegistryObject<GrainTool> GRAIN_SHOVEL = ITEMS.register("grain_shovel", GrainTool::new);
	public static final RegistryObject<GrainTool> DUSTPAN = ITEMS.register("dustpan", GrainTool::new);
	public static final RegistryObject<BlockItem> TRASH_BIN = ITEMS.register("trash_bin", () -> new BlockItem(YearEchoBlocks.TRASH_BIN.get(), new Item.Properties()));
	public static final RegistryObject<Item> RED_PAPER = ITEMS.register("red_paper", () -> new Item(new Item.Properties()));
	public static final RegistryObject<Item> WRITING_BRUSH = ITEMS.register("writing_brush", () -> new Item(new Item.Properties()));
	public static final RegistryObject<InstrumentItem> GUZHENG = instrument(InstrumentType.GUZHENG);
	public static final RegistryObject<InstrumentItem> ERHU = instrument(InstrumentType.ERHU);
	public static final RegistryObject<InstrumentItem> XIAOLUO = instrument(InstrumentType.XIAOLUO);
	public static final RegistryObject<InstrumentItem> DIZI = instrument(InstrumentType.DIZI);
	public static final RegistryObject<InstrumentItem> SUONA = instrument(InstrumentType.SUONA);
	public static final RegistryObject<InstrumentItem> DALUO = instrument(InstrumentType.DALUO);
	public static final RegistryObject<InstrumentItem> NAOBO = instrument(InstrumentType.NAOBO);
	public static final RegistryObject<SheetMusicItem> SHEET_MUSIC = ITEMS.register("sheet_music", () -> new SheetMusicItem(new Item.Properties().stacksTo(1)));
	public static final RegistryObject<EnsembleScoreItem> GOLDEN_SNAKE_SCORE = ITEMS.register("golden_snake_score",
			() -> new EnsembleScoreItem(new Item.Properties().stacksTo(1), GoldenSnakeScore.create()));
	public static final RegistryObject<EnsembleScoreItem> ENSEMBLE_SCORE = ITEMS.register("ensemble_score", () -> new EnsembleScoreItem(new Item.Properties().stacksTo(1)));
	public static final RegistryObject<Item> DUMPLING = dish("dumpling", 5, 0.6F);
	public static final RegistryObject<Item> CANDY = dish("candy", 1, 0.1F);
	public static final RegistryObject<Item> RED_DATE = dish("red_date", 2, 0.3F);
	public static final RegistryObject<Item> TANGYUAN = dish("tangyuan", 6, 0.6F, Items.BOWL);
	public static final RegistryObject<Item> YUANXIAO = dish("yuanxiao", 6, 0.6F);
	public static final RegistryObject<Item> LANTERN_RIDDLE = ITEMS.register("lantern_riddle",
			() -> new LanternRiddleItem(new Item.Properties().stacksTo(1)));
	public static final RegistryObject<Item> IRON_FLOWER = ITEMS.register("iron_flower",
			() -> new FestivalPerformanceItem(new Item.Properties().stacksTo(1)));
	public static final RegistryObject<Item> DRAGON_DANCE = ITEMS.register("dragon_dance",
			() -> new FestivalPerformanceItem(new Item.Properties().stacksTo(1)));
	public static final RegistryObject<Item> LION_DANCE = ITEMS.register("lion_dance",
			() -> new FestivalPerformanceItem(new Item.Properties().stacksTo(1)));
	public static final RegistryObject<Item> RED_ENVELOPE = ITEMS.register("red_envelope", () -> new RedEnvelopeItem(new Item.Properties()));
	public static final RegistryObject<Item> COPPER_COIN = ITEMS.register("copper_coin", () -> new Item(new Item.Properties()));
	public static final RegistryObject<Item> GOLD_INGOT_SYCEE = ITEMS.register("gold_ingot_sycee", () -> new Item(new Item.Properties()));
	public static final RegistryObject<Item> LUCKY_MONEY = ITEMS.register("lucky_money", () -> new RedEnvelopeItem(new Item.Properties()));
	public static final RegistryObject<Item> LION_DANCE_TOKEN = ITEMS.register("lion_dance_token", () -> new Item(new Item.Properties()));
	public static final RegistryObject<Item> GRANDMAS_PICKLED_GREENS = dish("grandmas_pickled_greens", 4, 0.5F, Items.BOWL);
	public static final RegistryObject<Item> BEIJING_SAUCE_PORK = dish("beijing_sauce_pork", 7, 0.8F);
	public static final RegistryObject<Item> PINE_NUT_CORN = dish("pine_nut_corn", 5, 0.5F);
	public static final RegistryObject<Item> GINGER_COLA = dish("ginger_cola", 3, 0.3F, Items.GLASS_BOTTLE);
	public static final RegistryObject<Item> BRAISED_LIONS_HEAD = dish("braised_lions_head", 8, 0.8F);
	public static final RegistryObject<Item> CANDIED_SWEET_POTATO = dish("candied_sweet_potato", 5, 0.5F);
	public static final RegistryObject<Item> LANGFANG_PORK_GARLIC_SCAPES = dish("langfang_pork_garlic_scapes", 7, 0.7F);
	public static final RegistryObject<Item> BAODING_BRAISED_CHICKEN = dish("baoding_braised_chicken", 8, 0.8F);
	public static final RegistryObject<Item> CRISPY_PORK = dish("crispy_pork", 6, 0.7F);
	public static final RegistryObject<Item> JIANFU_PORK = dish("jianfu_pork", 7, 0.8F);
	public static final RegistryObject<Item> ROAST_CHICKEN = dish("roast_chicken", 8, 0.8F);

	public static final RegistryObject<BlockItem> FIREWORK_RACK = blockItem(YearEchoBlocks.FIREWORK_RACK);
	public static final RegistryObject<BlockItem> FIREWORK_WORKBENCH = blockItem(YearEchoBlocks.FIREWORK_WORKBENCH);
	public static final RegistryObject<LongFireworkTubeItem> FIREWORK_TUBE_LONG =
			ITEMS.register("firework_tube_long", () -> new LongFireworkTubeItem(new Item.Properties()));
	public static final RegistryObject<BlockItem> RED_LANTERN = blockItem(YearEchoBlocks.RED_LANTERN);
	public static final RegistryObject<BlockItem> INCENSE_BURNER = blockItem(YearEchoBlocks.INCENSE_BURNER);
	public static final RegistryObject<IncenseItem> INCENSE = ITEMS.register(
			YearEchoBlocks.INCENSE.getId().getPath(), () -> new IncenseItem(YearEchoBlocks.INCENSE.get(),
					new Item.Properties()));
	public static final RegistryObject<BlockItem> PAPER_CUT = blockItem(YearEchoBlocks.PAPER_CUT);
	public static final RegistryObject<BlockItem> VERTICAL_COUPLET = paperItem(YearEchoBlocks.VERTICAL_COUPLET);
	public static final RegistryObject<BlockItem> COUPLET_BANNER = paperItem(YearEchoBlocks.COUPLET_BANNER);
	public static final RegistryObject<BlockItem> FU = paperItem(YearEchoBlocks.FU);
	public static final RegistryObject<BlockItem> DIAMOND_PAINTING = paperItem(YearEchoBlocks.DIAMOND_PAINTING);
	public static final RegistryObject<BlockItem> QIN_QIONG_PRINT = paperItem(YearEchoBlocks.QIN_QIONG_PRINT);
	public static final RegistryObject<BlockItem> YUCHI_GONG_PRINT = paperItem(YearEchoBlocks.YUCHI_GONG_PRINT);
	public static final RegistryObject<BlockItem> ZHONG_KUI_PRINT = paperItem(YearEchoBlocks.ZHONG_KUI_PRINT);
	public static final RegistryObject<BlockItem> CAISHEN_PRINT = paperItem(YearEchoBlocks.CAISHEN_PRINT);
	public static final RegistryObject<BlockItem> PORCELAIN_PLATE = blockItem(YearEchoBlocks.PORCELAIN_PLATE);
	public static final RegistryObject<BlockItem> WHOLE_FISH = blockItem(YearEchoBlocks.WHOLE_FISH);
	public static final RegistryObject<BlockItem> POON_CHOI = blockItem(YearEchoBlocks.POON_CHOI);
	public static final RegistryObject<BlockItem> RICE_CAKE = blockItem(YearEchoBlocks.RICE_CAKE);
	public static final RegistryObject<BlockItem> DRIED_RED_DATE = blockItem(YearEchoBlocks.DRIED_RED_DATE);
	public static final RegistryObject<BlockItem> DUMPLINGS = blockItem(YearEchoBlocks.DUMPLINGS);
	public static final RegistryObject<BlockItem> SAUCE_DISH = blockItem(YearEchoBlocks.SAUCE_DISH);
	public static final RegistryObject<BlockItem> SAUCE_DISH_WITH_SAUCE = blockItem(YearEchoBlocks.SAUCE_DISH_WITH_SAUCE);
	public static final RegistryObject<BlockItem> SAUCE_DISH_WITH_VINEGAR = blockItem(YearEchoBlocks.SAUCE_DISH_WITH_VINEGAR);
	public static final RegistryObject<BlockItem> YUANXIAO_BOWL = blockItem(YearEchoBlocks.YUANXIAO_BOWL);
	public static final RegistryObject<BlockItem> TANGYUAN_BOWL = blockItem(YearEchoBlocks.TANGYUAN_BOWL);
	public static final RegistryObject<BlockItem> FRIED_RICE_CAKE = blockItem(YearEchoBlocks.FRIED_RICE_CAKE);
	public static final RegistryObject<BlockItem> RICE_CAKE_WITH_SAUCE = blockItem(YearEchoBlocks.RICE_CAKE_WITH_SAUCE);
	public static final RegistryObject<BlockItem> FRIED_RICE_CAKE_WITH_SAUCE = blockItem(YearEchoBlocks.FRIED_RICE_CAKE_WITH_SAUCE);
	public static final RegistryObject<BlockItem> KITCHEN_GOD_ALTAR = blockItem(YearEchoBlocks.KITCHEN_GOD_ALTAR);
	public static final RegistryObject<BlockItem> CAISHEN_STATUE = blockItem(YearEchoBlocks.CAISHEN_STATUE);
	public static final RegistryObject<BlockItem> GUZHENG_STAND = blockItem(YearEchoBlocks.GUZHENG_STAND);
	public static final RegistryObject<BlockItem> FESTIVAL_LANTERN = blockItem(YearEchoBlocks.FESTIVAL_LANTERN);
	public static final RegistryObject<BlockItem> MEDIUM_RED_LANTERN = lanternItem(YearEchoBlocks.MEDIUM_RED_LANTERN);
	public static final RegistryObject<BlockItem> LARGE_RED_LANTERN = lanternItem(YearEchoBlocks.LARGE_RED_LANTERN);
	public static final RegistryObject<BlockItem> MEDIUM_FESTIVAL_LANTERN = lanternItem(YearEchoBlocks.MEDIUM_FESTIVAL_LANTERN);
	public static final RegistryObject<BlockItem> LARGE_FESTIVAL_LANTERN = lanternItem(YearEchoBlocks.LARGE_FESTIVAL_LANTERN);

	private static RegistryObject<BlockItem> blockItem(RegistryObject<? extends Block> block) {
		return ITEMS.register(block.getId().getPath(), () -> new BlockItem(block.get(), new Item.Properties()));
	}

	private static RegistryObject<Item> dish(String name, int nutrition, float saturation) {
		return dish(name, nutrition, saturation, null);
	}

	private static RegistryObject<Item> dish(String name, int nutrition, float saturation, @Nullable Item container) {
		return ITEMS.register(name, () -> {
			var food = new FoodProperties.Builder().nutrition(nutrition).saturationMod(saturation).alwaysEat();
			var properties = new Item.Properties().stacksTo(16);
			return new ReunionFoodItem(properties.food(food.build()), container);
		});
	}

	private static RegistryObject<BlockItem> lanternItem(RegistryObject<? extends Block> block) {
		return ITEMS.register(block.getId().getPath(), () -> new ClusterLantern.Placement(block.get(), new Item.Properties()));
	}

	private static RegistryObject<BlockItem> paperItem(RegistryObject<? extends Block> block) {
		return ITEMS.register(block.getId().getPath(), () -> new PaperItem(block.get(), new Item.Properties()));
	}

	private static RegistryObject<InstrumentItem> instrument(InstrumentType type) {
		return ITEMS.register(type.id(), () -> new InstrumentItem(type, new Item.Properties().stacksTo(1)));
	}
}
