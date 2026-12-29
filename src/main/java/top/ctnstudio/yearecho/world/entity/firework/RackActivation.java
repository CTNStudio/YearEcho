package top.ctnstudio.yearecho.world.entity.firework;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gameevent.BlockPositionSource;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEventListener;
import net.minecraft.world.level.gameevent.PositionSource;
import net.minecraft.world.phys.Vec3;
import top.ctnstudio.yearecho.common.advancement.FestivalAchievements;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;

import java.util.HashMap;
import java.util.Map;

/** 监听已经发生的开关操作。归属不明的红石由普通通电路径点火。 */
final class RackActivation implements GameEventListener {
	private static final RackPulse PULSE = new RackPulse();
	private final FireworkCarrierEntity load;
	private final BlockPos rack;
	private final PositionSource position;

	RackActivation(FireworkCarrierEntity load, BlockPos rack) {
		this.load = load;
		this.rack = rack;
		position = new BlockPositionSource(rack);
	}

	@Override
	public PositionSource getListenerSource() {
		return position;
	}

	@Override
	public int getListenerRadius() {
		return 16;
	}

	@Override
	public boolean handleGameEvent(ServerLevel level, Holder<GameEvent> event, GameEvent.Context context, Vec3 pos) {
		if (event != GameEvent.BLOCK_ACTIVATE || !(context.sourceEntity() instanceof ServerPlayer player)
				|| player.isSpectator() || player.level() != level || !load.awaitingPower(rack)) return false;
		var source = BlockPos.containing(pos);
		if (!level.hasChunkAt(source) || !level.hasChunkAt(rack)
				|| !level.getBlockState(rack).is(YearEchoBlocks.FIREWORK_RACK.get())) return false;
		var block = level.getBlockState(source).getBlock();
		if (!(block instanceof LeverBlock || block instanceof ButtonBlock)) return false;
		if (!new Trace(level, source).feeds(rack, 0) || !FireworkRack.start(level, rack, null)) return false;
		FestivalAchievements.rack(player, PULSE.id(context), rack);
		return true;
	}

	/** 从架子反向核对有输出的相邻块，仅沿同层、强度逐格递增的红石粉追溯。 */
	private static final class Trace {
		private final ServerLevel level;
		private final BlockPos source;
		private final Map<BlockPos, Boolean> wires = new HashMap<>();

		private Trace(ServerLevel level, BlockPos source) {
			this.level = level;
			this.source = source;
		}

		private boolean feeds(BlockPos receiver, int power) {
			if (!level.hasChunksAt(receiver.offset(-2, -1, -2), receiver.offset(2, 1, 2))) return false;
			boolean found = false;
			for (Direction side : Direction.values()) {
				var next = receiver.relative(side);
				var state = level.getBlockState(next);
				if (power > 0 && side.getAxis().isHorizontal() && (risingWire(next.above(), power)
						|| risingWire(next.below(), power))) return false;
				if (power > 0 && state.is(Blocks.REDSTONE_WIRE)) {
					int strength = state.getValue(BlockStateProperties.POWER);
					if (strength <= power) continue;
					if (side.getAxis().isVertical() || strength != power + 1 || !traced(next, strength)) return false;
				} else {
					int result = incoming(next, state, side, power > 0);
					if (result < 0) return false;
					if (result == 0) continue;
				}
				found = true;
			}
			return found;
		}

		private int incoming(BlockPos next, BlockState state, Direction side, boolean tracingWire) {
			int strength = level.getSignal(next, side);
			if (strength <= 0) return 0;
			if (state.is(Blocks.REDSTONE_WIRE)) return traced(next, strength) ? 1 : -1;
			if (next.equals(source)) return 1;
			if (state.isSignalSource() || !state.isRedstoneConductor(level, next)) return -1;
			return direct(next, tracingWire);
		}

		private boolean traced(BlockPos wire, int strength) {
			var known = wires.get(wire);
			if (known != null) return known;
			if (wires.size() >= 128) return false;
			wires.put(wire, false);
			boolean valid = feeds(wire, strength);
			wires.put(wire, valid);
			return valid;
		}

		private boolean risingWire(BlockPos pos, int power) {
			var state = level.getBlockState(pos);
			return state.is(Blocks.REDSTONE_WIRE) && state.getValue(BlockStateProperties.POWER) > power;
		}

		// 红石粉更新时原版暂时禁用红石粉自身的输出，不能把它给下方实心块的强充能当成第二个电源。
		private int direct(BlockPos conductor, boolean tracingWire) {
			int result = 0;
			for (Direction side : Direction.values()) {
				BlockPos next = conductor.relative(side);
				int signal = level.getDirectSignal(next, side);
				if (signal == 0) continue;
				if (level.getBlockState(next).is(Blocks.REDSTONE_WIRE)) {
					if (tracingWire) continue;
					if (!traced(next, signal)) return -1;
				} else {
					if (!next.equals(source)) {
						return -1;
					}
				}
				result = 1;
			}
			return result;
		}
	}
}
