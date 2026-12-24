package top.ctnstudio.yearecho.client.gui;

import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import top.ctnstudio.yearecho.YearEcho;

public final class FestivalWidgets {
	public static final int INK = 0xFF404040;
	public static final int WHITE = 0xFFFFFFFF;
	private static final Identifier ATLAS = YearEcho.identifier("textures/gui/festival_widgets.png");
	private static final Identifier CONTAINER = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
	private static final Identifier BUTTON = Identifier.withDefaultNamespace("widget/button");
	private static final Identifier BUTTON_HIGHLIGHTED = Identifier.withDefaultNamespace("widget/button_highlighted");
	private static final Identifier BUTTON_DISABLED = Identifier.withDefaultNamespace("widget/button_disabled");
	private static final Identifier SLIDER = Identifier.withDefaultNamespace("widget/slider");
	private static final Identifier SLIDER_HANDLE = Identifier.withDefaultNamespace("widget/slider_handle");
	private static final Identifier SLIDER_HANDLE_HIGHLIGHTED = Identifier.withDefaultNamespace("widget/slider_handle_highlighted");

	public enum Tile { PANEL, BUTTON, HOVER, SELECTED, DISABLED, SLOT, PREVIEW, TRACK, KNOB, CONFIRM, FOCUS, JOIN }

	public static void draw(GuiGraphicsExtractor graphics, Tile tile, int left, int top, int width, int height) {
		if (width <= 0 || height <= 0) return;
		var sprite = switch (tile) {
			case BUTTON -> BUTTON;
			case SELECTED, CONFIRM, HOVER -> BUTTON_HIGHLIGHTED;
			case DISABLED -> BUTTON_DISABLED;
			case TRACK -> SLIDER;
			case KNOB -> SLIDER_HANDLE;
			case FOCUS -> SLIDER_HANDLE_HIGHLIGHTED;
			default -> null;
		};
		if (sprite != null) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, left, top, width, height);
			return;
		}
		if (tile == Tile.JOIN || width < 9 || height < 9) {
			region(graphics, CONTAINER, left, top, width, height, 10, 20, 1, 1);
			return;
		}
		drawFrame(graphics, tile, left, top, width, height);
	}

	private static void drawFrame(GuiGraphicsExtractor graphics, Tile tile, int left, int top, int width, int height) {
		boolean panel = tile == Tile.PANEL;
		int edge = panel ? 4 : 1;
		int sourceLeft = panel ? 0 : 7;
		int sourceTop = panel ? 0 : 17;
		int sourceRight = panel ? 172 : 24;
		int sourceBottom = panel ? 218 : 34;
		for (int row = 0; row < 3; row++) {
			int destY = top + (row == 2 ? height - edge : row * edge);
			int sourceY = row == 2 ? sourceBottom : sourceTop + row * edge;
			int destHeight = row == 1 ? height - 2 * edge : edge;
			int sourceHeight = row == 1 ? 1 : edge;
			region(graphics, CONTAINER, left, destY, edge, destHeight, sourceLeft, sourceY, edge, sourceHeight);
			region(graphics, CONTAINER, left + edge, destY, width - 2 * edge, destHeight,
					sourceLeft + edge, sourceY, 1, sourceHeight);
			region(graphics, CONTAINER, left + width - edge, destY, edge, destHeight,
					sourceRight, sourceY, edge, sourceHeight);
		}
	}

	public static void button(GuiGraphicsExtractor graphics, int left, int top, int width, int height,
	                          boolean enabled, boolean selected, boolean hovered) {
		Tile skin = !enabled ? Tile.DISABLED : hovered ? Tile.HOVER : selected ? Tile.SELECTED : Tile.BUTTON;
		draw(graphics, skin, left, top, width, height);
	}

	public static void marker(GuiGraphicsExtractor graphics, int left, int top, boolean closed) {
		region(graphics, ATLAS, left, top, 7, 7, closed ? 200 : 208, 20, 7, 7);
	}

	public static void sky(GuiGraphicsExtractor graphics, int left, int top, int width, int height) {
		draw(graphics, Tile.PREVIEW, left, top, width, height);
		region(graphics, ATLAS, left + 2, top + 2, width - 4, height - 4, 0, 20, 128, 128);
	}

	public static void canvas(GuiGraphicsExtractor graphics, int width, int height) {
		for (int top = 0; top < height; top += 64) {
			for (int left = 0; left < width; left += 64) {
				region(graphics, ATLAS, left, top, 64, 64, 132, 20, 64, 64);
			}
		}
	}

	private static void region(GuiGraphicsExtractor graphics, Identifier texture, int left, int top, int width, int height,
	                         int sourceX, int sourceY, int sourceWidth, int sourceHeight) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, texture, left, top, (float)sourceX, (float)sourceY, width, height, sourceWidth, sourceHeight, 256, 256);
	}
}
