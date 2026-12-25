package top.ctnstudio.yearecho.client.granular;

import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.common.ForgeConfigSpec;

public final class GrainConfig {
	public static final ForgeConfigSpec SPEC;
	private static final ForgeConfigSpec.IntValue DETAIL;
	private static final ForgeConfigSpec.BooleanValue GPU;
	private static final ForgeConfigSpec.IntValue BUDGET;
	private static final ForgeConfigSpec.IntValue RANGE;
	private static final ForgeConfigSpec.BooleanValue ADAPTIVE;
	private static volatile GrainOptions current;

	static {
		var builder = new ForgeConfigSpec.Builder();
		builder.push("granular");
		DETAIL = builder.defineInRange("detail", GrainOptions.DEFAULT.detail(), 1, 8);
		GPU = builder.define("gpu", GrainOptions.DEFAULT.gpu());
		BUDGET = builder.defineInRange("budget", 0, 0, GrainOptions.MAX_BUDGET);
		RANGE = builder.defineInRange("range", 0, 0, GrainOptions.MAX_RANGE);
		ADAPTIVE = builder.define("adaptive", GrainOptions.DEFAULT.adaptive());
		builder.pop();
		SPEC = builder.build();
	}

	public static void refresh(ModConfigEvent event) {
		if (event.getConfig().getSpec() != SPEC) return;
		if (event instanceof ModConfigEvent.Loading || event instanceof ModConfigEvent.Reloading) {
			current = readOptions();
		}
	}

	private static GrainOptions readOptions() {
		return new GrainOptions(DETAIL.get(), GPU.get(), BUDGET.get(), RANGE.get(), ADAPTIVE.get());
	}

	public static GrainOptions current() {
		if (current == null) {
			if (!SPEC.isLoaded()) return GrainOptions.DEFAULT;
			current = readOptions();
		}
		return current;
	}

	static void save(GrainOptions options) {
		DETAIL.set(options.detail());
		GPU.set(options.gpu());
		BUDGET.set(options.budget());
		RANGE.set(options.range());
		ADAPTIVE.set(options.adaptive());
		SPEC.save();
		current = options;
	}
}
