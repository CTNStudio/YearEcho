package top.ctnstudio.yearecho.registry;

import top.ctnstudio.yearecho.world.menu.DecorationDialogMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.world.menu.RedEnvelopeMenu;
import top.ctnstudio.yearecho.world.menu.WorkbenchMenu;

public final class EnvelopeMenus {
	public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, YearEcho.MOD_ID);
	public static final DeferredHolder<MenuType<?>, MenuType<RedEnvelopeMenu>> RED_ENVELOPE =
			MENUS.register("red_envelope", () -> new MenuType<>(RedEnvelopeMenu::new, FeatureFlags.VANILLA_SET));
	public static final DeferredHolder<MenuType<?>, MenuType<DecorationDialogMenu>> DECORATION_DIALOG =
			MENUS.register("decoration_dialog", () -> new MenuType<>(DecorationDialogMenu::new, FeatureFlags.VANILLA_SET));
	public static final DeferredHolder<MenuType<?>, MenuType<WorkbenchMenu>> WORKBENCH =
			MENUS.register("firework_workbench", () -> new MenuType<>(WorkbenchMenu::new, FeatureFlags.VANILLA_SET));
}
