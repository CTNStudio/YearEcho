package top.ctnstudio.yearecho.registry;

import top.ctnstudio.yearecho.registry.CreativeCatalog.Section;
import java.util.Locale;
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
		var layout = CreativeTabLayout.builder().toggleFilters();
		for (Section section : Section.values()) {
			var label = Component.translatable(section == Section.OTHER ? CreativeTabLayout.OTHER_TITLE_KEY
					: "creative.yearecho.filter." + section.name().toLowerCase(Locale.ROOT));
			layout.filter(label, label, stack -> CreativeCatalog.matches(stack, section));
		}
		var fireworks = YearEcho.identifier("fireworks");
		layout.group(fireworks, Component.translatable("creative.yearecho.group.fireworks"), 0, null, false,
				stack -> stack.is(YearEchoItemTags.FIREWORKS));
		layout.childGroup(fireworks, YearEcho.identifier("firecrackers"), Component.translatable("creative.yearecho.group.firecrackers"),
				1, false, stack -> stack.is(YearEchoItemTags.FIRECRACKERS));
		layout.childGroup(fireworks, YearEcho.identifier("tubes"), Component.translatable("creative.yearecho.group.tubes"),
				2, false, stack -> stack.is(YearEchoItemTags.FIREWORK_TUBES));
		layout.group(YearEcho.identifier("lanterns"), Component.translatable("creative.yearecho.group.lanterns"), 3, null, false,
				stack -> stack.is(YearEchoItemTags.LANTERNS));
		CreativeTabLayout.register(MAIN.getKey(), layout.build());
	}

	static void setFlight(ItemStack rocket, int flight) {
		YearEchoDataComponents.FIREWORKS.set(rocket, new Fireworks(flight, List.of()));
	}
}
