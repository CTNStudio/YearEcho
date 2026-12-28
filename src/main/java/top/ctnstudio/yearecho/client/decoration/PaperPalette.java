package top.ctnstudio.yearecho.client.decoration;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import top.ctnstudio.yearecho.YearEcho;

/** 保留非纸皮像素，只用纸皮的明暗塑形。 */
public class PaperPalette {
	private static final Map<Key, ResourceLocation> TEXTURES = new HashMap<>();

	public static int replace(int argb, int paper, boolean kraft) {
		if ((argb >>> 24) == 0 || paper == -1) return argb;

		int red = argb >> 16 & 255;
		int green = argb >> 8 & 255;
		int blue = argb & 255;
		boolean wrapper = kraft ? red > green && red - blue >= 10
				: red >= 40 && red * 2 > green * 3 && blue + 10 >= green && red > blue;
		if (!wrapper) return argb;

		int light = Math.min(255, 64 + red);
		return argb & 0xff000000 | shade(paper, light);
	}

	static int shade(int rgb, int light) {
		return (rgb >> 16 & 255) * light / 255 << 16 | (rgb >> 8 & 255) * light / 255 << 8
				| (rgb & 255) * light / 255;
	}

	static BufferedImage read(ResourceManager manager, ResourceLocation source) {
		try (var stream = manager.open(source)) {
			BufferedImage image = ImageIO.read(stream);
			if (image == null) throw new IllegalArgumentException("Invalid texture " + source);

			return image;
		} catch (IOException error) {
			throw new IllegalStateException("Cannot read " + source, error);
		}
	}

	public static ResourceLocation texture(ResourceLocation source, int paper) {
		if (paper == -1) return source;

		return TEXTURES.computeIfAbsent(new Key(source, paper), PaperPalette::upload);
	}

	public static void reset() {
		var textures = Minecraft.getInstance().getTextureManager();
		for (var id : TEXTURES.values()) {
			textures.release(id);
		}
		TEXTURES.clear();
	}

	private static ResourceLocation upload(Key key) {
		var client = Minecraft.getInstance();
		var image = read(client.getResourceManager(), key.source);
		boolean kraft = key.source.getPath().endsWith("/two_stage.png");
		var texture = new DynamicTexture(image.getWidth(), image.getHeight(), true);
		var pixels = texture.getPixels();
		for (int y = 0; y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				int argb = replace(image.getRGB(x, y), key.paper, kraft);
				pixels.setPixelRGBA(x, y, argb & 0xff00ff00 | (argb & 255) << 16 | argb >> 16 & 255);
			}
		}
		texture.upload();
		var id = YearEcho.id("wrapper/" + Integer.toHexString(key.paper) + "/" + key.source.getPath());
		client.getTextureManager().register(id, texture);
		return id;
	}

	private record Key(ResourceLocation source, int paper) {
	}
}
