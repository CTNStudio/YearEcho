package top.ctnstudio.yearecho.client.firework;

import top.ctnstudio.yearecho.api.firework.FireworkCanvas;
import top.ctnstudio.yearecho.api.firework.FireworkProgram.Shape;
import top.ctnstudio.yearecho.api.firework.FireworkProgram.Shot;

import java.awt.Color;
import java.awt.Font;
import java.awt.image.BufferedImage;
import java.util.Arrays;

final class CanvasEditor {
	final byte[] pixels;
	int ink = 15;
	int brush = 1;
	String text = "";

	CanvasEditor(Shot shot) {
		pixels = shot.canvas().copy();
		if (shot.shape() != Shape.CUSTOM || !shot.canvas().encode().isEmpty()) return;
		for (int i = 0; i < pixels.length; i++) {
			int bit = i / 2048 * 8 + i % 128 / 16;
			if ((shot.pattern() & (1L << bit)) != 0) {
				pixels[i] = (byte) ink;
			}
		}
	}

	void paint(int x, int y, boolean erase) {
		for (int row = Math.max(0, y - brush / 2); row <= Math.min(127, y + brush / 2); row++) {
			for (int col = Math.max(0, x - brush / 2); col <= Math.min(127, x + brush / 2); col++) {
				pixels[row * 128 + col] = erase ? 0 : (byte) ink;
			}
		}
	}

	void stamp(String phrase, int layout) {
		int[] codes = phrase.codePoints().toArray();
		if (codes.length == 0) return;
		int cols = layout == 0 ? codes.length : layout == 1 ? 1 : (int) Math.ceil(Math.sqrt(codes.length));
		int rows = (codes.length + cols - 1) / cols;
		int side = 124 / Math.max(rows, cols);
		var image = new BufferedImage(128, 128, BufferedImage.TYPE_BYTE_BINARY);
		var graphics = image.createGraphics();
		try {
			graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(1, side * 9 / 10)));
			graphics.setColor(Color.WHITE);
			var metrics = graphics.getFontMetrics();
			for (int i = 0; i < codes.length; i++) {
				String glyph = Character.toString(codes[i]);
				int x = (128 - cols * side) / 2 + i % cols * side;
				int y = (128 - rows * side) / 2 + i / cols * side;
				graphics.drawString(glyph, x + (side - metrics.stringWidth(glyph)) / 2,
						y + (side - metrics.getHeight()) / 2 + metrics.getAscent());
			}
		} finally {
			graphics.dispose();
		}
		Arrays.fill(pixels, (byte) 0);
		for (int i = 0; i < pixels.length; i++) {
			if ((image.getRGB(i % 128, i / 128) & 255) != 0) {
				pixels[i] = (byte) ink;
			}
		}
	}

	FireworkCanvas snapshot() {
		return FireworkCanvas.of(pixels);
	}
}
