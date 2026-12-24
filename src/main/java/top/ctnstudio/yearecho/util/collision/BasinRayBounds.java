package top.ctnstudio.yearecho.util.collision;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import top.ctnstudio.yearecho.common.collision.OrientedBox;

import java.util.Optional;

// 仅用于 ProjectileUtil 单个候选的 inflate、clip 和 contains，保留原版最近距离状态。
public final class BasinRayBounds extends AABB {
	private final OrientedBox shape;
	private final double margin;

	public BasinRayBounds(AABB bounds, OrientedBox shape) {
		this(bounds, shape, 0);
	}

	private BasinRayBounds(AABB bounds, OrientedBox shape, double margin) {
		super(bounds.minX, bounds.minY, bounds.minZ, bounds.maxX, bounds.maxY, bounds.maxZ);
		this.shape = shape;
		this.margin = margin;
	}

	@Override
	public AABB inflate(double amount) {
		return new BasinRayBounds(super.inflate(amount), shape, margin + amount);
	}

	@Override
	public Optional<Vec3> clip(Vec3 start, Vec3 end) {
		return EntityContactBoxes.clip(shape, start, end, margin).map(EntityContactBoxes.ContactRayHit::position);
	}

	@Override
	public boolean contains(Vec3 point) {
		return EntityContactBoxes.clip(shape, point, point, margin).isPresent();
	}
}
