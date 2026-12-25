package top.ctnstudio.yearecho.client.creative;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;

import static top.ctnstudio.yearecho.util.client.creative.CreativeTabBannerUtil.GRID_LEFT;
import static top.ctnstudio.yearecho.util.client.creative.CreativeTabBannerUtil.GRID_TOP;
import static top.ctnstudio.yearecho.util.client.creative.CreativeTabBannerUtil.ROW_HEIGHT;
import static top.ctnstudio.yearecho.util.client.creative.CreativeTabBannerUtil.VISIBLE_ROWS;
import static top.ctnstudio.yearecho.util.client.creative.CreativeTabBannerUtil.WIDTH;
import static top.ctnstudio.yearecho.util.client.creative.CreativeTabBannerUtil.left;
import static top.ctnstudio.yearecho.util.client.creative.CreativeTabBannerUtil.top;

public class CreativeTabScreenRenderer {
	public static void render(CreativeModeInventoryScreen screen, CreativeTabScreenState.Access access, GuiGraphics graphics) {
		var state = access.yearEcho$creativeState();
		if (state.banners.isEmpty()) {
			return;
		}

		int first = state.firstRow(access.yearEcho$scroll());
		// 容器前景已平移，裁剪仍使用屏幕绝对坐标。
		graphics.enableScissor(left(screen), top(screen, 0), left(screen) + WIDTH, top(screen, VISIBLE_ROWS));
		try {
			for (var banner : state.banners) {
				int row = banner.row() - first;
				if (row <= -CreativeTabScreenState.BANNER_ROWS || row >= VISIBLE_ROWS) {
					continue;
				}
				drawBanner(graphics, banner, GRID_LEFT, GRID_TOP + row * ROW_HEIGHT);
			}
		} finally {
			graphics.disableScissor();
		}
	}

	private static void drawBanner(GuiGraphics graphics, CreativeTabScreenState.Banner banner, int x, int y) {
		int height = CreativeTabScreenState.BANNER_ROWS * ROW_HEIGHT;
		graphics.blit(banner.group().sprite(), x, y, 0, 0, WIDTH, height, WIDTH, height);
		var font = Minecraft.getInstance().font;
		var title = banner.group().title();
		float scale = Math.min(1.0F, 78.0F / Math.max(1, font.width(title)));
		var pose = graphics.pose();
		pose.pushPose();
		pose.translate(x + WIDTH / 2, y + height / 2, 0);
		pose.scale(scale, scale, 1);
		graphics.drawCenteredString(font, title, 0, -font.lineHeight / 2, 0xffffedbd);
		pose.popPose();
	}
}
