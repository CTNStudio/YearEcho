package top.ctnstudio.yearecho.common.recipe;

public final class HearthBatch {
	public static final int LIMIT = 20;
	public static final int TANK = 1000;
	public static final int FUEL = 2400;

	private HearthBatch() {}

	public static int batches(int count, int size) {
		return size > 0 && count > 0 && count <= LIMIT && count % size == 0 ? count / size : 0;
	}

	public static int dumplingWater(int count) {
		return (count + 6) / 7 * 100;
	}

	public static int advance(int progress, boolean covered, boolean burning) {
		if (!covered) return progress;
		return burning ? progress + 1 : Math.max(0, progress - 1);
	}
}
