package top.ctnstudio.yearecho.client.gui.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.common.entity.firework.RocketChairEngine;
import top.ctnstudio.yearecho.common.entity.firework.RocketChairEntity;

public class RocketChairHud {
	private static final Identifier OAK = YearEcho.identifier("textures/gui/rocket_chair_oak.png");
	private static final Identifier BAMBOO = YearEcho.identifier("textures/gui/rocket_chair_bamboo.png");

	public static void render(GuiGraphicsExtractor graphics) {
		var mc = Minecraft.getInstance();
		if (mc.options.hideGui || mc.player == null || !(mc.player.getVehicle() instanceof RocketChairEntity chair)) return;

		var texture = chair.bamboo() ? BAMBOO : OAK;
		int cx = graphics.guiWidth() / 2;
		int top = graphics.guiHeight() - 68;
		float heat = chair.heat();
		int right = cx + 97 + (heat >= 80 ? (chair.tickCount % 2 == 0 ? 1 : -1) : 0);
		boolean flash = (chair.tickCount & 2) == 0;
		gauge(graphics, texture, cx - 115, top, chair.fuel(), false, flash);
		gauge(graphics, texture, right, top, heat, true, flash);
		graphics.centeredText(mc.font, "+" + Math.round(chair.boost() * 100) + "%", right + 9, top - 10, 0xfffff5c5);
	}

	private static void gauge(GuiGraphicsExtractor g, Identifier texture, int x, int y, float percent, boolean heat, boolean flash) {
		boolean warning = heat ? percent >= 80 : percent <= 10;
		if (warning && flash) {
			g.fill(x - 1, y - 1, x + 19, y + 65, 0xafff3434);
		}
		g.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, heat ? 18 : 0, 0, 18, 64, 64, 64);
		int barX = x + 4;
		int bottom = y + 58;
		int width = 10;
		int height = 52;
		if (heat) {
			int limitY = bottom - Math.round(height * RocketChairEngine.CRUISE_HEAT / 100F);
			g.blit(RenderPipelines.GUI_TEXTURED, texture, x + 3, limitY - 3, 36, 52, 12, 6, 64, 64);
		}
		int filled = Math.round(height * percent / 100);
		if (filled > 0) {
			int rows = Math.min(51, filled);
			g.blit(RenderPipelines.GUI_TEXTURED, texture, barX, bottom - filled, heat ? 46F : 36F, 51F - rows, width, filled, width, rows, 64, 64);
		}
		if (warning) {
			g.blit(RenderPipelines.GUI_TEXTURED, texture, x + 5, y + 9, 56, heat ? 8 : 0, 8, 8, 64, 64);
		}
	}
}
