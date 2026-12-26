package top.ctnstudio.yearecho.gametest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import top.ctnstudio.yearecho.common.gameplay.placement.PropPlacement;
import top.ctnstudio.yearecho.registry.YearEchoEntityTypes;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.util.collision.EntityContactBoxes;
import top.ctnstudio.yearecho.world.entity.firecracker.BigRedFirecracker;
import top.ctnstudio.yearecho.world.entity.firecracker.FlyingBasinEntity;

import java.util.List;
import java.util.function.Predicate;

class ProjectileCollisionChecks {
	static void verify(GameTestHelper helper, Player player) {
		var level = helper.getLevel();
		var centre = player.position().add(0, 2, 0);
		var red = fullChain(level, centre);
		helper.assertTrue(level.addFreshEntity(red), "Cannot add long firecracker chain");
		try {
			checkEnd(helper, player, red, 0);
			checkEnd(helper, player, red, red.size() - 1);
			checkOrigin(helper, red);
			checkMixedTargets(helper, red);
		} finally {
			red.discard();
		}
		for (var item : List.of(YearEchoItems.IRON_BASIN.get(), Items.BUCKET)) {
			var basin = (FlyingBasinEntity) PropPlacement.createPreview(player, new ItemStack(item));
			basin.setPos(centre);
			helper.assertTrue(level.addFreshEntity(basin), "Cannot add test basin");
			try {
				checkBasin(helper, player, basin);
			} finally {
				basin.discard();
			}
		}
	}

	private static BigRedFirecracker fullChain(ServerLevel level, Vec3 centre) {
		var red = new BigRedFirecracker(YearEchoEntityTypes.BIG_RED_FIRECRACKER.get(), level);
		red.setPos(centre);
		var saved = red.saveWithoutId(new CompoundTag());
		var sections = new ListTag();
		int count = BigRedFirecracker.CAPACITY;
		for (int i = 0; i < count; i++) {
			var pos = new ListTag();
			pos.add(DoubleTag.valueOf(centre.x + (i - (count - 1) * 0.5) * BigRedFirecracker.SECTION_STEP));
			pos.add(DoubleTag.valueOf(centre.y));
			pos.add(DoubleTag.valueOf(centre.z));
			var section = new CompoundTag();
			section.put("Pos", pos);
			section.put("Prev", pos.copy());
			sections.add(section);
		}
		saved.put("Sections", sections);
		red.load(saved);
		return red;
	}

	private static void checkEnd(GameTestHelper helper, Player player, BigRedFirecracker red, int index) {
		var level = helper.getLevel();
		var end = red.point(index, 1);
		helper.assertTrue(red.getBoundingBox().contains(end), "Reload lost the end of the chain");
		var from = end.add(0, 1, 0);
		var to = end.add(0, -1, 0);
		var arrow = new Arrow(EntityType.ARROW, level);
		arrow.setPos(from);
		var search = arrow.getBoundingBox().expandTowards(to.subtract(from)).inflate(1);
		Predicate<Entity> onlyChain = target -> target == red;
		helper.assertTrue(level.getEntities(arrow, search, onlyChain).isEmpty(), "Test ray reaches the centre section");
		var section = red.hitSectionIndex(from, to);
		helper.assertTrue(section != null && section.index() == index, "Test ray missed the requested section");
		var expected = section.point();
		checkHit(helper, ProjectileUtil.getEntityHitResult(player, from, to, search, onlyChain, 4.0), red, expected);
		checkHit(helper, ProjectileUtil.getEntityHitResult(level, arrow, from, to, search, onlyChain), red, expected);
		checkHit(helper, ProjectileUtil.getEntityHitResult(level, arrow, from, to, search, onlyChain, 0.3F), red, expected);
		helper.assertTrue(ProjectileUtil.getEntityHitResult(player, from, to, search, onlyChain, 0.01) == null,
				"Pick ignored the distance limit");
		helper.assertTrue(ProjectileUtil.getEntityHitResult(level, arrow, from, end.add(0, 0.5, 0), search, onlyChain) == null,
				"Hit a section behind a blocking surface");
		helper.assertTrue(ProjectileUtil.getEntityHitResult(level, arrow, from, to, search, target -> false) == null,
				"Chain ignored the projectile filter");
	}

