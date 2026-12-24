package top.ctnstudio.yearecho.util;

/** Domain time is expressed in seconds. Minecraft ticks are only used at engine boundaries. */
public final class TimeUnits {
	public static final int TICKS_PER_SECOND = 20;

	private TimeUnits() {}

	public static int secondsToTicks(double seconds) {
		return Math.max(0, (int) Math.round(seconds * TICKS_PER_SECOND));
	}

	public static long secondsToTicksLong(double seconds) {
		return Math.max(0L, Math.round(seconds * TICKS_PER_SECOND));
	}

	public static double ticksToSeconds(long ticks) {
		return ticks / (double) TICKS_PER_SECOND;
	}
}
