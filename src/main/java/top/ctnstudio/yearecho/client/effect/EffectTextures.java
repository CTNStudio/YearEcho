package top.ctnstudio.yearecho.client.effect;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import top.ctnstudio.yearecho.YearEcho;

public class EffectTextures {
	public static final Identifier WHITE = YearEcho.identifier("dynamic/effect_white");

	public static void reload() {
		var texture = new DynamicTexture("YearEcho effect white", 1, 1, true);
		texture.getPixels().setPixel(0, 0, 0xFFFFFFFF);
		texture.upload();
		Minecraft.getInstance().getTextureManager().register(WHITE, texture);
	}
}
