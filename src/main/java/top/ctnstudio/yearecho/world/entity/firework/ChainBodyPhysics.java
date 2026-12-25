package top.ctnstudio.yearecho.world.entity.firework;

import net.minecraft.world.phys.Vec3;
import top.ctnstudio.yearecho.common.collision.OrientedBox;

import java.util.ArrayList;

import static top.ctnstudio.yearecho.world.entity.firework.FirecrackerChainEntity.SECTIONS;

/** 世界挂鞭的六段共享刚体姿态。已响完的部分只剩中间的绳芯。 */
public class ChainBodyPhysics {
	public static OrientedBox sections(OrientedBox body, int spent) {
		Vec3 half = body.halfExtents().multiply(1, 1.0 / SECTIONS, 1);
		var parts = new ArrayList<OrientedBox>(SECTIONS);
		for (int i = 0; i < SECTIONS; i++) {
			Vec3 center = body.center().add(body.axisY().scale((2 * i + 1 - SECTIONS) * half.y));
			Vec3 size = i < spent ? new Vec3(0.02, half.y, 0.02) : half;
			parts.add(new OrientedBox(center, size, body.axisX(), body.axisY(), body.axisZ()));
		}
		return body.withParts(parts);
	}
}
