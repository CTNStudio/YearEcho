package top.ctnstudio.yearecho.common.decoration;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/** 题纸标识随拆挂保留。猜题界面仅展示谜面和四个选项。 */
public record LanternRiddle(UUID author, UUID id, int answer, String clue, List<String> options) {
	public static @Nullable LanternRiddle write(UUID author, String draft) {
		return parse(author, UUID.randomUUID(), draft);
	}

	private static @Nullable LanternRiddle parse(UUID author, UUID id, String draft) {
		String[] fields = draft.split("\n", -1);
		if (fields.length != 6 || fields[0].length() != 1) return null;
		int answer = fields[0].charAt(0) - '0';
		if (answer < 0 || answer >= 4) return null;
		for (int index = 1; index < fields.length; index++) {
			String field = fields[index].strip();
			if (field.isBlank() || field.length() > (index == 1 ? 64 : 20)
					|| field.chars().anyMatch(c -> c == 167 || Character.isISOControl(c))) return null;
			fields[index] = field;
		}
		List<String> options = Arrays.stream(fields, 2, 6).distinct().toList();
		if (options.size() != 4) return null;
		return new LanternRiddle(author, id, answer, fields[1], options);
	}

	public String encode() {
		return author + "\n" + id + "\n" + answer + "\n" + clue + "\n" + String.join("\n", options);
	}

	public static @Nullable LanternRiddle read(String encoded) {
		String[] parts = encoded.split("\n", 3);
		if (parts.length != 3) return null;
		try {
			return parse(UUID.fromString(parts[0]), UUID.fromString(parts[1]), parts[2]);
		} catch (IllegalArgumentException malformedId) {
			return null;
		}
	}
}
