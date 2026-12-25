package top.ctnstudio.yearecho.events.client;

import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.client.event.ContainerScreenEvent;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.client.creative.CreativeTabScreenRenderer;
import top.ctnstudio.yearecho.client.creative.CreativeTabScreenState;

@EventBusSubscriber(modid = YearEcho.MOD_ID, value = Dist.CLIENT)
public class CreativeInventoryEvents {
	@SubscribeEvent
	public static void render(ContainerScreenEvent.Render.Foreground event) {
		if (event.getContainerScreen() instanceof CreativeModeInventoryScreen screen
				&& screen instanceof CreativeTabScreenState.Access access) {
			CreativeTabScreenRenderer.render(screen, access, event.getGuiGraphics());
		}
	}
}
