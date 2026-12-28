package top.ctnstudio.yearecho.registry;

import top.ctnstudio.yearecho.world.blockentity.festival.RuralHearthEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.world.blockentity.festival.PorcelainPlateBlockEntity;
import top.ctnstudio.yearecho.world.blockentity.festival.WholeFishBlockEntity;
import top.ctnstudio.yearecho.world.blockentity.festival.ServingBlockEntity;
import top.ctnstudio.yearecho.world.blockentity.firecracker.FuseWireBlockEntity;
import top.ctnstudio.yearecho.world.block.decoration.FestivalFixture;
import top.ctnstudio.yearecho.world.blockentity.decoration.PaperEntity;
import top.ctnstudio.yearecho.world.blockentity.granular.GrainCell;

@SuppressWarnings("DataFlowIssue")
public class YearEchoBlockEntityTypes {
	public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
			DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, YearEcho.MOD_ID);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FuseWireBlockEntity>> FUSE_WIRE =
			BLOCK_ENTITIES.register("fuse_wire", () ->
					BlockEntityType.Builder.of(FuseWireBlockEntity::new,
							YearEchoBlocks.GREEN_FUSE.get(),
							YearEchoBlocks.YELLOW_FUSE.get(),
							YearEchoBlocks.RED_FUSE.get(),
							YearEchoBlocks.WHITE_FUSE.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GrainCell>> GRAIN_CELL =
			BLOCK_ENTITIES.register("grain_cell", () -> BlockEntityType.Builder.of(GrainCell::new, YearEchoBlocks.DUSTPAN.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PaperEntity>> PAPER =
			BLOCK_ENTITIES.register("paper", () ->
					BlockEntityType.Builder.of(PaperEntity::new,
							YearEchoBlocks.FU.get(), YearEchoBlocks.DIAMOND_PAINTING.get(),
							YearEchoBlocks.QIN_QIONG_PRINT.get(), YearEchoBlocks.YUCHI_GONG_PRINT.get(),
							YearEchoBlocks.ZHONG_KUI_PRINT.get(), YearEchoBlocks.CAISHEN_PRINT.get(),
							YearEchoBlocks.VERTICAL_COUPLET.get(),
							YearEchoBlocks.COUPLET_BANNER.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RuralHearthEntity>> RURAL_HEARTH =
			BLOCK_ENTITIES.register("rural_hearth", () -> BlockEntityType.Builder.of(
					RuralHearthEntity::new, YearEchoBlocks.RURAL_HEARTH.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WholeFishBlockEntity>> WHOLE_FISH =
			BLOCK_ENTITIES.register("whole_fish", () -> BlockEntityType.Builder.of(
					WholeFishBlockEntity::new, YearEchoBlocks.WHOLE_FISH.get()).build(null));
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ServingBlockEntity>> SERVING =
			BLOCK_ENTITIES.register("serving", () -> BlockEntityType.Builder.of(
					ServingBlockEntity::new, YearEchoBlocks.RICE_CAKE.get(),
					YearEchoBlocks.YUANXIAO_BOWL.get(),
					YearEchoBlocks.TANGYUAN_BOWL.get(),
					YearEchoBlocks.DRIED_RED_DATE.get(),
					YearEchoBlocks.DUMPLING_PLATE.get(),
					YearEchoBlocks.CIBA.get(),
					YearEchoBlocks.LARGE_TANGYUAN_BOWL.get(),
					YearEchoBlocks.PULUO.get(),
					YearEchoBlocks.PITIER_MANGDA_SET.get(),
					YearEchoBlocks.GEXI.get(),
					YearEchoBlocks.LANMAN.get(),
					YearEchoBlocks.QUQU_ER_SET.get(),
					YearEchoBlocks.YOUXIANG_SET.get(),
					YearEchoBlocks.SANZI_SET.get(),
					YearEchoBlocks.BABAO_TEA_SET.get(),
					YearEchoBlocks.XUEGUAN_SOUP.get(),
					YearEchoBlocks.CHILI_BONE_SET.get(),
					YearEchoBlocks.GUIFENG_SOUP.get(),
					YearEchoBlocks.CHONG_TEA_SET.get(),
					YearEchoBlocks.WANHUA_TEA_SET.get(),
					YearEchoBlocks.MASHED_FISH.get(),
					YearEchoBlocks.SOUR_FISH.get(),
					YearEchoBlocks.STICKY_BEAN_BUN_SET.get(),
					YearEchoBlocks.MAN_MEAT_SET.get(),
					YearEchoBlocks.AIJIGE_BO_SET.get(),
					YearEchoBlocks.SPRING_ROLL_PLATE.get(),
					YearEchoBlocks.DUMPLINGS.get(),
					YearEchoBlocks.SAUCE_DISH_WITH_SAUCE.get(),
					YearEchoBlocks.SAUCE_DISH_WITH_VINEGAR.get(),
					YearEchoBlocks.FRIED_RICE_CAKE.get(),
					YearEchoBlocks.RICE_CAKE_WITH_SAUCE.get(),
					YearEchoBlocks.FRIED_RICE_CAKE_WITH_SAUCE.get(),
					YearEchoBlocks.KITCHEN_GOD_CANDY.get(),
					YearEchoBlocks.LABA_GARLIC.get(),
					YearEchoBlocks.LABA_PORRIDGE.get()).build(null));
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PorcelainPlateBlockEntity>> PORCELAIN_PLATE =
			BLOCK_ENTITIES.register("porcelain_plate", () -> BlockEntityType.Builder.of(
					PorcelainPlateBlockEntity::new, YearEchoBlocks.PORCELAIN_PLATE.get()).build(null));

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FestivalFixture.Display>> FESTIVAL_FIXTURE =
			BLOCK_ENTITIES.register("festival_fixture", () ->
					BlockEntityType.Builder.of(FestivalFixture.Display::new,
							YearEchoBlocks.RED_LANTERN.get(), YearEchoBlocks.FESTIVAL_LANTERN.get(),
							YearEchoBlocks.MEDIUM_RED_LANTERN.get(), YearEchoBlocks.LARGE_RED_LANTERN.get(),
							YearEchoBlocks.MEDIUM_FESTIVAL_LANTERN.get(), YearEchoBlocks.LARGE_FESTIVAL_LANTERN.get(),
							YearEchoBlocks.INCENSE_BURNER.get(),
							YearEchoBlocks.INCENSE.get()).build(null));
}
