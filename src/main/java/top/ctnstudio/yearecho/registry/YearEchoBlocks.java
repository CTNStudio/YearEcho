package top.ctnstudio.yearecho.registry;

import top.ctnstudio.yearecho.world.block.festival.KitchenBlock;
import top.ctnstudio.yearecho.world.block.festival.RuralHearthBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import top.ctnstudio.yearecho.world.block.festival.PorcelainPlateBlock;
import top.ctnstudio.yearecho.world.block.granular.TrashBinBlock;
import top.ctnstudio.yearecho.world.block.granular.GrainBlock;
import top.ctnstudio.yearecho.world.block.festival.CaishenStatueBlock;
import top.ctnstudio.yearecho.world.block.festival.GuzhengStandBlock;
import top.ctnstudio.yearecho.world.block.firework.ShowBlock;
import top.ctnstudio.yearecho.world.block.decoration.ClusterLantern;
import net.minecraft.world.level.material.PushReaction;
import top.ctnstudio.yearecho.world.block.decoration.FestivalFixture;
import top.ctnstudio.yearecho.world.block.decoration.DoorPrintBlock;
import top.ctnstudio.yearecho.world.block.decoration.PaperBlock;
import top.ctnstudio.yearecho.world.block.decoration.WindowCutout;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.world.block.festival.FeastBlock;
import top.ctnstudio.yearecho.world.block.festival.WholeFishBlock;
import top.ctnstudio.yearecho.world.block.festival.ServingBlock;
import top.ctnstudio.yearecho.world.block.festival.BowlMealBlock;
import top.ctnstudio.yearecho.world.block.festival.SauceDishBlock;
import top.ctnstudio.yearecho.world.block.festival.SweetBowlBlock;
import top.ctnstudio.yearecho.world.block.firecracker.FuseWireBlock;

