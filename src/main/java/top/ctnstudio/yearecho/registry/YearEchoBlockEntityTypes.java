package top.ctnstudio.yearecho.registry;

import top.ctnstudio.yearecho.world.blockentity.festival.PorcelainPlateBlockEntity;
import top.ctnstudio.yearecho.world.blockentity.granular.GrainCell;
import top.ctnstudio.yearecho.world.block.decoration.FestivalFixture;
import top.ctnstudio.yearecho.world.blockentity.decoration.PaperEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.world.blockentity.firecracker.FirecrackerBlockEntity;
import top.ctnstudio.yearecho.world.blockentity.firecracker.FuseWireBlockEntity;
import top.ctnstudio.yearecho.world.blockentity.geo.GeoPropBlockEntity;

@SuppressWarnings("DataFlowIssue")
public class YearEchoBlockEntityTypes {
	public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
			DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, YearEcho.MOD_ID);

	public static final RegistryObject<BlockEntityType<GrainCell>> GRAIN_CELL =
			BLOCK_ENTITIES.register("grain_cell", () -> BlockEntityType.Builder.of(GrainCell::new, YearEchoBlocks.DUSTPAN.get()).build(null));
	public static final RegistryObject<BlockEntityType<FirecrackerBlockEntity>> FIRECRACKER_NORMAL =
			BLOCK_ENTITIES.register("firecracker_normal", () ->
					BlockEntityType.Builder.of(FirecrackerBlockEntity::new,
							YearEchoBlocks.FIRECRACKER_NORMAL.get(),
							YearEchoBlocks.FIRECRACKER_MATCH.get()).build(null));

	public static final RegistryObject<BlockEntityType<GeoPropBlockEntity>> GEO_PROP =
			BLOCK_ENTITIES.register("geo_prop", () ->
					BlockEntityType.Builder.of(GeoPropBlockEntity::new,
							YearEchoBlocks.FIRECRACKER_TWO_STAGE.get(),
							YearEchoBlocks.FIREWORK_TUBE_NORMAL.get(),
							YearEchoBlocks.FIREWORK_TUBE_LARGE.get(),
							YearEchoBlocks.FIRECRACKER_CHAIN.get()).build(null));

	public static final RegistryObject<BlockEntityType<PorcelainPlateBlockEntity>> PORCELAIN_PLATE =
			BLOCK_ENTITIES.register("porcelain_plate", () -> BlockEntityType.Builder.of(PorcelainPlateBlockEntity::new,
					YearEchoBlocks.PORCELAIN_PLATE.get()).build(null));

	public static final RegistryObject<BlockEntityType<FuseWireBlockEntity>> FUSE_WIRE =
			BLOCK_ENTITIES.register("fuse_wire", () ->
					BlockEntityType.Builder.of(FuseWireBlockEntity::new,
							YearEchoBlocks.GREEN_FUSE.get(),
							YearEchoBlocks.YELLOW_FUSE.get(),
							YearEchoBlocks.RED_FUSE.get(),
							YearEchoBlocks.WHITE_FUSE.get()).build(null));

	public static final RegistryObject<BlockEntityType<PaperEntity>> PAPER =
			BLOCK_ENTITIES.register("paper", () ->
					BlockEntityType.Builder.of(PaperEntity::new,
							YearEchoBlocks.FU.get(), YearEchoBlocks.DIAMOND_PAINTING.get(),
							YearEchoBlocks.QIN_QIONG_PRINT.get(), YearEchoBlocks.YUCHI_GONG_PRINT.get(),
							YearEchoBlocks.ZHONG_KUI_PRINT.get(), YearEchoBlocks.CAISHEN_PRINT.get(),
							YearEchoBlocks.VERTICAL_COUPLET.get(),
							YearEchoBlocks.COUPLET_BANNER.get()).build(null));

	public static final RegistryObject<BlockEntityType<FestivalFixture.Display>> FESTIVAL_FIXTURE =
			BLOCK_ENTITIES.register("festival_fixture", () ->
					BlockEntityType.Builder.of(FestivalFixture.Display::new,
							YearEchoBlocks.RED_LANTERN.get(), YearEchoBlocks.FESTIVAL_LANTERN.get(),
							YearEchoBlocks.MEDIUM_RED_LANTERN.get(), YearEchoBlocks.LARGE_RED_LANTERN.get(),
							YearEchoBlocks.MEDIUM_FESTIVAL_LANTERN.get(), YearEchoBlocks.LARGE_FESTIVAL_LANTERN.get(),
							YearEchoBlocks.INCENSE_BURNER.get(),
							YearEchoBlocks.INCENSE.get()).build(null));
}
