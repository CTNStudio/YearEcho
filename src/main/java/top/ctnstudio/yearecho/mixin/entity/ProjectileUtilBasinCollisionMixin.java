package top.ctnstudio.yearecho.mixin.entity;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import top.ctnstudio.yearecho.util.collision.ProjectilePropHits;
import top.ctnstudio.yearecho.world.entity.projectile.firecracker.ThrownSnapCracker;

import java.util.ArrayList;
import java.util.Collection;
import java.util.function.Predicate;

@Mixin(ProjectileUtil.class)
public abstract class ProjectileUtilBasinCollisionMixin {
	@WrapMethod(method = "getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;")
	private static @Nullable EntityHitResult yearEcho$pickProps(Entity source, Vec3 start, Vec3 end, AABB search,
			Predicate<Entity> filter, double limitSqr, Operation<EntityHitResult> original) {
		var closest = original.call(source, start, end, search, ProjectilePropHits.ordinary(filter), limitSqr);
		// 1.21.1 单独排除同车的盆和长串，普通实体仍由原版判断骑乘交互。
		var props = ProjectilePropHits.collect(source.level(), source, start, end, search,
				filter.and(target -> !target.isPassengerOfSameVehicle(source)));
		return ProjectilePropHits.nearest(start, limitSqr, closest, props);
	}

	@WrapMethod(method = "getEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;F)Lnet/minecraft/world/phys/EntityHitResult;")
	private static @Nullable EntityHitResult yearEcho$raycastProps(Level level, Entity source, Vec3 start, Vec3 end,
			AABB search, Predicate<Entity> filter, float margin, Operation<EntityHitResult> original) {
		var closest = original.call(level, source, start, end, search, ProjectilePropHits.ordinary(filter), margin);
		// 摔炮保留 1.21.1 普通实体的爆心，盆壁和炮节始终用实际接触点。
		if (source instanceof ThrownSnapCracker && closest != null) {
			closest = new EntityHitResult(closest.getEntity());
		}
		var props = ProjectilePropHits.collect(level, source, start, end, search, filter);
		return ProjectilePropHits.nearest(start, start.distanceToSqr(end), closest, props);
	}

	@WrapMethod(method = "getManyEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;FLnet/minecraft/world/level/ClipContext$Block;Z)Ljava/util/Collection;")
	private static Collection<EntityHitResult> yearEcho$collectProps(Level level, Entity source, Vec3 start, Vec3 end,
			AABB search, Predicate<Entity> filter, float margin, ClipContext.Block clipType, boolean includeFrom,
			Operation<Collection<EntityHitResult>> original) {
		var ordinary = original.call(level, source, start, end, search, ProjectilePropHits.ordinary(filter),
				margin, clipType, includeFrom);
		var props = ProjectilePropHits.collect(level, source, start, end, search, filter);
		if (props.isEmpty()) return ordinary;

		var all = new ArrayList<>(ordinary);
		for (var hit : props) {
			if (includeFrom || !hit.getLocation().equals(start)) {
				all.add(hit);
			}
		}
		return all;
	}
}
