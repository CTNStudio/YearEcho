package top.ctnstudio.yearecho.common.advancement;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Predicate;

/** 粒子数量随客户端画质变化。服务端每响保留一个碰撞落点，不信任客户端成就请求。 */
class StringScraps {
	private static final Map<ServerLevel, PaperTrail<Vec3>> WORLDS = new WeakHashMap<>();

	static void burst(ServerLevel level, UUID owner, UUID stringId, Vec3 origin, boolean last) {
		PaperTrail<Vec3> scraps = WORLDS.computeIfAbsent(level, ignored -> new PaperTrail<>());
		Vec3 start = origin.add(0, .04, 0);
		BlockHitResult floor = level.clip(new ClipContext(start, start.add(0, -64, 0), ClipContext.Block.COLLIDER,
				ClipContext.Fluid.ANY, CollisionContext.empty()));
		if (floor.getType() == HitResult.Type.BLOCK && level.getFluidState(floor.getBlockPos()).isEmpty()) {
			scraps.scatter(owner, stringId, floor.getLocation().add(0, .01, 0), level.getGameTime());
		}
		if (last) {
			scraps.finish(owner, stringId);
		}
	}

	static boolean sweep(ServerLevel level, UUID player, Predicate<Vec3> touched) {
		PaperTrail<Vec3> scraps = WORLDS.get(level);
		return scraps != null && scraps.sweep(player, level.getGameTime(), touched, point -> available(level, point));
	}

	private static boolean available(ServerLevel level, Vec3 point) {
		BlockPos pos = BlockPos.containing(point);
		return level.getFluidState(pos).isEmpty() && !level.getBlockState(pos).is(BlockTags.FIRE)
				&& !level.getBlockState(pos).is(YearEchoBlocks.DUSTPAN.get())
				&& !level.getBlockState(pos).is(YearEchoBlocks.TRASH_BIN.get());
	}
}
