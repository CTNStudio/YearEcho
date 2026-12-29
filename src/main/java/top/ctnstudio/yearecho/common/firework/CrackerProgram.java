package top.ctnstudio.yearecho.common.firework;

import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.world.item.firecracker.FirecrackerChainItem;

/** 每响两位十六进制，低五位是纸皮（0 为原纸），高位是附加效果。 */
public record CrackerProgram(int power, String sequence) {
	public static int capacity(ItemStack stack) {
		if (stack.is(YearEchoItems.FIRECRACKER_CHAIN.get())) return FirecrackerChainItem.capacity();
		if (stack.is(YearEchoItems.FIRECRACKER_NORMAL.get()) || stack.is(YearEchoItems.FIRECRACKER_MATCH.get())
				|| stack.is(YearEchoItems.FIRECRACKER_TWO_STAGE.get()) || stack.is(YearEchoItems.FIRECRACKER_SNAP.get())
				|| stack.is(YearEchoItems.FIRECRACKER_LARGE.get())
				|| stack.is(YearEchoItems.BIG_RED_FIRECRACKER.get())) return 1;

		return 0;
	}

	public static int tint(ItemStack stack) {
		int index = stack.is(YearEchoItems.FIRECRACKER_CHAIN.get()) ? FirecrackerChainItem.popped(stack) : 0;
		return 0xff000000 | paper(appearance(stack, index));
	}

	public int tint(int index) {
		if (index < 0 || index >= sequence.length() / 2) return -1;
		int start = index * 2;
		int high = Character.digit(sequence.charAt(start), 16);
		int low = Character.digit(sequence.charAt(start + 1), 16);
		if (high < 0 || high > 7 || low < 0) return -1;
		return 0xff000000 | paper(high << 4 | low);
	}

	public static int appearance(ItemStack stack, int index) {
		var program = decode(stack, ShowItems.data(stack));
		if (program == null || index < 0 || index >= program.sequence.length() / 2) return 0;

		return program.value(index) | program.power << 8;
	}

	public static int paper(int appearance) {
		int dye = appearance & 31;
		return dye < 1 || dye > 16 ? -1 : WorkbenchCost.color(dye - 1);
	}

	public static CrackerProgram original(ItemStack stack) {
		var stored = decode(stack, ShowItems.data(stack));
		return stored == null ? new CrackerProgram(0, "00".repeat(capacity(stack))) : stored;
	}

	public static @Nullable CrackerProgram decode(ItemStack stack, String data) {
		int size = capacity(stack);
		if (size == 0 || data.length() != 4 + size * 2 || !data.startsWith("c1:")) return null;

		int power = data.charAt(3) - '0';
		if (power < 0 || power > 4 || power != 0 && !stack.is(YearEchoItems.FIRECRACKER_LARGE.get())) return null;

		String sequence = data.substring(4);
		for (int index = 0; index < sequence.length(); index += 2) {
			int high = Character.digit(sequence.charAt(index), 16);
			int low = Character.digit(sequence.charAt(index + 1), 16);
			if (high < 0 || low < 0 || high > 7 || (high % 2 == 1 && low != 0)) return null;
		}
		return new CrackerProgram(power, sequence);
	}

	public String encode() {
		return "c1:" + power + sequence;
	}

	public int value(int index) {
		return Integer.parseInt(sequence, index * 2, index * 2 + 2, 16);
	}

	public CrackerProgram recolor(int index, int paper) {
		return change(index, value(index) & 96 | paper);
	}

	public CrackerProgram effect(int index, int effect) {
		return change(index, value(index) & 31 | effect << 5);
	}

	public CrackerProgram preset(int first, int style) {
		CrackerProgram result = this;
		for (int index = first; index < sequence.length() / 2; index++) {
			int dye = switch (style) {
				case 0 -> 15;
				case 1 -> 5;
				default -> 1 + index % 16;
			};
			result = result.change(index, dye | style << 5);
		}
		return result;
	}

	public CrackerProgram change(int index, int value) {
		int start = index * 2;
		String pair = Integer.toHexString(256 + value).substring(1);
		return new CrackerProgram(power, sequence.substring(0, start) + pair + sequence.substring(start + 2));
	}

	public @Nullable WorkbenchCost compare(ItemStack stack, CrackerProgram result) {
		int offset = stack.is(YearEchoItems.FIRECRACKER_CHAIN.get()) ? FirecrackerChainItem.popped(stack) : 0;
		if (!result.sequence.regionMatches(0, sequence, 0, offset * 2)) return null;

		WorkbenchCost cost = new WorkbenchCost();
		if (result.power > power) {
			cost.add("power", result.power - power);
		}
		int oldColors = 0;
		int newColors = 0;
		boolean changed = false;
		int[] effects = new int[4];
		for (int index = offset; index < sequence.length() / 2; index++) {
			int old = value(index);
			int next = result.value(index);
			oldColors |= 1 << (old & 31);
			newColors |= 1 << (next & 31);
			changed |= (old & 31) != (next & 31);
			effects[old >> 5]--;
			effects[next >> 5]++;
		}
		for (int dye = 1; dye <= 16; dye++) {
			if ((newColors & ~oldColors & (1 << dye)) != 0) {
				cost.add("dye." + (dye - 1), 1);
			}
		}
		if (changed && (newColors & ~oldColors & ~1) != 0) {
			cost.add("paper", 1);
		}
		for (int effect = 1; effect < effects.length; effect++) {
			if (effects[effect] > 0) {
				cost.add("effect." + effect, effects[effect]);
			}
		}
		return cost;
	}
}
