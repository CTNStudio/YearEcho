package top.ctnstudio.yearecho.util.collision;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import top.ctnstudio.yearecho.world.entity.firecracker.BigRedFirecracker;
import top.ctnstudio.yearecho.world.entity.firecracker.FlyingBasinEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public class ProjectilePropHits {
	public static boolean isProp(Entity target) {
		return target instanceof FlyingBasinEntity || target instanceof BigRedFirecracker;
	}

	public static Predicate<Entity> ordinary(Predicate<Entity> filter) {
		return target -> !isProp(target) && filter.test(target);
	}

	public static @Nullable EntityHitResult nearest(Vec3 start, double limitSqr,
			@Nullable EntityHitResult closest, List<EntityHitResult> props) {
		// 与 1.21.1 一样，已有命中按原方法返回的位置比较，等距时取实际接触点。
		double distance = closest == null ? limitSqr : start.distanceToSqr(closest.getLocation());
		for (var hit : props) {
			double candidate = start.distanceToSqr(hit.getLocation());
			if (candidate <= distance) {
				closest = hit;
				distance = candidate;
			}
		}
		return closest;
	}

	// 直接使用调用方截到方块前的射线。原版区段查询只索引长串的中心，末端需单独查找。
	public static List<EntityHitResult> collect(Level level, Entity source, Vec3 start, Vec3 end,
			AABB search, Predicate<Entity> filter) {
		var hits = new ArrayList<EntityHitResult>();
		for (var basin : level.getEntitiesOfClass(FlyingBasinEntity.class, search,
				target -> target != source && filter.test(target))) {
			var contact = EntityContactBoxes.clip(basin, start, end).orElse(null);
			if (contact != null) {
				hits.add(new EntityHitResult(basin, contact.position()));
			}
		}
		for (var red : BigRedFirecracker.near(level, search)) {
			if (red == source || !filter.test(red)) continue;

			var section = red.hitSectionIndex(start, end);
			if (section != null) {
				hits.add(new EntityHitResult(red, section.point()));
			}
		}
		return hits;
	}
}
