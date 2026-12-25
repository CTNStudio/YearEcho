package top.ctnstudio.yearecho.client.creative;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.renderer.RenderPipelines;

import static top.ctnstudio.yearecho.util.client.creative.CreativeTabBannerUtil.ROW_HEIGHT;
import static top.ctnstudio.yearecho.util.client.creative.CreativeTabBannerUtil.VISIBLE_ROWS;
import static top.ctnstudio.yearecho.util.client.creative.CreativeTabBannerUtil.WIDTH;
import static top.ctnstudio.yearecho.util.client.creative.CreativeTabBannerUtil.left;
import static top.ctnstudio.yearecho.util.client.creative.CreativeTabBannerUtil.top;

public class CreativeTabScreenRenderer {
	public static void render(CreativeModeInventoryScreen screen, CreativeTabScreenState.Access access, GuiGraphicsExtractor graphics) {
		var state = access.yearEcho$creativeState();
		if (state.banners.isEmpty()) {
			return;
		}

		int first = state.firstRow(access.yearEcho$scroll());
		int x = left(screen);
		graphics.enableScissor(x, top(screen, 0), x + WIDTH, top(screen, VISIBLE_ROWS));
		try {
			for (var banner : state.banners) {
				int row = banner.row() - first;
				if (row <= -CreativeTabScreenState.BANNER_ROWS || row >= VISIBLE_ROWS) {
					continue;
				}
				drawBanner(graphics, banner, x, top(screen, row));
			}
		} finally {
			graphics.disableScissor();
		}
	}

	private static void drawBanner(GuiGraphicsExtractor graphics, CreativeTabScreenState.Banner banner, int x, int y) {
		int height = CreativeTabScreenState.BANNER_ROWS * ROW_HEIGHT;
		graphics.blit(RenderPipelines.GUI_TEXTURED, banner.group().sprite(), x, y, 0, 0, WIDTH, height, WIDTH, height);
		var font = Minecraft.getInstance().font;
		var title = banner.group().title();
		float scale = Math.min(1.0F, 78.0F / Math.max(1, font.width(title)));
		var pose = graphics.pose();
		pose.pushMatrix();
		pose.translate(x + WIDTH / 2, y + height / 2);
		pose.scale(scale, scale);
		graphics.centeredText(font, title, 0, -font.lineHeight / 2, 0xffffedbd);
		pose.popMatrix();
	}
}
