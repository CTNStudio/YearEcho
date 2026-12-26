package top.ctnstudio.yearecho.util.collision;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import top.ctnstudio.yearecho.world.entity.firecracker.BigRedFirecracker;
import top.ctnstudio.yearecho.world.entity.firecracker.FlyingBasinEntity;
import top.ctnstudio.yearecho.world.entity.projectile.firecracker.ThrownSnapCracker;

import java.util.function.Predicate;

public class SnapCrackerHitSelection {
	private static final float HIT_MARGIN = 0.3F;

	/** 按 1.21.1 的原版投掷物容差选取目标，方块会截短实体射线。 */
	public static HitResult find(ThrownSnapCracker projectile, Predicate<Entity> filter) {
		projectile.restoreStepVelocity();
		var level = projectile.level();
		Vec3 start = projectile.position();
		Vec3 delta = projectile.getDeltaMovement();
		Vec3 end = start.add(delta);
		var block = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, projectile));
		if (block.getType() != HitResult.Type.MISS) {
			end = block.getLocation();
		}
		var search = projectile.getBoundingBox().expandTowards(delta).inflate(1);
		var hit = ProjectileUtil.getEntityHitResult(level, projectile, start, end, search,
				filter.and(SnapCrackerHitSelection::ordinary), HIT_MARGIN);
		// 1.21.1 原版实体命中点是实体坐标，爆心与目标重合时按投掷方向击退。
		if (hit != null) {
			hit = new EntityHitResult(hit.getEntity());
		}
		return nearest(projectile, filter, search, end, hit == null ? block : hit);
	}

	public static boolean ordinary(Entity target) {
		return !(target instanceof FlyingBasinEntity) && !(target instanceof BigRedFirecracker);
	}

	public static HitResult includeProps(Entity projectile, Predicate<Entity> filter, HitResult hit) {
		var delta = projectile.getDeltaMovement();
		var search = projectile.getBoundingBox().expandTowards(delta).inflate(1);
		var end = hit.getLocation();
		if (hit instanceof EntityHitResult) {
			// The entity location can be off the ray. Clip at the first block before testing the individual parts.
			var start = projectile.position();
			end = projectile.level().clipIncludingBorder(new ClipContext(start, start.add(delta),
					ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, projectile)).getLocation();
		}
		return nearest(projectile, filter, search, end, hit);
	}

	private static HitResult nearest(Entity projectile, Predicate<Entity> filter, AABB search, Vec3 end, HitResult hit) {
		var start = projectile.position();
		var level = projectile.level();
		double nearest = start.distanceToSqr(hit.getLocation());
		for (var basin : level.getEntitiesOfClass(FlyingBasinEntity.class, search, filter::test)) {
			var contact = EntityContactBoxes.clip(basin, start, end).orElse(null);
			if (contact != null && start.distanceToSqr(contact.position()) <= nearest) {
				hit = new EntityHitResult(basin, contact.position());
				nearest = start.distanceToSqr(contact.position());
			}
		}
		// 大地红末端可能越过实体中心所在区段，用炮节索引补全候选。
		for (var red : BigRedFirecracker.near(level, search)) {
			if (red == projectile || !filter.test(red)) continue;
			var section = red.hitSectionIndex(start, end);
			if (section != null && start.distanceToSqr(section.point()) <= nearest) {
				hit = new EntityHitResult(red, section.point());
				nearest = start.distanceToSqr(section.point());
			}
		}
		return hit;
	}
}
