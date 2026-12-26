package top.ctnstudio.yearecho.util.collision;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import top.ctnstudio.yearecho.world.entity.firecracker.BigRedFirecracker;

import java.util.Optional;

/** 用真实盆壁和炮节裁剪射线，避免普通实体的命中容差填满空隙。 */
public final class BasinRayBounds extends AABB {
	private final Entity entity;

	public BasinRayBounds(AABB bounds, Entity entity) {
		super(bounds.minX, bounds.minY, bounds.minZ, bounds.maxX, bounds.maxY, bounds.maxZ);
		this.entity = entity;
	}

	/** Include the section holding a long chain's centre without extending the actual pick ray. */
	public static AABB pickBounds(Player player, AABB bounds) {
		if (player == null) return bounds;

		var area = bounds.inflate(player.entityInteractionRange() + 1);
		for (var red : BigRedFirecracker.near(player.level(), area)) {
			var centre = red.position();
			bounds = bounds.minmax(new AABB(centre, centre));
		}
		return bounds;
	}

	@Override
	public AABB inflate(double amount) {
		return this;
	}

	@Override
	public Optional<Vec3> clip(Vec3 start, Vec3 end) {
		if (entity instanceof BigRedFirecracker red) {
			return Optional.ofNullable(red.hitSectionIndex(start, end)).map(BigRedFirecracker.Hit::point);
		}
		return EntityContactBoxes.clip(entity, start, end).map(EntityContactBoxes.ContactRayHit::position);
	}

	@Override
	public boolean contains(Vec3 point) {
		return clip(point, point).isPresent();
	}
}
