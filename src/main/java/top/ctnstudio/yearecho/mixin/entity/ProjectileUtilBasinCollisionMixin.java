package top.ctnstudio.yearecho.mixin.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.ctnstudio.yearecho.util.collision.ProjectilePropHits;

import java.util.function.Predicate;

@Mixin(ProjectileUtil.class)
public abstract class ProjectileUtilBasinCollisionMixin {
	@Unique private static final String YEAR_ECHO_PICK = "getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;";
	@Unique private static final String YEAR_ECHO_RAY = "getEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;F)Lnet/minecraft/world/phys/EntityHitResult;";

	@ModifyArg(method = {YEAR_ECHO_PICK, YEAR_ECHO_RAY}, index = 2, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"))
	private static Predicate<Entity> yearEcho$ordinaryTargets(Predicate<Entity> filter) {
		return ProjectilePropHits.ordinary(filter);
	}

	@Inject(method = YEAR_ECHO_PICK, at = @At("RETURN"), cancellable = true)
	private static void yearEcho$pickProps(Entity source, Vec3 start, Vec3 end, AABB search,
			Predicate<Entity> filter, double limitSqr, CallbackInfoReturnable<EntityHitResult> result) {
		// 1.21.1 单独排除同车的盆和长串，普通实体仍由原版判断骑乘交互。
		var props = ProjectilePropHits.collect(source.level(), source, start, end, search,
				filter.and(target -> !target.isPassengerOfSameVehicle(source)));
		var ordinary = result.getReturnValue();
		var hit = ProjectilePropHits.nearest(start, limitSqr, ordinary, props);
		if (hit != ordinary) {
			result.setReturnValue(hit);
		}
	}

	// 原方法已用 margin 选出普通实体并返回其中心。盆壁和炮节按原尺寸裁剪，避免封住盆口。
	@Inject(method = YEAR_ECHO_RAY, at = @At("RETURN"), cancellable = true)
	private static void yearEcho$raycastProps(Level level, Entity source, Vec3 start, Vec3 end,
			AABB search, Predicate<Entity> filter, float margin, CallbackInfoReturnable<EntityHitResult> result) {
		var props = ProjectilePropHits.collect(level, source, start, end, search, filter);
		var ordinary = result.getReturnValue();
		var hit = ProjectilePropHits.nearest(start, start.distanceToSqr(end), ordinary, props);
		if (hit != ordinary) {
			result.setReturnValue(hit);
		}
	}
}
