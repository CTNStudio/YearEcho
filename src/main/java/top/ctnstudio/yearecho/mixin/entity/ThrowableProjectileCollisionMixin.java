package top.ctnstudio.yearecho.mixin.entity;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import top.ctnstudio.yearecho.world.entity.projectile.firecracker.ThrownSnapCracker;
import top.ctnstudio.yearecho.util.collision.SnapCrackerHitSelection;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.Predicate;

@Mixin(ThrowableProjectile.class)
public abstract class ThrowableProjectileCollisionMixin {
	@WrapOperation(method = "tick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/projectile/ProjectileUtil;getHitResultOnMoveVector(Lnet/minecraft/world/entity/Entity;Ljava/util/function/Predicate;)Lnet/minecraft/world/phys/HitResult;"))
	private HitResult yearEcho$selectSnapCrackerHit(Entity projectile, Predicate<Entity> filter,
	                                                         Operation<HitResult> original) {
		if (projectile instanceof ThrownSnapCracker snap) {
			return SnapCrackerHitSelection.find(snap, filter);
		}

		var hit = original.call(projectile, filter.and(SnapCrackerHitSelection::ordinary));
		return SnapCrackerHitSelection.includeProps(projectile, filter, hit);
	}
}
