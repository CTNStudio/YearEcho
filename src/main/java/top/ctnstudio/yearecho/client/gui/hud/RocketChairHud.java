package top.ctnstudio.yearecho.client.gui.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import top.ctnstudio.yearecho.common.entity.firework.RocketChairEntity;

public class RocketChairHud {
	public static void render(GuiGraphicsExtractor graphics) {
		Minecraft game = Minecraft.getInstance();
		if (game.options.hideGui || game.player == null || !(game.player.getVehicle() instanceof RocketChairEntity chair)) return;

		Component status = Component.translatable("hud.yearecho.rocket_chair", chair.fuel(), chair.heat());
		int left = (graphics.guiWidth() - game.font.width(status)) / 2;
		int top = graphics.guiHeight() - 74;
		graphics.fill(left - 5, top - 3, left + game.font.width(status) + 5, top + 12, 0x99000000);
		graphics.text(game.font, status, left, top, chair.heat() >= 80 ? 0xFFFF7040 : 0xFFFFDE80);
	}
}
