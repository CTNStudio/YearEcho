package top.ctnstudio.yearecho.events.client;

import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.world.item.Item;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.common.firework.CrackerProgram;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.world.block.firecracker.FuseWireBlock;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;

@EventBusSubscriber(modid = YearEcho.MOD_ID, value = Dist.CLIENT)
public class FuseWireColorEvents {
	@SubscribeEvent
	public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
		event.register((state, level, pos, tintIndex) ->
						tintIndex == 0 && state.getBlock() instanceof FuseWireBlock wire
								? 0xFF000000 | wire.tier().colorRgb() : -1,
				YearEchoBlocks.GREEN_FUSE.get(), YearEchoBlocks.YELLOW_FUSE.get(), YearEchoBlocks.RED_FUSE.get(), YearEchoBlocks.WHITE_FUSE.get());
	}

	@SubscribeEvent
	public static void registerPaper(RegisterColorHandlersEvent.Item event) {
		event.register((stack, layer) -> layer == 1 ? CrackerProgram.tint(stack) : -1,
				wrappers());
	}

	static void registerWrapped(FMLClientSetupEvent event) {
		event.enqueueWork(() -> {
			for (var item : wrappers()) {
				ItemProperties.register(item, YearEcho.id("wrapped"),
						(stack, level, entity, seed) -> CrackerProgram.tint(stack) == -1 ? 0.0F : 1.0F);
			}
		});
	}

	private static Item[] wrappers() {
		return new Item[]{YearEchoItems.FIRECRACKER_NORMAL.get(), YearEchoItems.FIRECRACKER_SNAP.get(),
				YearEchoItems.FIRECRACKER_LARGE.get(), YearEchoItems.FIRECRACKER_CHAIN.get(),
				YearEchoItems.FIRECRACKER_TWO_STAGE.get(), YearEchoItems.FIRECRACKER_MATCH.get(),
				YearEchoItems.SKY_MONKEY.get(), YearEchoItems.BIG_RED_FIRECRACKER.get()};
	}
}
