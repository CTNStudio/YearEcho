package top.ctnstudio.yearecho.world.entity.firework;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

class RocketChairFlight {
	// 角速度单位为度/刻。限制每刻的转向力矩，跨越 ±180° 时仍沿短弧追随。
	static float steer(float rate, float error, boolean bamboo) {
		float torque = Mth.clamp(Mth.wrapDegrees(error) * 0.14F, -10, 10);
		return rate * 0.5F + torque * (bamboo ? 1.25F : 1);
	}

	static float drift(float pitch, float rate, Vec3 velocity, boolean bamboo) {
		// 上冲时保留旋转余量。下落气流逐渐把推力轴带向弹道，倒飞时沿原侧翻过顶点。
		double fall = Math.max(0, -velocity.y);
		float strength = (float) Math.min(1, fall / 0.55);
		float target = 90 + (float) Math.atan2(fall, velocity.horizontalDistance()) * Mth.RAD_TO_DEG;
		float error = Mth.wrapDegrees(Math.copySign(target, pitch) - pitch);
		float torque = Mth.clamp(error, -55, 55) * strength;
		return bamboo ? rate * 0.82F + torque * 0.047F : rate * 0.79F + torque * 0.032F;
	}

	static double glideRetention(boolean bamboo) {
		return bamboo ? 0.9955 : 0.997;
	}

	static Vec3 accelerate(Vec3 motion, Vec3 axis, double speed, float fuel, boolean bamboo) {
		// 速度与推力同向时保留起步响应。侧滑或反推时减少每刻抵消的动量。
		double slip = Mth.clamp((motion.length() - motion.dot(axis)) * 2, 0, 1);
		double correction = Mth.lerp(slip, bamboo ? 0.122 : 0.09, bamboo ? 0.047 : 0.034);
		// 将一次速度修正分摊到两刻。接近直飞时平滑恢复原有加速，避免起步变慢。
		double response = Mth.lerp(Math.min(1, slip * 5), correction, 1 - Math.sqrt(1 - correction));
		// 油量下降时同步减弱推力和速度修正，避免在熄火前将余速强行拉到零。
		double throttle = Math.min(1, fuel / 10.0);
		double drag = Mth.lerp(throttle, 1 - glideRetention(bamboo), response);
		double pulse = 1 + (1 - throttle) * 0.09 * (Math.sin(fuel * 4) + Math.sin(fuel * 7));
		return motion.scale(1 - drag).add(axis.scale(speed * response * pulse));
	}
}
