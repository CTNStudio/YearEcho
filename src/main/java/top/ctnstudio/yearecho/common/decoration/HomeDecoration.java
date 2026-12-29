package top.ctnstudio.yearecho.common.decoration;

import java.util.UUID;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.level.block.entity.BlockEntity;
import top.ctnstudio.yearecho.world.block.decoration.DoorPrintBlock;
import top.ctnstudio.yearecho.world.block.decoration.PaperBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import top.ctnstudio.yearecho.common.advancement.FestivalAchievements;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.DOUBLE_BLOCK_HALF;

public final class HomeDecoration {
	private static final String PLACER = "yearecho_ward_placer";
	private static final int WARD_RADIUS = 8;
	private static final int WARD_INTERVAL = 10;

	private HomeDecoration() {}

	public static boolean chestFront(BlockState state, Direction face) {
		return state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.FACING) == face;
	}

	public static void chestBlessing(Level level, BlockPos pos, Direction face) {
		if (level instanceof ServerLevel server && chestFront(level.getBlockState(pos.relative(face.getOpposite())), face)) {
			Vec3 center = pos.getCenter().add(-0.4 * face.getStepX(), -0.2, -0.4 * face.getStepZ());
			server.sendParticles(ParticleTypes.HAPPY_VILLAGER, center.x, center.y, center.z, 12, 0.18, 0.16, 0.18, 0.02);
		}
	}

	public static void placed(ServerPlayer player, Level level, BlockPos pos, BlockState state, int length) {
		Direction face = PaperBlock.face(state);
		if (!face.getAxis().isHorizontal()) return;
		if (DoorPrintBlock.onChest(state)) {
			chestBlessing(level, pos, face);
			return;
		}
		if (state.getBlock() instanceof DoorPrintBlock) {
			BlockPos lower = state.getValue(DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
			BlockEntity entity = level.getBlockEntity(lower);
			if (entity != null) {
				entity.getPersistentData().putString(PLACER, player.getUUID().toString());
				entity.setChanged();
			}
			return;
		}
		if (state.is(YearEchoBlocks.FU.get()) && state.getValue(PaperBlock.TURN) == 2
				&& level.getBlockState(pos.relative(face.getOpposite())).getBlock() instanceof DoorBlock) {
			FestivalAchievements.award(player, 33);
			return;
		}
		if (state.hasProperty(PaperBlock.PART)) {
			checkEntrance(player, level, pos, state, length);
		}
	}

	static void checkEntrance(ServerPlayer player, Level level, BlockPos pos, BlockState state, int length) {
		Direction face = PaperBlock.face(state);
		Direction step = PaperBlock.along(state);
		for (int index = 0; index < length; index++) {
			BlockPos tile = pos.relative(step, index);
			if (completesEntrance(level, tile, state, face)) {
				FestivalAchievements.award(player, 32);
				return;
			}
		}
	}

	private static boolean paper(Level level, BlockPos pos, Block block, Direction face) {
		if (!level.hasChunkAt(pos)) return false;
		BlockState state = level.getBlockState(pos);
		return state.is(block) && PaperBlock.face(state) == face;
	}

	private static boolean completesEntrance(Level level, BlockPos tile, BlockState state, Direction face) {
		Direction side = face.getClockWise();
		if (state.is(YearEchoBlocks.COUPLET_BANNER.get())) return entrance(level, tile.below(2), face);
		for (int height = 0; height <= 1; height++) {
			BlockPos base = tile.below(height);
			if (entrance(level, base.relative(side), face) || entrance(level, base.relative(side.getOpposite()), face)) {
				return true;
			}
		}
		return false;
	}

	// The origin is in the paper layer, in front of the lower half of either door leaf.
	private static boolean entrance(Level level, BlockPos origin, Direction face) {
		BlockPos door = origin.relative(face.getOpposite());
		if (!doorAt(level, door, face)) return false;
		Direction side = partnerSide(level.getBlockState(door));
		boolean pair = doubleDoor(level, door, side);
		BlockPos end = pair ? origin.relative(side) : origin;
		return vertical(level, origin.relative(side.getOpposite()), face) && vertical(level, end.relative(side), face)
				&& (banner(level, origin, face) || pair && banner(level, end, face));
	}

	private static boolean vertical(Level level, BlockPos pos, Direction face) {
		Block strip = YearEchoBlocks.VERTICAL_COUPLET.get();
		return written(level, pos, strip, face) || written(level, pos.above(), strip, face);
	}

	private static boolean banner(Level level, BlockPos pos, Direction face) {
		return written(level, pos.above(2), YearEchoBlocks.COUPLET_BANNER.get(), face);
	}

	private static boolean written(Level level, BlockPos pos, Block block, Direction face) {
		if (!paper(level, pos, block, face)) return false;
		PaperRun run = PaperRun.find(level, pos);
		return run != null && run.tiles.stream().anyMatch(tile -> !tile.isEmpty());
	}

	private static boolean doorAt(Level level, BlockPos pos, Direction face) {
		if (!level.hasChunkAt(pos)) return false;
		BlockState door = level.getBlockState(pos);
		if (!(door.getBlock() instanceof DoorBlock) || door.getValue(DoorBlock.HALF) != DoubleBlockHalf.LOWER
				|| door.getValue(DoorBlock.FACING).getAxis() != face.getAxis()) return false;
		BlockState upper = level.getBlockState(pos.above());
		return upper.is(door.getBlock()) && upper.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER
				&& upper.getValue(DoorBlock.FACING) == door.getValue(DoorBlock.FACING)
				&& upper.getValue(DoorBlock.HINGE) == door.getValue(DoorBlock.HINGE);
	}

	private static Direction partnerSide(BlockState door) {
		Direction facing = door.getValue(DoorBlock.FACING);
		return door.getValue(DoorBlock.HINGE) == DoorHingeSide.LEFT ? facing.getClockWise() : facing.getCounterClockWise();
	}

	private static boolean doubleDoor(Level level, BlockPos door, Direction side) {
		BlockState first = level.getBlockState(door);
		BlockPos other = door.relative(side);
		if (!doorAt(level, other, first.getValue(DoorBlock.FACING))) return false;
		BlockState second = level.getBlockState(other);
		return second.getValue(DoorBlock.FACING) == first.getValue(DoorBlock.FACING)
				&& partnerSide(second) == side.getOpposite();
	}

	private static boolean print(Level level, BlockPos pos, Block block, Direction face) {
		return paper(level, pos, block, face) && paper(level, pos.above(), block, face)
				&& level.getBlockState(pos).getValue(DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER
				&& level.getBlockState(pos.above()).getValue(DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER;
	}

	/** 仅约束新贴的门神，旧档和普通墙上的门画仍可取下或翻面。 */
	public static boolean fitsDoor(Level level, BlockPos lower, Direction face, Block picture) {
		BlockPos door = lower.relative(face.getOpposite());
		if (!doorAt(level, door, face)) return false;
		Direction side = partnerSide(level.getBlockState(door));
		if (!level.hasChunkAt(door.relative(side))) return false;
		if (!doubleDoor(level, door, side)) return picture == YearEchoBlocks.ZHONG_KUI_PRINT.get();
		if (picture == YearEchoBlocks.ZHONG_KUI_PRINT.get()) return false;
		BlockState adjacent = level.getBlockState(lower.relative(side));
		return !(adjacent.getBlock() instanceof DoorPrintBlock) || PaperBlock.face(adjacent) != face
				|| picture == YearEchoBlocks.QIN_QIONG_PRINT.get() && adjacent.is(YearEchoBlocks.YUCHI_GONG_PRINT.get())
				|| picture == YearEchoBlocks.YUCHI_GONG_PRINT.get() && adjacent.is(YearEchoBlocks.QIN_QIONG_PRINT.get());
	}

	private static boolean activeWard(Level level, BlockPos lower, Direction face) {
		BlockPos door = lower.relative(face.getOpposite());
		if (!doorAt(level, door, face)) return false;
		Direction side = partnerSide(level.getBlockState(door));
		if (print(level, lower, YearEchoBlocks.ZHONG_KUI_PRINT.get(), face)) {
			BlockPos left = door.relative(side);
			BlockPos right = door.relative(side.getOpposite());
			return level.hasChunkAt(left) && level.hasChunkAt(right) && !doorAt(level, left, face) && !doorAt(level, right, face);
		}
		if (!doubleDoor(level, door, side)) return false;
		BlockPos partner = lower.relative(side);
		Block qin = YearEchoBlocks.QIN_QIONG_PRINT.get();
		Block yuchi = YearEchoBlocks.YUCHI_GONG_PRINT.get();
		return print(level, lower, qin, face) && print(level, partner, yuchi, face)
				|| print(level, lower, yuchi, face) && print(level, partner, qin, face);
	}

	// Only one lower half ticks per valid ward, even when the pictures trade sides.
	public static boolean wardAnchor(BlockState state) {
		return state.is(YearEchoBlocks.QIN_QIONG_PRINT.get()) || state.is(YearEchoBlocks.ZHONG_KUI_PRINT.get());
	}

	public static void tickWard(Level level, BlockPos pos, BlockState state) {
		if ((level.getGameTime() + pos.hashCode()) % WARD_INTERVAL != 0) return;
		Direction face = PaperBlock.face(state);
		if (!activeWard(level, pos, face)) return;
		Vec3 center = pos.relative(face.getOpposite()).getCenter();
		AABB area = new AABB(center, center).inflate(WARD_RADIUS, 4, WARD_RADIUS);
		boolean repelled = false;
		for (Mob mob : level.getEntitiesOfClass(Mob.class, area, target -> target instanceof Enemy && target.isAlive()
				&& !target.isNoAi() && target.isPushable() && !target.isPassenger())) {
			Vec3 away = mob.position().subtract(center).multiply(1, 0, 1);
			if (Math.abs(mob.getY() - center.y) > 4 || away.lengthSqr() > WARD_RADIUS * WARD_RADIUS) continue;
			if (away.lengthSqr() < 0.001) { away = new Vec3(face.getStepX(), 0, face.getStepZ()); }
			Vec3 direction = away.normalize();
			mob.setTarget(null);
			mob.getNavigation().stop();
			mob.push(direction.x * 0.45, 0.08, direction.z * 0.45);
			repelled = true;
		}
		if (repelled && level instanceof ServerLevel server) {
			UUID first = takePlacer(level, pos);
			UUID second = null;
			if (state.is(YearEchoBlocks.QIN_QIONG_PRINT.get())) {
				Direction side = partnerSide(level.getBlockState(pos.relative(face.getOpposite())));
				second = takePlacer(level, pos.relative(side));
			}
			if (first != null || second != null) {
				FestivalAchievements.share(server, 35, first, second);
			}
		}
	}

	private static @Nullable UUID takePlacer(Level level, BlockPos pos) {
		BlockEntity entity = level.getBlockEntity(pos);
		if (entity == null || !entity.getPersistentData().contains(PLACER)) return null;
		String value = entity.getPersistentData().getStringOr(PLACER, "");
		entity.getPersistentData().remove(PLACER);
		entity.setChanged();
		try {
			return UUID.fromString(value);
		} catch (IllegalArgumentException malformedId) {
			return null;
		}
	}
}