	private static void checkOrigin(GameTestHelper helper, BigRedFirecracker red) {
		var level = helper.getLevel();
		var arrow = new Arrow(EntityType.ARROW, level);
		var start = red.point(0, 1);
		var end = start.add(0, 1, 0);
		var search = new AABB(start, end).inflate(1);
		Predicate<Entity> onlyChain = target -> target == red;
		checkHit(helper, ProjectileUtil.getEntityHitResult(arrow, start, end, search, onlyChain, 0.0), red, start);
		helper.assertTrue(ProjectileUtil.getEntityHitResult(level, arrow, end.add(0, 0, 0.25),
				start.add(0, -1, 0.25), search, onlyChain, 0.3F) == null, "Margin widened the chain");
		helper.assertTrue(arrow.startRiding(red, true), "Cannot mount the test chain");
		try {
			helper.assertTrue(ProjectileUtil.getEntityHitResult(arrow, start, end, search, onlyChain, 1.0) == null,
					"Picked a section on the same vehicle");
		} finally {
			arrow.stopRiding();
		}
	}

	private static void checkMixedTargets(GameTestHelper helper, BigRedFirecracker red) {
		var level = helper.getLevel();
		var section = red.point(red.size() / 2 + 12, 1);
		var start = section.add(0, 0, -2);
		var end = section.add(0, 0, 2);
		var search = new AABB(start, end).inflate(1);
		var arrow = new Arrow(EntityType.ARROW, level);
		arrow.setPos(start);
		var stand = new ArmorStand(level, section.x + 0.42, section.y - 0.5, section.z - 1);
		helper.assertTrue(level.addFreshEntity(stand), "Cannot add ordinary target");
		try {
			Predicate<Entity> either = target -> target == red || target == stand;
			var contact = red.hitSectionIndex(start, end).point();
			checkHit(helper, ProjectileUtil.getEntityHitResult(level, arrow, start, end, search, either, 0), red, contact);
			var ordinary = stand.position();
			checkHit(helper, ProjectileUtil.getEntityHitResult(level, arrow, start, end, search, either, 0.3F), stand, ordinary);
			// 站架膨胀后的正面在炮节之前，返回的实体中心在炮节之后。
			stand.setPos(section.add(0, -0.5, 0.25));
			checkHit(helper, ProjectileUtil.getEntityHitResult(level, arrow, start, end, search, either, 0.3F), red, contact);
		} finally {
			stand.discard();
		}
	}

	private static void checkBasin(GameTestHelper helper, Player player, FlyingBasinEntity basin) {
		var shell = EntityContactBoxes.basinShell(basin);
		var above = shell.center().add(shell.axisY());
		var below = shell.center().subtract(shell.axisY());
		var search = basin.getBoundingBox().inflate(1);
		Predicate<Entity> onlyBasin = target -> target == basin;
		var level = helper.getLevel();
		helper.assertTrue(ProjectileUtil.getEntityHitResult(level, player, above, shell.center(), search, onlyBasin, 0.3F) == null,
				"Empty space inside a basin blocked the projectile");
		var floor = EntityContactBoxes.clip(basin, above, below).orElseThrow().position();
		checkHit(helper, ProjectileUtil.getEntityHitResult(level, player, above, below, search, onlyBasin, 0.3F), basin, floor);
	}

	private static void checkHit(GameTestHelper helper, EntityHitResult hit, Entity target, Vec3 expected) {
		helper.assertTrue(hit != null && hit.getEntity() == target && hit.getLocation().distanceToSqr(expected) < 1E-8,
				"Expected the actual contact point on " + target.getType());
	}
}
