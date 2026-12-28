package top.ctnstudio.yearecho.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.gui.ModListScreen;
import net.minecraftforge.forgespi.language.IModInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import top.ctnstudio.yearecho.YearEcho;

import java.util.Optional;

@Mixin(value = ModListScreen.class, remap = false)
public abstract class ModListScreenMixin {
	@Redirect(method = "updateCache", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/forgespi/language/IModInfo;getLogoFile()Ljava/util/Optional;"))
	private Optional<String> yearecho$localizedLogo(IModInfo mod) {
		if (!YearEcho.MOD_ID.equals(mod.getModId())) return mod.getLogoFile();

		var language = Minecraft.getInstance().getLanguageManager().getSelected();
		return Optional.of(language.startsWith("zh_") ? "logo_zh.png" : "logo_en.png");
	}
}
