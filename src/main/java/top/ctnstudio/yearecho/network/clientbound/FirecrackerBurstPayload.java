package top.ctnstudio.yearecho.network.clientbound;

import net.minecraft.world.phys.Vec3;

public record FirecrackerBurstPayload(Vec3 position, Style style) {
	public FirecrackerBurstPayload(Vec3 position) {
		this(position, Style.STANDARD);
	}

	public FirecrackerBurstPayload(Vec3 position, Style style) {
		this.position = position;
		this.style = style == null ? Style.STANDARD : style;
	}

	public FirecrackerBurstPayload(double x, double y, double z) {
		this(new Vec3(x, y, z), Style.STANDARD);
	}

	// Client debris radius in blocks and speed in blocks per tick.
	public enum Style {
		STANDARD,
		WATER,
		MATCH,
		SNAP,
		STRING_POP,
		STRING_FINALE,
		TUBE_LAUNCH,
		LAUNCH,
		PRIME,
		TWO_STAGE_PRIME,
		INSTANT,
		LARGE,
		FIREWORK,
		// 按序号传输，新增挂鞭样式只在末尾追加。大地红沿用 STRING_*。
		CHAIN_POP,
		CHAIN_FINALE;

		public BlastProfile blast() {
			return BlastProfile.forStyle(this);
		}

		public boolean isPriming() {
			return this == PRIME || this == TWO_STAGE_PRIME;
		}

		public boolean isChainBurst() {
			return this == CHAIN_POP || this == CHAIN_FINALE;
		}

		public static Style fromId(int id) {
			Style[] values = values();
			return id >= 0 && id < values.length ? values[id] : STANDARD;
		}
	}
}
