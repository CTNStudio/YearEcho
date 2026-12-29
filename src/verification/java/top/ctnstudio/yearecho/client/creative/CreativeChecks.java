package top.ctnstudio.yearecho.client.creative;

import com.google.gson.JsonParser;
import net.minecraft.network.chat.Component;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.api.creative.CreativeTabLayout;
import top.ctnstudio.yearecho.util.client.creative.CreativeTabBannerUtil;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class CreativeChecks {
	public static void run() throws IOException {
		checkBanners();
		checkBannerSlots();
		checkModels();
	}

	private static void checkBanners() throws IOException {
		check(CreativeTabScreenState.nextRow(0) == 0 && CreativeTabScreenState.nextRow(9) == 1
				&& CreativeTabScreenState.nextRow(10) == 2, "Creative row alignment");
		for (String id : List.of("fireworks", "decoration", "food", "other")) {
			String path = "/assets/" + YearEcho.MOD_ID + "/textures/gui/creative/" + id + ".png";
			try (var stream = CreativeChecks.class.getResourceAsStream(path)) {
				check(stream != null, "Missing banner " + id);
				var banner = ImageIO.read(stream);
				check(banner.getWidth() == CreativeTabBannerUtil.WIDTH && banner.getHeight() == 18
						&& banner.getHeight() == CreativeTabScreenState.BANNER_ROWS * CreativeTabBannerUtil.ROW_HEIGHT, "Wrong banner dimensions " + id);
			}
		}
	}

	private static void checkBannerSlots() {
		var group = CreativeTabLayout.builder()
				.group(YearEcho.id("food"), Component.literal("Food"), 0, YearEcho.id("textures/gui/creative/food.png"), true, stack -> true)
				.build().groups().get(0);
		var state = new CreativeTabScreenState();
		for (int row = 0; row < CreativeTabBannerUtil.VISIBLE_ROWS; row++) {
			state.banners.clear();
			state.banners.add(new CreativeTabScreenState.Banner(row, group));
			for (int slot = -1; slot <= CreativeTabBannerUtil.VISIBLE_SLOTS; slot++) {
				boolean onBanner = slot >= row * 9 && slot < (row + 1) * 9;
				check(state.isBannerSlot(slot, 0) == onBanner, "Wrong banner hit area " + row + "/" + slot);
			}
		}
		check(CreativeTabBannerUtil.firstRow(0.5F, 13) == 7, "Scroll must round to nearest row");
		state.clear();
		check(!state.isBannerSlot(36, 0), "Banner survived tab change");
	}

	private static void checkModels() throws IOException {
		var root = CreativeChecks.class.getResource("/assets/" + YearEcho.MOD_ID + "/");
		check(root != null, "Missing assets on verification classpath");
		Path assets = Path.of(URI.create(root.toExternalForm()));
		try (var files = Files.walk(assets.resolve("models"))) {
			for (Path file : files.filter(path -> path.toString().endsWith(".json")).toList()) {
				var model = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
				check(model.size() > 0, "Invisible empty model: " + file);
				if (model.has("parent") && "minecraft:item/generated".equals(model.get("parent").getAsString())) {
					String layer = model.getAsJsonObject("textures").get("layer0").getAsString();
					check(!layer.equals("minecraft:missingno"), "Generated item skips missingno: " + file);
					if (layer.startsWith(YearEcho.MOD_ID + ":")) {
						Path texture = assets.resolve("textures").resolve(layer.substring(layer.indexOf(':') + 1) + ".png");
						check(Files.isRegularFile(texture), "Missing item texture: " + texture);
					}
				}
			}
		}
	}

	private static void check(boolean condition, String message) {
		if (!condition) throw new AssertionError(message);
	}
}
