package top.ctnstudio.yearecho.mixin.entity;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ctnstudio.yearecho.util.collision.ProjectilePropHits;

import java.util.ArrayList;
import java.util.Comparator;

@Mixin(AbstractArrow.class)
public abstract class ArrowHitOrderMixin {
	// 26.1 在移动和发布命中事件前重新排序，实体中心不能代表长串末端的距离。
	@WrapOperation(method = "stepMoveAndHit(Lnet/minecraft/world/phys/BlockHitResult;)V",
			at = @At(value = "INVOKE", target = "Ljava/util/ArrayList;sort(Ljava/util/Comparator;)V", remap = false))
	private void yearEcho$sortHits(ArrayList<EntityHitResult> hits, Comparator<? super EntityHitResult> order,
			Operation<Void> original) {
		if (hits.size() < 2 || hits.stream().noneMatch(hit -> ProjectilePropHits.isProp(hit.getEntity()))) {
			original.call(hits, order);
			return;
		}
		var arrow = (AbstractArrow) (Object) this;
		var start = arrow.position();
		var byContact = Comparator.comparingDouble((EntityHitResult hit) -> start.distanceToSqr(hit.getLocation()))
				.thenComparingInt(hit -> ProjectilePropHits.isProp(hit.getEntity()) ? 0 : 1);
		original.call(hits, byContact);
		// 盆和炮节会让箭反弹，但原版仍会遍历余下目标。普通箭与 1.21.1 一样只处理首个命中。
		if (arrow.getPierceLevel() <= 0 && hits.size() > 1) {
			hits.subList(1, hits.size()).clear();
		}
	}
}
