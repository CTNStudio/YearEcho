package top.ctnstudio.yearecho.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import top.ctnstudio.yearecho.api.firework.FireworkProgram;
import top.ctnstudio.yearecho.common.resource.FireworkLocators;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.util.collision.EntityContactBoxes;
import top.ctnstudio.yearecho.world.block.firework.ShowBlock;
import top.ctnstudio.yearecho.world.entity.firework.FireworkCarrierEntity;
import top.ctnstudio.yearecho.world.entity.firework.FireworkRack;

import java.util.List;

final class RackGeometryChecks {
	private static final double EPSILON_SQR = 1.0E-6;
	private static final Vec3 UP = new Vec3(0, 1, 0);

	static void run(GameTestHelper helper, Player player, BlockPos pos) {
		var level = helper.getLevel();
		var rack = level.getBlockState(pos);
		var saved = player.getMainHandItem();
		try {
			for (var facing : Direction.Plane.HORIZONTAL) {
				level.setBlockAndUpdate(pos, rack.setValue(BlockStateProperties.HORIZONTAL_FACING, facing));
				checkRow(helper, player, pos, facing, false);
				checkRow(helper, player, pos, facing, true);
			}
		} finally {
			level.setBlockAndUpdate(pos, rack);
			player.setItemInHand(InteractionHand.MAIN_HAND, saved);
		}
	}

	private static void checkRow(GameTestHelper helper, Player player, BlockPos pos, Direction facing, boolean doubles) {
		var level = helper.getLevel();
		var large = YearEchoItems.FIREWORK_TUBE_LARGE.get();
		var normal = YearEchoItems.FIREWORK_TUBE_NORMAL.get();
		for (var item : List.of(large, doubles ? large : normal, normal)) {
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
			ShowBlock.interact(level, pos, player, InteractionHand.MAIN_HAND);
			helper.assertTrue(player.getMainHandItem().isEmpty(), "Could not load adjacent tubes for " + facing);
		}
		var row = FireworkRack.loads(level, pos);
		helper.assertTrue(row.size() == 3, "Missing rack slots");
		var right = facing.getClockWise();
		var across = new Vec3(right.getStepX(), 0, right.getStepZ());
		var center = pos.getCenter().add(0, 1.0 / 16, 0);
		try {
			for (int slot = 0; slot < 3; slot++) {
				boolean big = slot == 0 || (slot == 1 && doubles);
				checkPose(helper, row, slot, center.add(across.scale((1 - slot) * 5.0 / 16)), UP, big);
			}
			var axis = UP.add(across.scale(0.4)).normalize();
			var foot = center.subtract(across.scale(5.0 / 16));
			row.get(2).mount(pos, axis);
			checkPose(helper, row, 2, foot, axis, false);
			helper.assertTrue(!row.get(2).getBoundingBox().intersects(row.get(1).getBoundingBox())
					&& !row.get(0).getBoundingBox().intersects(row.get(1).getBoundingBox()), "Rack bodies intersect");
			if (facing == Direction.NORTH || facing == Direction.EAST) {
				int slot = doubles ? 0 : 2;
				var base = doubles ? center.add(across.scale(5.0 / 16)) : foot;
				row.get(slot).mount(pos, axis);
				checkShots(helper, pos, row.get(slot), base, doubles);
			}
		} finally {
			for (var tube : row) {
				tube.discard();
			}
		}
	}

	private static void checkPose(GameTestHelper helper, List<FireworkCarrierEntity> row, int slot, Vec3 foot,
	                              Vec3 axis, boolean large) {
		var tube = row.get(slot);
		var box = EntityContactBoxes.at(tube);
		double scale = large ? 0.28 : 0.4;
		double height = (large ? 15 : 9) / 16.0;
		double halfWidth = (large ? 5 : 3) * scale / 16;
		var bottom = box.center().subtract(box.axisY().scale(box.halfExtents().y));
		helper.assertTrue(tube.rackSlot() == slot && bottom.distanceToSqr(foot) < EPSILON_SQR
				&& Math.abs(box.halfExtents().x - halfWidth) < 1E-6, "Misaligned rack contact box");
		helper.assertTrue(tube.mouthPosition().distanceToSqr(foot.add(axis.scale(height * scale))) < EPSILON_SQR,
				"Rack muzzle missed its axis");
		var eye = box.center().add(0, 2, 0);
		helper.assertTrue(FireworkRack.aimed(eye, UP.scale(-1), row) == tube, "Selected the neighboring tube");
		var local = FireworkLocators.fuseTip(large ? "firework_tube_large" : "firework_tube_normal", 0.5F);
		var tip = EntityContactBoxes.localToWorldPosition(tube, local, 1);
		helper.assertTrue(tip.distanceToSqr(foot.add(EntityContactBoxes.localToWorldVector(tube, local, 1).scale(scale)))
				< EPSILON_SQR, "Rack fuse separated from the body");
	}

	private static void checkShots(GameTestHelper helper, BlockPos pos, FireworkCarrierEntity tube, Vec3 foot, boolean large) {
		var model = large ? "firework_tube_large" : "firework_tube_normal";
		tube.igniteFromWire(null);
		int count = large ? 8 : 4;
		for (int shot = 0; shot < count; shot++) {
			var local = FireworkLocators.launch(model, tube.getUUID(), shot);
			var expected = foot.add(EntityContactBoxes.localToWorldVector(tube, local, 1).scale(large ? 0.28 : 0.4));
			helper.assertTrue(tube.launchPosition(1).distanceToSqr(expected) < EPSILON_SQR, "Wrong mounted port " + shot);
			int delay = shot == 0 ? 1 : FireworkProgram.DEFAULT_INTERVAL;
			for (int tick = 0; tick < delay; tick++) {
				tube.tick();
			}
			var rockets = helper.getLevel().getEntitiesOfClass(FireworkRocketEntity.class, new AABB(pos).inflate(3));
			helper.assertTrue(rockets.size() == 1 && rockets.get(0).position().distanceToSqr(expected) < EPSILON_SQR,
					"Shot left from the wrong rack port " + shot);
			rockets.get(0).discard();
		}
	}
}
