package top.ctnstudio.yearecho.mixin.client;

import top.ctnstudio.yearecho.client.instrument.ClientEventHandler;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
	// In 1.20.1 perspective and smooth camera precede the hotbar loop.
	@Redirect(method = "handleKeybinds", at = @At(value = "INVOKE", ordinal = 2,
			target = "Lnet/minecraft/client/KeyMapping;consumeClick()Z"), require = 1, allow = 1)
	private boolean yearEchoInstrument$handleHotbarKey(KeyMapping mapping) {
		if (!ClientEventHandler.isPerforming()) return mapping.consumeClick();

		while (mapping.consumeClick()) {
			// Discard queued hotbar changes while playing.
		}
		return false;
	}
}
