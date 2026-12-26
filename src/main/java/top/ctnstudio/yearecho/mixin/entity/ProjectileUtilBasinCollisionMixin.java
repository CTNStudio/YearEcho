package top.ctnstudio.yearecho.mixin.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import top.ctnstudio.yearecho.util.collision.BasinRayBounds;
import top.ctnstudio.yearecho.world.entity.firecracker.BigRedFirecracker;
import top.ctnstudio.yearecho.world.entity.firecracker.FlyingBasinEntity;

@Mixin(ProjectileUtil.class)
public abstract class ProjectileUtilBasinCollisionMixin {

	@Redirect(method = {
			"getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;",
			"getEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;F)Lnet/minecraft/world/phys/EntityHitResult;"
	}, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/Entity;getBoundingBox()Lnet/minecraft/world/phys/AABB;"))
	private static AABB yearEcho$rayBounds(Entity target) {
		AABB bounds = target.getBoundingBox();
		return target instanceof FlyingBasinEntity || target instanceof BigRedFirecracker
				? new BasinRayBounds(bounds, target) : bounds;
	}
}
