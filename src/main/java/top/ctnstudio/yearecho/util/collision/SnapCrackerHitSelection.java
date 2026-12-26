package top.ctnstudio.yearecho.util.collision;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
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
		var hit = ProjectileUtil.getEntityHitResult(level, projectile, start, end, search, filter, HIT_MARGIN);
		return hit == null ? block : hit;
	}
}
