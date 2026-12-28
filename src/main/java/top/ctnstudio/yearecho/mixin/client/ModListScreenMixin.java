package top.ctnstudio.yearecho.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.gui.ModListScreen;
import net.neoforged.neoforgespi.language.IModInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ctnstudio.yearecho.YearEcho;

import java.util.Optional;

@Mixin(value = ModListScreen.class, remap = false)
public abstract class ModListScreenMixin {
	@WrapOperation(method = "updateCache", at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforgespi/language/IModInfo;getLogoFile()Ljava/util/Optional;"))
	private Optional<String> yearecho$localizedLogo(IModInfo mod, Operation<Optional<String>> original) {
		if (!YearEcho.MOD_ID.equals(mod.getModId())) return original.call(mod);

		var language = Minecraft.getInstance().getLanguageManager().getSelected();
		return Optional.of(language.startsWith("zh_") ? "logo_zh.png" : "logo_en.png");
	}
}
