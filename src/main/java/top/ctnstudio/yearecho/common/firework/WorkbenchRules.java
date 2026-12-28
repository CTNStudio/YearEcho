package top.ctnstudio.yearecho.common.firework;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import top.ctnstudio.yearecho.YearEcho;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;

public record WorkbenchRules(Map<String, Material> materials) {
	private static final String FILE = "workbench.properties";
	public static final WorkbenchRules DEFAULTS = bundled();
	private static volatile WorkbenchRules client = DEFAULTS;
	private static Runnable refresh = () -> {};
	private static ResourceManager source;
	private static WorkbenchRules loaded;

	public static WorkbenchRules client() {
		return client;
	}

	public static void onRefresh(Runnable listener) {
		refresh = listener;
	}

	public static void receive(String data) {
		try {
			var rules = parse(data);
			if (!client.equals(rules)) {
				client = rules;
				refresh.run();
			}
		} catch (IOException | IllegalArgumentException malformed) {
			throw new IllegalArgumentException("Invalid workbench data", malformed);
		}
	}

	public String encode() {
		StringBuilder data = new StringBuilder();
		materials.forEach((key, rule) -> data.append(key).append('=').append(BuiltInRegistries.ITEM.getKey(rule.item))
				.append(' ').append(rule.amount).append('\n'));
		return data.toString();
	}

	public static synchronized WorkbenchRules current(ResourceManager resources) {
		if (resources == source) return loaded;

		try (var stream = resources.open(YearEcho.id(FILE))) {
			loaded = parse(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
			source = resources;
			return loaded;
		} catch (IOException | IllegalArgumentException error) {
			throw new IllegalStateException("Invalid workbench material table", error);
		}
	}

	private static WorkbenchRules bundled() {
		try (var stream = WorkbenchRules.class.getResourceAsStream("/data/yearecho/" + FILE)) {
			return parse(new String(Objects.requireNonNull(stream).readAllBytes(), StandardCharsets.UTF_8));
		} catch (IOException error) {
			throw new ExceptionInInitializerError(error);
		}
	}

	public static WorkbenchRules parse(String text) throws IOException {
		Properties rules = new Properties();
		rules.load(new StringReader(text));
		Map<String, Material> result = new LinkedHashMap<>();
		if (DEFAULTS != null) {
			result.putAll(DEFAULTS.materials);
		}
		for (String key : rules.stringPropertyNames()) {
			if (DEFAULTS != null && !DEFAULTS.materials.containsKey(key)) continue;

			String[] fields = rules.getProperty(key).strip().split("\\s+");
			if (fields.length != 2) throw new IllegalArgumentException(key);

			String[] id = fields[0].split(":", 2);
			if (id.length != 2) throw new IllegalArgumentException(key);

			Item item = BuiltInRegistries.ITEM.getOptional(YearEcho.id(id[0], id[1])).orElseThrow(() -> new IllegalArgumentException(key));
			int amount = Integer.parseInt(fields[1]);
			if (item == Items.AIR || amount < 1 || amount > 64) throw new IllegalArgumentException(key);

			result.put(key, new Material(item, amount));
		}
		return new WorkbenchRules(Map.copyOf(result));
	}

	public Map<Item, Integer> price(WorkbenchCost cost) {
		Map<Item, Integer> amounts = new LinkedHashMap<>();
		cost.counts().entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> {
			Material rule = materials.get(entry.getKey());
			amounts.merge(rule.item, rule.amount * entry.getValue(), Integer::sum);
		});
		return amounts;
	}

	public record Material(Item item, int amount) {
	}
}
