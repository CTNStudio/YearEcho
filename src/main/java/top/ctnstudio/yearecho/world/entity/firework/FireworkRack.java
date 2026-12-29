package top.ctnstudio.yearecho.world.entity.firework;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;
import top.ctnstudio.yearecho.util.collision.EntityContactBoxes;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public final class FireworkRack {
	public static @Nullable Vec3 base(Level level, BlockPos pos, int slot) {
		if (slot < 0 || slot >= 3 || !level.hasChunkAt(pos)) return null;
		var state = level.getBlockState(pos);
		if (!state.is(YearEchoBlocks.FIREWORK_RACK.get()) || !state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
			return null;
		}
		var facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
		// In the unrotated model the three openings are centered at x = 13, 8 and 3.
		double offset = (slot - 1) * (5.0 / 16);
		return pos.getCenter().add(facing.getStepZ() * offset, 0, -facing.getStepX() * offset);
	}

	public static List<FireworkCarrierEntity> loads(ServerLevel level, BlockPos pos) {
		if (base(level, pos, 0) == null) return List.of();
		var loads = level.getEntitiesOfClass(FireworkCarrierEntity.class, new AABB(pos).inflate(2),
				load -> load.isAlive() && load.onRack(pos));
		loads.sort(Comparator.comparingLong(FireworkCarrierEntity::rackOrder));
		return loads;
	}

	public static boolean install(ServerLevel level, BlockPos pos, Player player, FireworkCarrierEntity load) {
		if (load.mounted() || load.level() != level) return false;
		var current = loads(level, pos);
		if (current.size() >= 3 || current.stream().anyMatch(FireworkCarrierEntity::isIgnited)) return false;
		int occupied = 0;
		long order = 0;
		for (var other : current) {
			occupied |= 1 << other.rackSlot();
			order = Math.max(order, other.rackOrder() + 1);
		}
		load.install(pos, Integer.numberOfTrailingZeros(~occupied), order, player);
		return load.onRack(pos);
	}

	public static FireworkCarrierEntity aimed(Player player, List<FireworkCarrierEntity> loads) {
		return aimed(player.getEyePosition(), player.getLookAngle(), loads);
	}

	public static FireworkCarrierEntity aimed(Vec3 eye, Vec3 look, List<FireworkCarrierEntity> loads) {
		FireworkCarrierEntity nearest = null;
		double distance = Double.POSITIVE_INFINITY;
		for (var load : loads) {
			double reach = eye.distanceTo(load.position()) + load.getBbHeight() + load.getBbWidth();
			var hit = EntityContactBoxes.clip(load, eye, eye.add(look.scale(reach))).orElse(null);
			if (hit != null && eye.distanceToSqr(hit.position()) < distance) {
				nearest = load;
				distance = eye.distanceToSqr(hit.position());
			}
		}
		if (nearest != null) return nearest;

		// A click on the wooden beam may pass between tubes.
		return loads.stream().min(Comparator.comparingDouble(load ->
				load.getBoundingBox().getCenter().subtract(eye).cross(look).lengthSqr())).orElseThrow();
	}

	static @Nullable UUID owner(String id) {
		try {
			return id.isEmpty() ? null : UUID.fromString(id);
		} catch (IllegalArgumentException invalid) {
			return null;
		}
	}

	static boolean start(ServerLevel level, BlockPos pos, @Nullable UUID owner) {
		var items = loads(level, pos);
		if (items.stream().anyMatch(FireworkCarrierEntity::isIgnited)) return false;
		for (var load : items) {
			if (load.isSpentTube()) continue;
			load.startSequence(owner);
			return load.isIgnited();
		}
		return false;
	}

	static void advance(ServerLevel level, BlockPos pos, FireworkCarrierEntity last, @Nullable UUID owner) {
		for (var load : loads(level, pos)) {
			if (load.rackOrder() <= last.rackOrder() || load.isSpentTube() || load.isIgnited()) continue;
			load.startSequence(owner);
			return;
		}
	}
}
