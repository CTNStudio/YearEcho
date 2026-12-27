package top.ctnstudio.yearecho.events.client;

import top.ctnstudio.yearecho.client.instrument.ClientEventHandler;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import top.ctnstudio.yearecho.client.instrument.ModKeyBindings;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.client.festival.GuzhengScreen;
import top.ctnstudio.yearecho.registry.GuzhengMenus;

@EventBusSubscriber(modid = YearEcho.MOD_ID, value = Dist.CLIENT)
public final class GuzhengClient {
	@SubscribeEvent
	public static void register(RegisterMenuScreensEvent event) {
		event.register(GuzhengMenus.GUZHENG.get(), GuzhengScreen::new);
	}
	@SubscribeEvent
	public static void keys(RegisterKeyMappingsEvent event) {
		ModKeyBindings.registerKeyMappings(event);
	}

	@SubscribeEvent
	public static void keyInput(InputEvent.Key event) {
		ClientEventHandler.onKeyInput(event);
	}

	@SubscribeEvent
	public static void mouseInput(InputEvent.MouseButton.Pre event) {
		ClientEventHandler.onMouseButton(event);
	}

	@SubscribeEvent
	public static void movement(MovementInputUpdateEvent event) {
		ClientEventHandler.onMovement(event);
	}

}
