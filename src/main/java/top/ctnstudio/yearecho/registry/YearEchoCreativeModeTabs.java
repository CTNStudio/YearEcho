package top.ctnstudio.yearecho.registry;

import top.ctnstudio.yearecho.registry.CreativeCatalog.Section;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.common.gameplay.firework.Fireworks;
import top.ctnstudio.yearecho.api.creative.CreativeTabLayout;

import java.util.List;
import java.util.Locale;

public class YearEchoCreativeModeTabs {
	public static final String TITLE_KEY = "itemGroup.yearecho.main";

	private static final DeferredRegister<CreativeModeTab> TABS =
			DeferredRegister.create(Registries.CREATIVE_MODE_TAB, YearEcho.MOD_ID);

	public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("main", () ->
			CreativeModeTab.builder()
					.title(Component.translatable(TITLE_KEY))
					.icon(() -> YearEchoItems.FIRECRACKER_NORMAL.get().getDefaultInstance())
					.displayItems((parameters, output) -> CreativeCatalog.display(output))
					.build());

	public static void register(IEventBus bus) {
		TABS.register(bus);
		var layout = CreativeTabLayout.builder();
		for (var section : Section.values()) {
			String name = section.name().toLowerCase(Locale.ROOT);
			layout.group(YearEcho.id(name), Component.translatable("creative.yearecho.banner." + name), section.ordinal(),
					YearEcho.id("textures/gui/creative/" + name + ".png"), true,
					stack -> CreativeCatalog.matches(stack, section));
		}
		CreativeTabLayout.register(MAIN.getKey(), layout.build());
	}

	static void setFlight(ItemStack rocket, int flight) {
		YearEchoDataComponents.FIREWORKS.set(rocket, new Fireworks(flight, List.of()));
	}
}
