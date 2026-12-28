package top.ctnstudio.yearecho.events.client;

import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.common.firework.CrackerProgram;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.world.block.firecracker.FuseWireBlock;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;

@EventBusSubscriber(modid = YearEcho.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class FuseWireColorEvents {
	@SubscribeEvent
	public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
		event.register((state, level, pos, tintIndex) ->
						tintIndex == 0 && state.getBlock() instanceof FuseWireBlock wire
								? 0xFF000000 | wire.tier().colorRgb() : -1,
				YearEchoBlocks.GREEN_FUSE.get(), YearEchoBlocks.YELLOW_FUSE.get(), YearEchoBlocks.RED_FUSE.get(), YearEchoBlocks.WHITE_FUSE.get());
	}

	@SubscribeEvent
	public static void registerPaper(RegisterColorHandlersEvent.Item event) {
		event.register((stack, layer) -> layer == 0 ? CrackerProgram.tint(stack) : -1,
				YearEchoItems.FIRECRACKER_NORMAL.get(), YearEchoItems.FIRECRACKER_SNAP.get(),
				YearEchoItems.FIRECRACKER_LARGE.get(), YearEchoItems.FIRECRACKER_CHAIN.get(),
				YearEchoItems.FIRECRACKER_TWO_STAGE.get(), YearEchoItems.FIRECRACKER_MATCH.get(),
				YearEchoItems.SKY_MONKEY.get(), YearEchoItems.BIG_RED_FIRECRACKER.get());
	}
}
