package top.ctnstudio.yearecho.client.firework;

public interface CompactSpark {
	void yearEcho$compact();

	/** 每轴位移相对于同款普通礼花的比例，包含重力造成的位移。 */
	static double displacement(double delta) {
		return delta / 3.0;
	}
}
