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
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.world.block.festival.FeastBlock;
import top.ctnstudio.yearecho.world.block.festival.WholeFishBlock;
import top.ctnstudio.yearecho.world.block.festival.ServingBlock;
import top.ctnstudio.yearecho.world.block.festival.BowlMealBlock;
import top.ctnstudio.yearecho.world.block.festival.SauceDishBlock;
import top.ctnstudio.yearecho.world.block.festival.SweetBowlBlock;
import top.ctnstudio.yearecho.world.block.firecracker.FuseWireBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public class YearEchoBlocks {
	public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(YearEcho.MOD_ID);

	public static final DeferredBlock<GrainBlock> DUSTPAN = BLOCKS.register("dustpan", id ->
			new GrainBlock(blockProperties(.6f, SoundType.WOOD).noCollision().pushReaction(PushReaction.BLOCK).setId(ResourceKey.create(Registries.BLOCK, id))));
	public static final DeferredBlock<TrashBinBlock> TRASH_BIN = BLOCKS.register("trash_bin", id ->
			new TrashBinBlock(blockProperties(1.5f, SoundType.METAL).pushReaction(PushReaction.BLOCK).setId(ResourceKey.create(Registries.BLOCK, id))));
	public static final DeferredBlock<ShowBlock> FIREWORK_RACK = BLOCKS.register(
			"firework_rack", id -> new ShowBlock(BlockBehaviour.Properties.of().strength(1.5F).noOcclusion().sound(SoundType.WOOD).setId(ResourceKey.create(Registries.BLOCK, id))));
	public static final DeferredBlock<ShowBlock> FIREWORK_WORKBENCH = BLOCKS.register(
			"firework_workbench", id -> new ShowBlock(BlockBehaviour.Properties.of().strength(1.5F).noOcclusion().sound(SoundType.WOOD).setId(ResourceKey.create(Registries.BLOCK, id))));
	public static final DeferredBlock<FuseWireBlock> GREEN_FUSE = BLOCKS.register(
			"green_fuse", id -> new FuseWireBlock(fuseProperties().setId(ResourceKey.create(Registries.BLOCK, id)), FuseWireBlock.Tier.GREEN));
	public static final DeferredBlock<FuseWireBlock> YELLOW_FUSE = BLOCKS.register(
			"yellow_fuse", id -> new FuseWireBlock(fuseProperties().setId(ResourceKey.create(Registries.BLOCK, id)), FuseWireBlock.Tier.YELLOW));
	public static final DeferredBlock<FuseWireBlock> RED_FUSE = BLOCKS.register(
			"red_fuse", id -> new FuseWireBlock(fuseProperties().setId(ResourceKey.create(Registries.BLOCK, id)), FuseWireBlock.Tier.RED));
	public static final DeferredBlock<FuseWireBlock> WHITE_FUSE = BLOCKS.register(
			"white_fuse", id -> new FuseWireBlock(fuseProperties().setId(ResourceKey.create(Registries.BLOCK, id)), FuseWireBlock.Tier.WHITE));

	public static final DeferredBlock<FestivalFixture.Lantern> RED_LANTERN = BLOCKS.register(
			"red_lantern", id -> new FestivalFixture.Lantern(fuseProperties().setId(ResourceKey.create(Registries.BLOCK, id))
					.lightLevel(FestivalFixture::light)));
	public static final DeferredBlock<FestivalFixture.Lantern> FESTIVAL_LANTERN = BLOCKS.register(
			"festival_lantern", id -> new FestivalFixture.Lantern(fuseProperties().setId(ResourceKey.create(Registries.BLOCK, id))
					.lightLevel(FestivalFixture::light)));
	public static final DeferredBlock<ClusterLantern.Medium> MEDIUM_RED_LANTERN = BLOCKS.register(
			"medium_red_lantern", id -> new ClusterLantern.Medium(fuseProperties().pushReaction(PushReaction.BLOCK).setId(ResourceKey.create(Registries.BLOCK, id))
					.lightLevel(FestivalFixture::light)));
	public static final DeferredBlock<ClusterLantern.Large> LARGE_RED_LANTERN = BLOCKS.register(
			"large_red_lantern", id -> new ClusterLantern.Large(fuseProperties().pushReaction(PushReaction.BLOCK).setId(ResourceKey.create(Registries.BLOCK, id))
					.lightLevel(FestivalFixture::light)));
	public static final DeferredBlock<ClusterLantern.Medium> MEDIUM_FESTIVAL_LANTERN = BLOCKS.register(
			"medium_festival_lantern", id -> new ClusterLantern.Medium(fuseProperties().pushReaction(PushReaction.BLOCK).setId(ResourceKey.create(Registries.BLOCK, id))
					.lightLevel(FestivalFixture::light)));
	public static final DeferredBlock<ClusterLantern.Large> LARGE_FESTIVAL_LANTERN = BLOCKS.register(
			"large_festival_lantern", id -> new ClusterLantern.Large(fuseProperties().pushReaction(PushReaction.BLOCK).setId(ResourceKey.create(Registries.BLOCK, id))
					.lightLevel(FestivalFixture::light)));
	public static final DeferredBlock<FestivalFixture.Burner> INCENSE_BURNER = BLOCKS.register(
			"incense_burner", id -> new FestivalFixture.Burner(blockProperties(0.5F, SoundType.STONE).setId(ResourceKey.create(Registries.BLOCK, id))
					.lightLevel(FestivalFixture::light)));
	public static final DeferredBlock<FestivalFixture.Stick> INCENSE = BLOCKS.register(
			"incense", id -> new FestivalFixture.Stick(fuseProperties().setId(ResourceKey.create(Registries.BLOCK, id))
					.lightLevel(FestivalFixture::light)));

	public static final DeferredBlock<WindowCutout> PAPER_CUT = BLOCKS.register(
			"paper_cut", id -> new WindowCutout(fuseProperties().dynamicShape().setId(ResourceKey.create(Registries.BLOCK, id))));
	public static final DeferredBlock<PaperBlock> VERTICAL_COUPLET = BLOCKS.register(
			"vertical_couplet", id -> new PaperBlock.Strip(fuseProperties().dynamicShape().setId(ResourceKey.create(Registries.BLOCK, id))));
	public static final DeferredBlock<PaperBlock> COUPLET_BANNER = BLOCKS.register(
			"couplet_banner", id -> new PaperBlock.Strip(fuseProperties().dynamicShape().setId(ResourceKey.create(Registries.BLOCK, id))));
	public static final DeferredBlock<PaperBlock> FU = BLOCKS.register(
			"fu", id -> new PaperBlock(fuseProperties().dynamicShape().setId(ResourceKey.create(Registries.BLOCK, id))));
	public static final DeferredBlock<PaperBlock> DIAMOND_PAINTING = BLOCKS.register(
			"diamond_painting", id -> new PaperBlock(fuseProperties().dynamicShape().setId(ResourceKey.create(Registries.BLOCK, id))));
	public static final DeferredBlock<DoorPrintBlock> QIN_QIONG_PRINT = BLOCKS.register(
			"qin_qiong_print", id -> new DoorPrintBlock(fuseProperties().dynamicShape().setId(ResourceKey.create(Registries.BLOCK, id))));
	public static final DeferredBlock<DoorPrintBlock> YUCHI_GONG_PRINT = BLOCKS.register(
			"yuchi_gong_print", id -> new DoorPrintBlock(fuseProperties().dynamicShape().setId(ResourceKey.create(Registries.BLOCK, id))));
	public static final DeferredBlock<DoorPrintBlock> ZHONG_KUI_PRINT = BLOCKS.register(
			"zhong_kui_print", id -> new DoorPrintBlock(fuseProperties().dynamicShape().setId(ResourceKey.create(Registries.BLOCK, id))));
	public static final DeferredBlock<DoorPrintBlock> CAISHEN_PRINT = BLOCKS.register(
			"caishen_print", id -> new DoorPrintBlock.Caishen(fuseProperties().dynamicShape().setId(ResourceKey.create(Registries.BLOCK, id))));
	public static final DeferredBlock<Block> PICKLING_JAR = BLOCKS.register("pickling_jar",
			id -> new KitchenBlock(blockProperties(0.5F, SoundType.GLASS).setId(ResourceKey.create(Registries.BLOCK, id))
					.pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> GRILL = BLOCKS.register("grill",
			id -> new KitchenBlock(blockProperties(0.5F, SoundType.METAL).setId(ResourceKey.create(Registries.BLOCK, id))
					.pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> DEEP_FRYER = BLOCKS.register("deep_fryer",
			id -> new KitchenBlock(blockProperties(0.5F, SoundType.METAL).setId(ResourceKey.create(Registries.BLOCK, id))
					.pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> WOK = BLOCKS.register("wok",
			id -> new KitchenBlock(blockProperties(0.5F, SoundType.METAL).setId(ResourceKey.create(Registries.BLOCK, id))
					.pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> CLAY_POT = BLOCKS.register("clay_pot",
			id -> new KitchenBlock(blockProperties(0.5F, SoundType.GLASS).setId(ResourceKey.create(Registries.BLOCK, id))
					.pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> PORCELAIN_BOWL = BLOCKS.register("porcelain_bowl",
			id -> new KitchenBlock(blockProperties(0.5F, SoundType.GLASS).setId(ResourceKey.create(Registries.BLOCK, id))
					.pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> RURAL_HEARTH = BLOCKS.register("rural_hearth",
			id -> new RuralHearthBlock(blockProperties(2.5F, SoundType.STONE).setId(ResourceKey.create(Registries.BLOCK, id))
					.lightLevel(state -> state.getValue(BlockStateProperties.LIT) ? 13 : 0)));
	public static final DeferredBlock<Block> WOODEN_BOWL = BLOCKS.register("wooden_bowl",
			id -> new KitchenBlock(blockProperties(0.5F, SoundType.WOOD).setId(ResourceKey.create(Registries.BLOCK, id))
					.pushReaction(PushReaction.DESTROY)));

	public static final DeferredBlock<Block> PORCELAIN_PLATE = BLOCKS.register("porcelain_plate",
			id -> new PorcelainPlateBlock(blockProperties(0.2F, SoundType.GLASS)
					.setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> WHOLE_FISH = BLOCKS.register("whole_fish", id -> new WholeFishBlock(blockProperties(0.3F, SoundType.WOOD)
				.setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> POON_CHOI = feast("poon_choi");
	public static final DeferredBlock<Block> RICE_CAKE = BLOCKS.register("rice_cake", id -> new ServingBlock.Five(blockProperties(0.3F, SoundType.WOOD)
				.setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> DRIED_RED_DATE = BLOCKS.register("dried_red_date", id -> new BowlMealBlock.Dates(blockProperties(0.3F, SoundType.WOOD)
				.setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> DUMPLING_PLATE = BLOCKS.register("dumpling_plate",
			id -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count20(blockProperties(0.3F, SoundType.WOOD).setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> CIBA = BLOCKS.register("ciba",
			id -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count8(blockProperties(0.3F, SoundType.WOOD).setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> LARGE_TANGYUAN_BOWL = BLOCKS.register("large_tangyuan_bowl",
			id -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count8(blockProperties(0.3F, SoundType.WOOD).setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> PULUO = BLOCKS.register("puluo",
			id -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count1(blockProperties(0.3F, SoundType.WOOD).setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> PITIER_MANGDA_SET = BLOCKS.register("pitier_mangda_set",
			id -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count12(blockProperties(0.3F, SoundType.WOOD).setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> GEXI = BLOCKS.register("gexi",
			id -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count1(blockProperties(0.3F, SoundType.WOOD).setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> LANMAN = BLOCKS.register("lanman",
			id -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count1(blockProperties(0.3F, SoundType.WOOD).setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> QUQU_ER_SET = BLOCKS.register("ququ_er_set",
			id -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count8(blockProperties(0.3F, SoundType.WOOD).setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> YOUXIANG_SET = BLOCKS.register("youxiang_set",
			id -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count8(blockProperties(0.3F, SoundType.WOOD).setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> SANZI_SET = BLOCKS.register("sanzi_set",
			id -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count8(blockProperties(0.3F, SoundType.WOOD).setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> BABAO_TEA_SET = BLOCKS.register("babao_tea_set",
			id -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count6(blockProperties(0.3F, SoundType.WOOD).setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> XUEGUAN_SOUP = BLOCKS.register("xueguan_soup",
			id -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count1(blockProperties(0.3F, SoundType.WOOD).setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> CHILI_BONE_SET = BLOCKS.register("chili_bone_set",
			id -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count6(blockProperties(0.3F, SoundType.WOOD).setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> GUIFENG_SOUP = BLOCKS.register("guifeng_soup",
			id -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count1(blockProperties(0.3F, SoundType.WOOD).setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> CHONG_TEA_SET = BLOCKS.register("chong_tea_set",
			id -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count6(blockProperties(0.3F, SoundType.WOOD).setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> WANHUA_TEA_SET = BLOCKS.register("wanhua_tea_set",
			id -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count6(blockProperties(0.3F, SoundType.WOOD).setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> MASHED_FISH = BLOCKS.register("mashed_fish",
			id -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count1(blockProperties(0.3F, SoundType.WOOD).setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> SOUR_FISH = BLOCKS.register("sour_fish",
			id -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count1(blockProperties(0.3F, SoundType.WOOD).setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> STICKY_BEAN_BUN_SET = BLOCKS.register("sticky_bean_bun_set",
			id -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count12(blockProperties(0.3F, SoundType.WOOD).setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> MAN_MEAT_SET = BLOCKS.register("man_meat_set",
			id -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count6(blockProperties(0.3F, SoundType.WOOD).setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> AIJIGE_BO_SET = BLOCKS.register("aijige_bo_set",
			id -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count18(blockProperties(0.3F, SoundType.WOOD).setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> FOOD_STEAMER = BLOCKS.register("food_steamer",
			id -> new top.ctnstudio.yearecho.world.block.festival.TablewareBlock(blockProperties(0.3F, SoundType.WOOD).setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> FOOD_BASKET = BLOCKS.register("food_basket",
			id -> new top.ctnstudio.yearecho.world.block.festival.TablewareBlock(blockProperties(0.3F, SoundType.WOOD).setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> TEA_POT = BLOCKS.register("tea_pot",
			id -> new top.ctnstudio.yearecho.world.block.festival.TablewareBlock(blockProperties(0.3F, SoundType.WOOD).setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> FOOD_CROCK = BLOCKS.register("food_crock",
			id -> new top.ctnstudio.yearecho.world.block.festival.TablewareBlock(blockProperties(0.3F, SoundType.WOOD).setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> FOOD_POT = BLOCKS.register("food_pot",
			id -> new top.ctnstudio.yearecho.world.block.festival.TablewareBlock(blockProperties(0.3F, SoundType.WOOD).setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> SPRING_ROLL_PLATE = BLOCKS.register("spring_roll_plate",
			id -> new top.ctnstudio.yearecho.world.block.festival.SharedMeal.Count8(blockProperties(0.3F, SoundType.WOOD).setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> DUMPLINGS = BLOCKS.register("dumplings", id -> new BowlMealBlock.Dumplings(blockProperties(0.3F, SoundType.GLASS)
				.setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> SAUCE_DISH = BLOCKS.register("sauce_dish", id -> new SauceDishBlock.Empty(blockProperties(0.3F, SoundType.GLASS)
				.setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> SAUCE_DISH_WITH_SAUCE = BLOCKS.register("sauce_dish_with_sauce", id -> new SauceDishBlock(blockProperties(0.3F, SoundType.GLASS)
				.setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> SAUCE_DISH_WITH_VINEGAR = BLOCKS.register("sauce_dish_with_vinegar", id -> new SauceDishBlock(blockProperties(0.3F, SoundType.GLASS)
				.setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> YUANXIAO_BOWL = BLOCKS.register("yuanxiao_bowl", id -> new SweetBowlBlock(blockProperties(0.3F, SoundType.GLASS)
				.setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> TANGYUAN_BOWL = BLOCKS.register("tangyuan_bowl", id -> new SweetBowlBlock.Tangyuan(blockProperties(0.3F, SoundType.GLASS)
				.setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> FRIED_RICE_CAKE = BLOCKS.register("fried_rice_cake", id -> new ServingBlock.Five(blockProperties(0.3F, SoundType.WOOD)
				.setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> RICE_CAKE_WITH_SAUCE = BLOCKS.register("rice_cake_with_sauce", id -> new ServingBlock.Five(blockProperties(0.3F, SoundType.WOOD)
				.setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> FRIED_RICE_CAKE_WITH_SAUCE = BLOCKS.register("fried_rice_cake_with_sauce", id -> new ServingBlock.Five(blockProperties(0.3F, SoundType.WOOD)
				.setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> KITCHEN_GOD_CANDY = BLOCKS.register("kitchen_god_candy", id -> new ServingBlock.Two(blockProperties(0.3F, SoundType.WOOD)
				.setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> LABA_GARLIC = BLOCKS.register("laba_garlic", id -> new ServingBlock.Five(blockProperties(0.3F, SoundType.WOOD)
				.setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> LABA_PORRIDGE = BLOCKS.register("laba_porridge", id -> new ServingBlock(blockProperties(0.3F, SoundType.WOOD)
				.setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	public static final DeferredBlock<Block> KITCHEN_GOD_ALTAR = BLOCKS.register("kitchen_god_altar",
				id -> new Block(BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id))
						.strength(0.3F)
						.noOcclusion()));
	public static final DeferredBlock<CaishenStatueBlock> CAISHEN_STATUE = BLOCKS.register("caishen_statue", id ->
			new CaishenStatueBlock(BlockBehaviour.Properties.of().strength(2).noOcclusion().sound(SoundType.STONE).setId(ResourceKey.create(Registries.BLOCK, id))));
	public static final DeferredBlock<GuzhengStandBlock> GUZHENG_STAND = BLOCKS.register("guzheng_stand", id ->
			new GuzhengStandBlock(BlockBehaviour.Properties.of().strength(1.5F).noOcclusion().sound(SoundType.WOOD).setId(ResourceKey.create(Registries.BLOCK, id))));

	private static DeferredBlock<Block> feast(String name) {
		return BLOCKS.register(name, id -> new FeastBlock(blockProperties(0.3F, SoundType.WOOD)
				.setId(ResourceKey.create(Registries.BLOCK, id)).pushReaction(PushReaction.DESTROY)));
	}

	private static BlockBehaviour.Properties blockProperties(float strength, SoundType sound) {
		return BlockBehaviour.Properties.of()
				.strength(strength)
				.sound(sound)
				.noOcclusion();
	}

	private static BlockBehaviour.Properties fuseProperties() {
		return BlockBehaviour.Properties.of()
				.noCollision()
				.instabreak()
				.sound(SoundType.WOOL)
				.noOcclusion();
	}
}
