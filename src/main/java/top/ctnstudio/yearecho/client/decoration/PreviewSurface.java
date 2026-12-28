package top.ctnstudio.yearecho.client.decoration;

import java.awt.image.BufferedImage;
import java.util.Arrays;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 用预览框自己的深度缓冲投影模型，GUI 绘制不接触世界实体或粒子系统。 */
class PreviewSurface {
	private static final int WIDTH = 108;
	private static final int HEIGHT = 74;
	private final float[] depth = new float[WIDTH * HEIGHT];
	private final int[] pixels = new int[WIDTH * HEIGHT];
	private final BufferedImage image;
	private final boolean kraft;

	PreviewSurface(BufferedImage image, boolean kraft) {
		this.image = image;
		this.kraft = kraft;
	}

	void clear() {
		Arrays.fill(depth, Float.NEGATIVE_INFINITY);
		Arrays.fill(pixels, 0);
	}

	void face(Matrix4f view, FixtureMesh.Vertex a, FixtureMesh.Vertex b, FixtureMesh.Vertex d, int paper) {
		var origin = view.transformPosition(a.point(), new Vector3f());
		var u = view.transformPosition(d.point(), new Vector3f()).sub(origin);
		var v = view.transformPosition(b.point(), new Vector3f()).sub(origin);
		float area = u.x * v.y - u.y * v.x;
		if (Math.abs(area) < 0.001F) return;

		var normal = view.transformDirection(a.normal(), new Vector3f()).normalize();
		int light = (int) (165 + 90 * Math.max(0, normal.dot(-0.42F, -0.65F, 0.62F)));
		int startX = Math.max(0, (int) (origin.x + Math.min(u.x, 0) + Math.min(v.x, 0)));
		int endX = Math.min(WIDTH, (int) Math.ceil(origin.x + Math.max(u.x, 0) + Math.max(v.x, 0)));
		int startY = Math.max(0, (int) (origin.y + Math.min(u.y, 0) + Math.min(v.y, 0)));
		int endY = Math.min(HEIGHT, (int) Math.ceil(origin.y + Math.max(u.y, 0) + Math.max(v.y, 0)));
		for (int y = startY; y < endY; y++) {
			for (int x = startX; x < endX; x++) {
				float dx = x + 0.5F - origin.x;
				float dy = y + 0.5F - origin.y;
				float s = (dx * v.y - dy * v.x) / area;
				float t = (dy * u.x - dx * u.y) / area;
				if (s < 0 || t < 0 || s >= 1 || t >= 1) continue;

				float z = origin.z + s * u.z + t * v.z;
				int index = y * WIDTH + x;
				if (z <= depth[index]) continue;

				float horizontal = a.horizontal() + s * (d.horizontal() - a.horizontal());
				float vertical = a.vertical() + t * (b.vertical() - a.vertical());
				int color = sample(horizontal, vertical);
				if ((color >>> 24) < 128) continue;

				depth[index] = z;
				pixels[index] = 0xff000000 | PaperPalette.shade(PaperPalette.replace(color, paper, kraft), light);
			}
		}
	}

	private int sample(float u, float v) {
		int x = Math.min(image.getWidth() - 1, Math.max(0, (int) (u * image.getWidth())));
		int y = Math.min(image.getHeight() - 1, Math.max(0, (int) (v * image.getHeight())));
		return image.getRGB(x, y);
	}

	void draw(GuiGraphicsExtractor graphics, int center, int middle) {
		int x0 = center - WIDTH / 2;
		int y0 = middle - HEIGHT / 2;
		for (int y = 0; y < HEIGHT; y++) {
			int x = 0;
			while (x < WIDTH) {
				int start = x;
				int color = pixels[y * WIDTH + x++];
				while (x < WIDTH && pixels[y * WIDTH + x] == color) {
					x++;
				}
				if (color != 0) {
					graphics.fill(x0 + start, y0 + y, x0 + x, y0 + y + 1, color);
				}
			}
		}
	}
}
