package top.ctnstudio.yearecho.util.collision;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import top.ctnstudio.yearecho.world.entity.firecracker.BigRedFirecracker;
import top.ctnstudio.yearecho.world.entity.firecracker.FlyingBasinEntity;

import java.util.Optional;

/** 用真实盆壁和炮节裁剪射线，避免普通实体的命中容差填满空隙。 */
public final class BasinRayBounds extends AABB {
	private final Entity entity;
	private final boolean pickOnly;

	public BasinRayBounds(AABB bounds, Entity entity) {
		this(bounds, entity, true);
	}

	private BasinRayBounds(AABB bounds, Entity entity, boolean pickOnly) {
		super(bounds.minX, bounds.minY, bounds.minZ, bounds.maxX, bounds.maxY, bounds.maxZ);
		this.entity = entity;
		this.pickOnly = pickOnly;
	}

	// 26.1 的箭矢直接裁剪实体包围盒。保留普通碰撞的尺寸与扩张，只让射线按实物裁剪。
	public static AABB forBody(Entity entity, AABB bounds) {
		return entity instanceof FlyingBasinEntity || entity instanceof BigRedFirecracker
				? new BasinRayBounds(bounds, entity, false) : bounds;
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
		return pickOnly ? this : new BasinRayBounds(super.inflate(amount), entity, false);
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
		return pickOnly ? clip(point, point).isPresent() : super.contains(point);
	}
}