public class YearEchoBlocks {
	public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, YearEcho.MOD_ID);

	public static final RegistryObject<GrainBlock> DUSTPAN = BLOCKS.register("dustpan", () ->
			new GrainBlock(blockProperties(.6f, SoundType.WOOD).noCollission().pushReaction(PushReaction.BLOCK)));
	public static final RegistryObject<TrashBinBlock> TRASH_BIN = BLOCKS.register("trash_bin", () ->
			new TrashBinBlock(blockProperties(1.5f, SoundType.METAL).pushReaction(PushReaction.BLOCK)));
	public static final RegistryObject<ShowBlock> FIREWORK_RACK = BLOCKS.register(
			"firework_rack", () -> new ShowBlock(BlockBehaviour.Properties.of().strength(1.5F).noOcclusion().sound(SoundType.WOOD)));
	public static final RegistryObject<ShowBlock> FIREWORK_WORKBENCH = BLOCKS.register(
			"firework_workbench", () -> new ShowBlock(BlockBehaviour.Properties.of().strength(1.5F).noOcclusion().sound(SoundType.WOOD)));
	public static final RegistryObject<FuseWireBlock> GREEN_FUSE = BLOCKS.register(
			"green_fuse", () -> new FuseWireBlock(fuseProperties(), FuseWireBlock.Tier.GREEN));
	public static final RegistryObject<FuseWireBlock> YELLOW_FUSE = BLOCKS.register(
			"yellow_fuse", () -> new FuseWireBlock(fuseProperties(), FuseWireBlock.Tier.YELLOW));
	public static final RegistryObject<FuseWireBlock> RED_FUSE = BLOCKS.register(
			"red_fuse", () -> new FuseWireBlock(fuseProperties(), FuseWireBlock.Tier.RED));
	public static final RegistryObject<FuseWireBlock> WHITE_FUSE = BLOCKS.register(
			"white_fuse", () -> new FuseWireBlock(fuseProperties(), FuseWireBlock.Tier.WHITE));

	public static final RegistryObject<FestivalFixture.Lantern> RED_LANTERN = BLOCKS.register(
			"red_lantern", () -> new FestivalFixture.Lantern(fuseProperties()
					.lightLevel(FestivalFixture::light)));
	public static final RegistryObject<FestivalFixture.Lantern> FESTIVAL_LANTERN = BLOCKS.register(
			"festival_lantern", () -> new FestivalFixture.Lantern(fuseProperties()
					.lightLevel(FestivalFixture::light)));
	public static final RegistryObject<ClusterLantern.Medium> MEDIUM_RED_LANTERN = BLOCKS.register(
			"medium_red_lantern", () -> new ClusterLantern.Medium(fuseProperties().pushReaction(PushReaction.BLOCK)
					.lightLevel(FestivalFixture::light)));
	public static final RegistryObject<ClusterLantern.Large> LARGE_RED_LANTERN = BLOCKS.register(
			"large_red_lantern", () -> new ClusterLantern.Large(fuseProperties().pushReaction(PushReaction.BLOCK)
					.lightLevel(FestivalFixture::light)));
	public static final RegistryObject<ClusterLantern.Medium> MEDIUM_FESTIVAL_LANTERN = BLOCKS.register(
			"medium_festival_lantern", () -> new ClusterLantern.Medium(fuseProperties().pushReaction(PushReaction.BLOCK)
					.lightLevel(FestivalFixture::light)));
	public static final RegistryObject<ClusterLantern.Large> LARGE_FESTIVAL_LANTERN = BLOCKS.register(
			"large_festival_lantern", () -> new ClusterLantern.Large(fuseProperties().pushReaction(PushReaction.BLOCK)
					.lightLevel(FestivalFixture::light)));
	public static final RegistryObject<FestivalFixture.Burner> INCENSE_BURNER = BLOCKS.register(
			"incense_burner", () -> new FestivalFixture.Burner(blockProperties(0.5F, SoundType.STONE)
					.lightLevel(FestivalFixture::light)));
	public static final RegistryObject<FestivalFixture.Stick> INCENSE = BLOCKS.register(
			"incense", () -> new FestivalFixture.Stick(fuseProperties()
					.lightLevel(FestivalFixture::light)));

	public static final RegistryObject<WindowCutout> PAPER_CUT = BLOCKS.register(
			"paper_cut", () -> new WindowCutout(fuseProperties().dynamicShape()));
	public static final RegistryObject<PaperBlock> VERTICAL_COUPLET = BLOCKS.register(
			"vertical_couplet", () -> new PaperBlock.Strip(fuseProperties().dynamicShape()));
	public static final RegistryObject<PaperBlock> COUPLET_BANNER = BLOCKS.register(
			"couplet_banner", () -> new PaperBlock.Strip(fuseProperties().dynamicShape()));
	public static final RegistryObject<PaperBlock> FU = BLOCKS.register(
			"fu", () -> new PaperBlock(fuseProperties().dynamicShape()));
	public static final RegistryObject<PaperBlock> DIAMOND_PAINTING = BLOCKS.register(
			"diamond_painting", () -> new PaperBlock(fuseProperties().dynamicShape()));
	public static final RegistryObject<DoorPrintBlock> QIN_QIONG_PRINT = BLOCKS.register(
			"qin_qiong_print", () -> new DoorPrintBlock(fuseProperties().dynamicShape()));
	public static final RegistryObject<DoorPrintBlock> YUCHI_GONG_PRINT = BLOCKS.register(
			"yuchi_gong_print", () -> new DoorPrintBlock(fuseProperties().dynamicShape()));
	public static final RegistryObject<DoorPrintBlock> ZHONG_KUI_PRINT = BLOCKS.register(
			"zhong_kui_print", () -> new DoorPrintBlock(fuseProperties().dynamicShape()));
	public static final RegistryObject<DoorPrintBlock> CAISHEN_PRINT = BLOCKS.register(
			"caishen_print", () -> new DoorPrintBlock.Caishen(fuseProperties().dynamicShape()));
	public static final RegistryObject<Block> PICKLING_JAR = BLOCKS.register("pickling_jar",
			() -> new KitchenBlock(blockProperties(0.5F, SoundType.GLASS)
					.pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> GRILL = BLOCKS.register("grill",
			() -> new KitchenBlock(blockProperties(0.5F, SoundType.METAL)
					.pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> DEEP_FRYER = BLOCKS.register("deep_fryer",
			() -> new KitchenBlock(blockProperties(0.5F, SoundType.METAL)
					.pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> WOK = BLOCKS.register("wok",
			() -> new KitchenBlock(blockProperties(0.5F, SoundType.METAL)
					.pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> CLAY_POT = BLOCKS.register("clay_pot",
			() -> new KitchenBlock(blockProperties(0.5F, SoundType.GLASS)
					.pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> PORCELAIN_BOWL = BLOCKS.register("porcelain_bowl",
			() -> new KitchenBlock(blockProperties(0.5F, SoundType.GLASS)
					.pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> RURAL_HEARTH = BLOCKS.register("rural_hearth",
			() -> new RuralHearthBlock(blockProperties(2.5F, SoundType.STONE)
					.lightLevel(state -> state.getValue(BlockStateProperties.LIT) ? 13 : 0)));
	public static final RegistryObject<Block> WOODEN_BOWL = BLOCKS.register("wooden_bowl",
			() -> new KitchenBlock(blockProperties(0.5F, SoundType.WOOD)
					.pushReaction(PushReaction.DESTROY)));

	public static final RegistryObject<Block> PORCELAIN_PLATE = BLOCKS.register("porcelain_plate",
			() -> new PorcelainPlateBlock(blockProperties(0.2F, SoundType.GLASS)
					.pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> WHOLE_FISH = BLOCKS.register("whole_fish", () -> new WholeFishBlock(blockProperties(0.3F, SoundType.WOOD)
				.pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> POON_CHOI = feast("poon_choi");
	public static final RegistryObject<Block> RICE_CAKE = BLOCKS.register("rice_cake", () -> new ServingBlock.Five(blockProperties(0.3F, SoundType.WOOD)
				.pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> DRIED_RED_DATE = BLOCKS.register("dried_red_date", () -> new BowlMealBlock.Dates(blockProperties(0.3F, SoundType.WOOD)
				.pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> DUMPLING_PLATE = BLOCKS.register("dumpling_plate",
			() -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count20(blockProperties(0.3F, SoundType.WOOD).pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> CIBA = BLOCKS.register("ciba",
			() -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count8(blockProperties(0.3F, SoundType.WOOD).pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> LARGE_TANGYUAN_BOWL = BLOCKS.register("large_tangyuan_bowl",
			() -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count8(blockProperties(0.3F, SoundType.WOOD).pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> PULUO = BLOCKS.register("puluo",
			() -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count1(blockProperties(0.3F, SoundType.WOOD).pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> PITIER_MANGDA_SET = BLOCKS.register("pitier_mangda_set",
			() -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count12(blockProperties(0.3F, SoundType.WOOD).pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> GEXI = BLOCKS.register("gexi",
			() -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count1(blockProperties(0.3F, SoundType.WOOD).pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> LANMAN = BLOCKS.register("lanman",
			() -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count1(blockProperties(0.3F, SoundType.WOOD).pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> QUQU_ER_SET = BLOCKS.register("ququ_er_set",
			() -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count8(blockProperties(0.3F, SoundType.WOOD).pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> YOUXIANG_SET = BLOCKS.register("youxiang_set",
			() -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count8(blockProperties(0.3F, SoundType.WOOD).pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> SANZI_SET = BLOCKS.register("sanzi_set",
			() -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count8(blockProperties(0.3F, SoundType.WOOD).pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> BABAO_TEA_SET = BLOCKS.register("babao_tea_set",
			() -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count6(blockProperties(0.3F, SoundType.WOOD).pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> XUEGUAN_SOUP = BLOCKS.register("xueguan_soup",
			() -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count1(blockProperties(0.3F, SoundType.WOOD).pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> CHILI_BONE_SET = BLOCKS.register("chili_bone_set",
			() -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count6(blockProperties(0.3F, SoundType.WOOD).pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> GUIFENG_SOUP = BLOCKS.register("guifeng_soup",
			() -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count1(blockProperties(0.3F, SoundType.WOOD).pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> CHONG_TEA_SET = BLOCKS.register("chong_tea_set",
			() -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count6(blockProperties(0.3F, SoundType.WOOD).pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> WANHUA_TEA_SET = BLOCKS.register("wanhua_tea_set",
			() -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count6(blockProperties(0.3F, SoundType.WOOD).pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> MASHED_FISH = BLOCKS.register("mashed_fish",
			() -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count1(blockProperties(0.3F, SoundType.WOOD).pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> SOUR_FISH = BLOCKS.register("sour_fish",
			() -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count1(blockProperties(0.3F, SoundType.WOOD).pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> STICKY_BEAN_BUN_SET = BLOCKS.register("sticky_bean_bun_set",
			() -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count12(blockProperties(0.3F, SoundType.WOOD).pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> MAN_MEAT_SET = BLOCKS.register("man_meat_set",
			() -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count6(blockProperties(0.3F, SoundType.WOOD).pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> AIJIGE_BO_SET = BLOCKS.register("aijige_bo_set",
			() -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count18(blockProperties(0.3F, SoundType.WOOD).pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> FOOD_STEAMER = BLOCKS.register("food_steamer",
			() -> new top.ctnstudio.yearecho.world.block.festival.TablewareBlock(blockProperties(0.3F, SoundType.WOOD).pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> FOOD_BASKET = BLOCKS.register("food_basket",
			() -> new top.ctnstudio.yearecho.world.block.festival.TablewareBlock(blockProperties(0.3F, SoundType.WOOD).pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> TEA_POT = BLOCKS.register("tea_pot",
			() -> new top.ctnstudio.yearecho.world.block.festival.TablewareBlock(blockProperties(0.3F, SoundType.WOOD).pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> FOOD_CROCK = BLOCKS.register("food_crock",
			() -> new top.ctnstudio.yearecho.world.block.festival.TablewareBlock(blockProperties(0.3F, SoundType.WOOD).pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> FOOD_POT = BLOCKS.register("food_pot",
			() -> new top.ctnstudio.yearecho.world.block.festival.TablewareBlock(blockProperties(0.3F, SoundType.WOOD).pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> SPRING_ROLL_PLATE = BLOCKS.register("spring_roll_plate",
			() -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count8(blockProperties(0.3F, SoundType.WOOD).pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> DUMPLINGS = BLOCKS.register("dumplings", () -> new BowlMealBlock.Dumplings(blockProperties(0.3F, SoundType.GLASS)
				.pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> SAUCE_DISH = BLOCKS.register("sauce_dish", () -> new SauceDishBlock.Empty(blockProperties(0.3F, SoundType.GLASS)
				.pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> SAUCE_DISH_WITH_SAUCE = BLOCKS.register("sauce_dish_with_sauce", () -> new SauceDishBlock(blockProperties(0.3F, SoundType.GLASS)
				.pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> SAUCE_DISH_WITH_VINEGAR = BLOCKS.register("sauce_dish_with_vinegar", () -> new SauceDishBlock(blockProperties(0.3F, SoundType.GLASS)
				.pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> YUANXIAO_BOWL = BLOCKS.register("yuanxiao_bowl", () -> new SweetBowlBlock(blockProperties(0.3F, SoundType.GLASS)
				.pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> TANGYUAN_BOWL = BLOCKS.register("tangyuan_bowl", () -> new SweetBowlBlock.Tangyuan(blockProperties(0.3F, SoundType.GLASS)
				.pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> FRIED_RICE_CAKE = BLOCKS.register("fried_rice_cake", () -> new ServingBlock.Five(blockProperties(0.3F, SoundType.WOOD)
				.pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> RICE_CAKE_WITH_SAUCE = BLOCKS.register("rice_cake_with_sauce", () -> new ServingBlock.Five(blockProperties(0.3F, SoundType.WOOD)
				.pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> FRIED_RICE_CAKE_WITH_SAUCE = BLOCKS.register("fried_rice_cake_with_sauce", () -> new ServingBlock.Five(blockProperties(0.3F, SoundType.WOOD)
				.pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> KITCHEN_GOD_CANDY = BLOCKS.register("kitchen_god_candy", () -> new ServingBlock.Two(blockProperties(0.3F, SoundType.WOOD)
				.pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> LABA_GARLIC = BLOCKS.register("laba_garlic", () -> new ServingBlock.Five(blockProperties(0.3F, SoundType.WOOD)
				.pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> LABA_PORRIDGE = BLOCKS.register("laba_porridge", () -> new ServingBlock(blockProperties(0.3F, SoundType.WOOD)
				.pushReaction(PushReaction.DESTROY)));
	public static final RegistryObject<Block> KITCHEN_GOD_ALTAR = BLOCKS.register("kitchen_god_altar",
				() -> new Block(BlockBehaviour.Properties.of()
						.strength(0.3F)
						.noOcclusion()));
	public static final RegistryObject<CaishenStatueBlock> CAISHEN_STATUE = BLOCKS.register("caishen_statue", () ->
			new CaishenStatueBlock(BlockBehaviour.Properties.of().strength(2).noOcclusion().sound(SoundType.STONE)));
	public static final RegistryObject<GuzhengStandBlock> GUZHENG_STAND = BLOCKS.register("guzheng_stand", () ->
			new GuzhengStandBlock(BlockBehaviour.Properties.of().strength(1.5F).noOcclusion().sound(SoundType.WOOD)));

	private static RegistryObject<Block> feast(String name) {
		return BLOCKS.register(name, () -> new FeastBlock(blockProperties(0.3F, SoundType.WOOD)
				.pushReaction(PushReaction.DESTROY)));
	}

	private static BlockBehaviour.Properties blockProperties(float strength, SoundType sound) {
		return BlockBehaviour.Properties.of()
				.strength(strength)
				.sound(sound)
				.noOcclusion();
	}

	private static BlockBehaviour.Properties fuseProperties() {
		return BlockBehaviour.Properties.of()
				.noCollission()
				.instabreak()
				.sound(SoundType.WOOL)
				.noOcclusion();
	}
}
