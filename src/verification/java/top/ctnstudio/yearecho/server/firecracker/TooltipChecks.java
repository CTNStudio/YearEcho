package top.ctnstudio.yearecho.server.firecracker;

import com.google.gson.JsonParser;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

class TooltipChecks {
	private static final String EVENTS = "top/ctnstudio/yearecho/events/client/";
	private static final String HINTS = EVENTS + "OperationHints";
	private static final String PREFIX = "tooltip.yearecho.controls.";
	private static final Pattern PLACEHOLDER = Pattern.compile("%(?:[1-4]\\$)?s");

	static void run() throws IOException {
		checkHandler();
		var english = tooltips("en_us");
		var chinese = tooltips("zh_cn");
		if (!english.equals(chinese)) throw new AssertionError("Different tooltip keys or arguments across languages");

		var translated = new HashSet<String>();
		for (String key : english.keySet()) {
			if (key.startsWith(PREFIX)) {
				translated.add(key.substring(PREFIX.length()));
			}
		}
		var implemented = controlHints();
		if (translated.isEmpty() || !translated.equals(implemented)) {
			var unused = new HashSet<>(translated);
			unused.removeAll(implemented);
			implemented.removeAll(translated);
			throw new AssertionError("Control hints missing translations " + implemented + ", unused " + unused);
		}
	}

	// 直接读已编译的客户端入口，不初始化游戏注册表和窗口。
	private static void checkHandler() throws IOException {
		var events = MixinChecks.readClass(EVENTS + "FirecrackerClientEvents");
		if (events.visibleAnnotations == null || events.visibleAnnotations.stream()
				.noneMatch(annotation -> annotation.desc.endsWith("EventBusSubscriber;"))) {
			throw new AssertionError("Tooltip listener is not registered");
		}

		int calls = 0;
		for (var method : events.methods) {
			if (!method.desc.endsWith("/ItemTooltipEvent;)V") || method.visibleAnnotations == null
					|| method.visibleAnnotations.stream().noneMatch(annotation -> annotation.desc.endsWith("/SubscribeEvent;"))) continue;

			for (var instruction : method.instructions) {
				if (instruction instanceof MethodInsnNode call && call.owner.equals(HINTS) && call.name.equals("append")) {
					calls++;
				}
			}
		}
		if (calls != 1) throw new AssertionError("Expected one call to OperationHints from item tooltips, got " + calls);
	}

	private static Set<String> controlHints() throws IOException {
		var keys = new HashSet<String>();
		for (var method : MixinChecks.readClass(HINTS).methods) {
			for (var instruction : method.instructions) {
				if (!(instruction instanceof LdcInsnNode value) || !(value.cst instanceof String key)) continue;

				// 常规提示保留短键，常量拼接的提示已经编译为完整翻译键。
				String suffix = key.startsWith(PREFIX) ? key.substring(PREFIX.length()) : key;
				if (suffix.matches("[a-z_]+")) {
					keys.add(suffix);
				}
			}
		}
		return keys;
	}

	private static Map<String, List<String>> tooltips(String locale) throws IOException {
		var result = new TreeMap<String, List<String>>();
		var path = "/assets/yearecho/lang/" + locale + ".json";
		try (var stream = TooltipChecks.class.getResourceAsStream(path)) {
			if (stream == null) throw new IOException("Missing translations " + path);

			var lang = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
			for (var line : lang.entrySet()) {
				if (!line.getKey().startsWith("tooltip.yearecho.")) continue;

				var text = line.getValue().getAsString().replace("%%", " ");
				if (text.isBlank() || PLACEHOLDER.matcher(text).replaceAll("").contains("%")) {
					throw new AssertionError("Invalid tooltip " + locale + ": " + line.getKey());
				}
				result.put(line.getKey(), PLACEHOLDER.matcher(text).results().map(MatchResult::group).sorted().toList());
			}
		}
		return result;
	}
}
