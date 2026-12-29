package top.ctnstudio.yearecho.common.firework;

import top.ctnstudio.yearecho.api.firework.FireworkProgram;
import top.ctnstudio.yearecho.api.firework.FireworkProgram.Action;
import top.ctnstudio.yearecho.api.firework.FireworkProgram.Shape;
import top.ctnstudio.yearecho.api.firework.FireworkProgram.Shot;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/** 每发原料只能抵扣一次。对最多八发求最小改动匹配，调序不收费。 */
public class WorkbenchCost {
	private static final int[] COLORS = {
			0xf9fffe, 0xf9801d, 0xc74ebd, 0x3ab3da, 0xfed83d, 0x80c71f, 0xf38baa, 0x474f52,
			0x9d9d97, 0x169c9c, 0x8932b8, 0x3c44aa, 0x835432, 0x5e7c16, 0xb02e26, 0x1d1d21
	};
	private final Map<String, Integer> counts = new LinkedHashMap<>();

	public static WorkbenchCost compare(FireworkProgram original, FireworkProgram result) {
		int size = result.shots().size();
		if (size != original.shots().size()) throw new IllegalArgumentException("Mismatched salvo size");

		WorkbenchCost[][] pairs = new WorkbenchCost[size][size];
		for (int row = 0; row < size; row++) {
			for (int column = 0; column < size; column++) {
				pairs[row][column] = changes(original.shot(column), result.shot(row));
			}
		}
		int[] chosen = match(pairs);
		WorkbenchCost total = new WorkbenchCost();
		for (int mask = chosen.length - 1; mask > 0; mask ^= 1 << chosen[mask]) {
			WorkbenchCost part = pairs[Integer.bitCount(mask) - 1][chosen[mask]];
			part.counts.forEach(total::add);
		}
		int added = palette(result) & ~palette(original);
		for (int dye = 0; dye < COLORS.length; dye++) {
			if ((added & (1 << dye)) != 0) {
				total.add("dye." + dye, 1);
			}
		}
		return total;
	}

	private static int[] match(WorkbenchCost[][] pairs) {
		int[] score = new int[1 << pairs.length];
		int[] chosen = new int[score.length];
		Arrays.fill(score, Integer.MAX_VALUE);
		score[0] = 0;
		for (int mask = 1; mask < score.length; mask++) {
			int row = Integer.bitCount(mask) - 1;
			for (int bits = mask; bits != 0; bits &= bits - 1) {
				int column = Integer.numberOfTrailingZeros(bits);
				int candidate = score[mask ^ (1 << column)] + pairs[row][column].units();
				if (candidate < score[mask]) {
					score[mask] = candidate;
					chosen[mask] = column;
				}
			}
		}
		return chosen;
	}

	private static WorkbenchCost changes(Shot before, Shot after) {
		WorkbenchCost cost = new WorkbenchCost();
		if (after.starless()) return cost;
		if (!after.stars().equals(before.stars()) && after.stars().entries().size() > 1) {
			cost.add("action", after.stars().entries().size() - 1);
		}
		if (after.shape() == Shape.CUSTOM && (before.starless() || before.shape() != Shape.CUSTOM)) {
			cost.add("custom", 1);
		}
		if (after.shape() != Shape.CUSTOM && (before.starless() || before.shape() != after.shape())) {
			cost.add("shape." + after.shape().name().toLowerCase(java.util.Locale.ROOT), 1);
		}
		if (after.trail() && (!before.trail() || before.starless())) {
			cost.add("trail", 1);
		}
		if (after.flicker() && (!before.flicker() || before.starless())) {
			cost.add("flicker", 1);
		}
		if (after.action() != Action.BLOOM && after.action() != before.action()) {
			cost.add("action", 1);
		}
		return cost;
	}

	public static int color(int dye) {
		return COLORS[dye];
	}

	private static int palette(FireworkProgram program) {
		int mask = 0;
		for (Shot shot : program.shots()) {
			if (shot.starless()) continue;
			for (int index = 0; index < shot.stars().entries().size(); index++) {
				var star = shot.stars().entries().get(index);
				if (index == 0) {
					star = star.edited(shot);
				}
				for (int color : star.colors()) {
					mask |= dye(color & 0xffffff);
				}
				for (int color : star.fade()) {
					mask |= dye(color & 0xffffff);
				}
			}
			if (shot.shape() == Shape.CUSTOM && !shot.canvas().encode().isEmpty()) {
				mask |= shot.canvas().colors();
			} else {
				mask |= dye(shot.primary()) | dye(shot.secondary());
			}
			if (shot.fade() >= 0) {
				mask |= dye(shot.fade());
			}
		}
		return mask;
	}

	private static int dye(int rgb) {
		int best = Integer.MAX_VALUE;
		int dye = 0;
		for (int index = 0; index < COLORS.length; index++) {
			int red = (rgb >> 16) - (COLORS[index] >> 16);
			int green = (rgb >> 8 & 255) - (COLORS[index] >> 8 & 255);
			int blue = (rgb & 255) - (COLORS[index] & 255);
			int distance = red * red + green * green + blue * blue;
			if (distance < best) {
				best = distance;
				dye = index;
			}
		}
		return 1 << dye;
	}

	private int units() {
		return counts.values().stream().mapToInt(Integer::intValue).sum();
	}

	public void add(String key, int amount) {
		if (amount <= 0) throw new IllegalArgumentException("Invalid material count");

		counts.merge(key, amount, Math::addExact);
	}

	public Map<String, Integer> counts() {
		return Map.copyOf(counts);
	}
}
