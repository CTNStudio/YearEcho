package top.ctnstudio.yearecho.server.firecracker;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import top.ctnstudio.yearecho.common.advancement.FestivalAchievements;
import top.ctnstudio.yearecho.registry.YearEchoCriteriaTriggers;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

public class BlastFishing {
	private static final Map<Entity, Launch> LAUNCHES = new WeakHashMap<>();

	/** 使用爆炸事件处理后的目标，避免绕过其他模组移除的目标。 */
	public static void apply(ServerLevel level, List<Entity> affected, Vec3 pos, DamageSource source,
			@Nullable UUID owner, @Nullable UUID placer, double range, float damage) {
		level.sendParticles(ParticleTypes.BUBBLE, pos.x, pos.y, pos.z, 24, 0.8, 0.5, 0.8, 0.15);
		level.sendParticles(ParticleTypes.SPLASH, pos.x, pos.y + 0.3, pos.z, 20, 0.9, 0.4, 0.9, 0.2);
		boolean hit = false;
		for (var entity : affected) {
			if (!(entity instanceof AbstractFish fish) || fish.level() != level || !fish.isAlive() || !fish.isInWater()) continue;

			Vec3 center = fish.getBoundingBox().getCenter();
			double falloff = 1 - center.distanceTo(pos) / (2 * range);
			if (falloff <= 0 || level.clip(new ClipContext(pos, center, ClipContext.Block.COLLIDER,
					ClipContext.Fluid.NONE, fish)).getType() != HitResult.Type.MISS) continue;

			var area = fish.getBoundingBox().inflate(1);
			var before = level.getEntitiesOfClass(ItemEntity.class, area);
			hit |= FirecrackerExplosion.hurt(level, fish, source, (float) (3 * damage * falloff));
			Launch launch = new Launch(placer, owner, center.y, level.getGameTime());
			if (fish.isAlive()) {
				launch.push(fish, falloff);
				continue;
			}
			for (ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, area)) {
				if (!before.contains(drop) && drop.getItem().is(ItemTags.FISHES)) {
					launch.push(drop, falloff);
				}
			}
		}
		var player = owner == null ? null : level.getServer().getPlayerList().getPlayer(owner);
		if (hit && player != null) {
			YearEchoCriteriaTriggers.BLAST_FISHING.get().trigger(player);
		}
	}

	public static void tick(Entity entity) {
		if (!(entity instanceof AbstractFish || entity instanceof ItemEntity) || !(entity.level() instanceof ServerLevel level)) return;
		Launch launch = LAUNCHES.get(entity);
		if (launch == null) return;

		if (entity.isRemoved() || level.getGameTime() - launch.tick > 30 || entity.getDeltaMovement().y <= 0) {
			LAUNCHES.remove(entity);
			return;
		}
		if (entity.getY() > launch.height && !level.getFluidState(entity.blockPosition()).is(FluidTags.WATER)
				&& level.getFluidState(entity.blockPosition().below()).is(FluidTags.WATER)) {
			LAUNCHES.remove(entity);
			FestivalAchievements.share(level, 19, launch.placer, launch.owner);
		}
	}

	private record Launch(@Nullable UUID placer, @Nullable UUID owner, double height, long tick) {
		void push(Entity entity, double falloff) {
			entity.push(0, 0.45 + 0.65 * falloff, 0);
			entity.hurtMarked = true;
			if (owner != null || placer != null) {
				LAUNCHES.put(entity, this);
			}
		}
	}
}
