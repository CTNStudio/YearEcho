package top.ctnstudio.yearecho.api.firework;

import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;

/** 长筒每发独立携带原版星组。首星编辑仅替换面板可见的字段。 */
public record RocketStars(List<Star> entries) {
	public static final RocketStars NONE = new RocketStars(List.of());

	public RocketStars {
		if (entries.size() > 256) throw new IllegalArgumentException("Too many firework stars");
		entries = List.copyOf(entries);
	}

	public String encode() {
		var result = new StringJoiner("~");
		for (var star : entries) {
			int flags = star.shape | (star.trail ? 8 : 0) | (star.twinkle ? 16 : 0);
			result.add(flags + ":" + palette(star.colors) + ":" + palette(star.fade));
		}
		return result.toString();
	}

	public static RocketStars decode(String text) {
		if (text.isEmpty() || text.length() > FireworkProgram.MAX_LENGTH) throw new IllegalArgumentException("Invalid stars");
		var entries = new ArrayList<Star>();
		for (String token : text.split("~", 257)) {
			String[] parts = token.split(":", -1);
			if (parts.length != 3 || entries.size() == 256) throw new IllegalArgumentException("Invalid star");
			int flags = Integer.parseInt(parts[0]);
			if (flags < 0 || flags > 31) throw new IllegalArgumentException("Invalid flags");
			entries.add(new Star(flags & 7, colors(parts[1]), colors(parts[2]), (flags & 8) != 0, (flags & 16) != 0));
		}
		return new RocketStars(entries);
	}

	private static List<Integer> colors(String text) {
		if (text.isEmpty()) return List.of();
		var result = new ArrayList<Integer>();
		for (String value : text.split("[.]", -1)) {
			result.add(Integer.parseUnsignedInt(value, 16));
		}
		return result;
	}

	private static String palette(List<Integer> colors) {
		var result = new StringJoiner(".");
		for (int color : colors) {
			result.add(Integer.toHexString(color));
		}
		return result.toString();
	}

	public record Star(int shape, List<Integer> colors, List<Integer> fade, boolean trail, boolean twinkle) {
		public Star {
			if (shape < 0 || shape > 4) throw new IllegalArgumentException("Invalid star shape");
			colors = List.copyOf(colors);
			fade = List.copyOf(fade);
		}

		public Star edited(FireworkProgram.Shot shot) {
			var next = new ArrayList<>(colors);
			int primary = colors.isEmpty() ? FireworkProgram.RED : colors.get(0) & 0xffffff;
			int second = colors.size() < 2 ? primary : colors.get(1) & 0xffffff;
			if (shot.primary() != primary || shot.secondary() != second) {
				if (next.isEmpty()) {
					next.add(shot.primary());
				}
				next.set(0, shot.primary());
				if (next.size() >= 2) {
					next.set(1, shot.secondary());
				} else {
					if (shot.secondary() != second) {
						next.add(shot.secondary());
					}
				}
			}
			var fading = new ArrayList<>(fade);
			if (shot.fade() < 0) {
				fading.clear();
			} else {
				if (fading.isEmpty()) {
					fading.add(shot.fade());
				} else {
					if ((fading.get(0) & 0xffffff) != shot.fade()) {
						fading.set(0, shot.fade());
					}
				}
			}
			int index = shot.shape().ordinal();
			return new Star(index < 5 ? index : 0, next, fading, shot.trail(), shot.flicker());
		}
	}
}
