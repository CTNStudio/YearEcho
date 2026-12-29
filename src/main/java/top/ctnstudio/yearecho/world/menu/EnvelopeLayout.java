package top.ctnstudio.yearecho.world.menu;

/** 原图的逻辑像素坐标。格框包含一像素边框，Slot 使用框内左上角。 */
public final class EnvelopeLayout {
	public static final int ATLAS = 256;
	public static final int WIDTH = 176;
	public static final int HEIGHT = 218;
	public static final int CLOSED_WIDTH = 102;
	public static final int CLOSED_HEIGHT = 165;
	public static final int GOLD = 0xffe79328;
	public static final Box WISH = new Box(45, 69, 84, 31);
	public static final Box SEAL = new Box(148, 108, 18, 18);
	public static final Box OPEN = new Box(44, 34, 14, 14);
	public static final Box SIGNATURE = new Box(9, 49, 84, 22);
	public static final Box MESSAGE = new Box(9, 74, 84, 84);
	private static final int PITCH = 18;

	private EnvelopeLayout() {}

	public record Box(int x, int y, int width, int height) {
		public boolean contains(double px, double py) {
			return px >= x && px < x + width && py >= y && py < y + height;
		}
	}

	public static Box gift(int index) {
		return new Box(60 + index * PITCH, 57, PITCH, PITCH);
	}

	public static Box inventory(int row, int column) {
		return new Box(7 + column * PITCH, row == 3 ? 193 : 135 + row * PITCH, PITCH, PITCH);
	}

	/** 一次打开只允许发一份打包请求。离开按钮、失焦等只撤销首击，不能解除发送锁。 */
	public static final class SealClicks {
		private long first = -1;
		private boolean sent;

		public void cancel() {
			first = -1;
		}

		public boolean press(long now, boolean eligible) {
			if (!eligible || sent) {
				cancel();
				return false;
			}
			if (first >= 0 && now >= first && now - first < 250) {
				sent = true;
				cancel();
				return true;
			}
			first = now;
			return false;
		}
	}
}
