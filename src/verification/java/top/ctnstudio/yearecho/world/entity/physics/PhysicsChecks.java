package top.ctnstudio.yearecho.world.entity.physics;

import net.minecraft.nbt.CompoundTag;
import java.util.UUID;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import org.joml.Quaternionf;
import top.ctnstudio.yearecho.api.physics.PhysicsTags;
import top.ctnstudio.yearecho.common.collision.OrientedBox;
import top.ctnstudio.yearecho.util.collision.EntityContactBoxes;
import top.ctnstudio.yearecho.util.collision.ProjectilePropHits;
import top.ctnstudio.yearecho.world.entity.firecracker.BigRedPhysics;
import top.ctnstudio.yearecho.world.entity.firecracker.BigRedPhysics.Section;
import top.ctnstudio.yearecho.world.entity.firework.ChainBodyPhysics;

public class PhysicsChecks {
	public static void run() {
		checkChainPhysics();
		checkSoftContacts();
		checkBentString();
		checkJoinedStrings();
		checkWallAndFloor();
		checkShell();
		checkRayOrigin();
		checkHitDistance();
		checkRope();
		checkRest();
		checkAnchor();
	}

	private static OrientedBox straight(OrientedBox body, int spent) {
		var axis = body.axisY().toVector3f();
		var angle = new Quaternionf().rotationTo(0, 1, 0, axis.x, axis.y, axis.z);
		return new ChainBodyPhysics().pose(body.center().add(0, -0.5, 0), angle, 1).sections(body, spent);
	}

	private static void checkBentString() {
		var links = new ChainBodyPhysics();
		var head = new Quaternionf();
		var box = OrientedBox.fromAabb(new AABB(-0.25, 0, -0.25, 0.25, 1, 0.25));
		var client = new ChainBodyPhysics();
		client.receive(links.encode());
		for (int i = 1; i <= 5; i++) {
			links.setMotion(i, head, new Quaternionf().rotateZ(i * 0.36F), Vec3.ZERO, Vec3.ZERO);
		}
		client.receive(links.encode());
		var solved = links.pose(Vec3.ZERO, head, 1);
		var rendered = client.pose(Vec3.ZERO, head, 1);
		var halfway = client.pose(Vec3.ZERO, head, 0.5F);
		check(solved.end(6).x > 0.5, "The string remained rigid");
		var bent = solved.sections(box, 1);
		check(bent.bounds().maxX > 0.5, "Broad phase missed bent tail");
		for (int i = 0; i < 6; i++) {
			check(rendered.end(i + 1).distanceTo(solved.end(i + 1)) < 1E-4, "Joint sync mismatch");
			check(Math.abs(halfway.end(i).distanceTo(halfway.end(i + 1)) - 1.0 / 6) < 1E-6, "Interpolated link stretched");
			var part = bent.parts().get(5 - i);
			check(part.center().distanceTo(solved.end(i).lerp(solved.end(i + 1), 0.5)) < 1E-7, "Box left link");
			var wall = OrientedBox.fromAabb(new AABB(part.center(), part.center()).inflate(0.01));
			check(bent.intersects(wall), "Missing collision at link " + i);
		}
		Vec3 tail = solved.end(6);
		var lower = links.pose(tail.add(0, -1, 0), head, 1);
		check(lower.end(0).distanceTo(tail) < 1E-7, "Connection did not follow bent tail");
	}

	private static void checkWallAndFloor() {
		var floor = OrientedBox.fromAabb(new AABB(-2, -1, -2, 2, 0, 2));
		var wall = OrientedBox.fromAabb(new AABB(-1, 0, -2, 0, 2, 2));
		var upright = straight(OrientedBox.fromAabb(new AABB(0, 0, 0, 0.5, 1, 0.5)), 0);
		check(upright.minimumTranslationVector(floor) == null && upright.minimumTranslationVector(wall) == null, "Flush placement rejected");
		check(upright.move(new Vec3(-0.01, 0, 0)).minimumTranslationVector(wall) != null, "Missed wall penetration");
		check(upright.move(new Vec3(0, -0.01, 0)).minimumTranslationVector(floor) != null, "Missed floor penetration");
		var flat = new OrientedBox(new Vec3(0.5, 0.25, 0.25), upright.halfExtents(),
				new Vec3(0, -1, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1));
		var fallen = straight(flat, 0);
		check(fallen.minimumTranslationVector(floor) == null && fallen.minimumTranslationVector(wall) == null, "Horizontal placement rejected");
		check(fallen.move(new Vec3(0, -0.01, 0)).minimumTranslationVector(floor) != null, "Horizontal string missed floor");
	}

	private static void checkShell() {
		var floor = OrientedBox.fromAabb(new AABB(0, 0, 0, 1, 0.1, 1));
		var wall = OrientedBox.fromAabb(new AABB(0, 0.1, 0, 0.1, 1, 1));
		var shell = OrientedBox.fromAabb(new AABB(0, 0, 0, 1, 1, 1)).withParts(List.of(floor, wall));
		var body = OrientedBox.fromAabb(new AABB(0.04, 0.03, 0.3, 0.24, 0.23, 0.5));
		Vec3 push = body.minimumTranslationVector(shell);
		check(push != null && push.length() < 0.1 && !body.move(push).intersects(shell), "Shell corner");
		Vec3 back = shell.minimumTranslationVector(body);
		check(back != null && !shell.move(back).intersects(body), "Moving shell corner");
		check(body.move(new Vec3(0.3, 0.3, 0)).minimumTranslationVector(shell) == null, "Hollow interior");
	}

	private static void checkRayOrigin() {
		float a = (float) Math.sin(0.72);
		float b = (float) Math.cos(0.72);
		var box = new OrientedBox(Vec3.ZERO, new Vec3(0.5, 0.5, 0.5),
				new Vec3(b, 0, a), new Vec3(0, 1, 0), new Vec3(-a, 0, b));
		var start = new Vec3(0.21, 0.15, 0.13);
		check(EntityContactBoxes.clip(box, start, start).orElseThrow().position().equals(start), "Inside point");
		check(EntityContactBoxes.clip(box, start, new Vec3(1, 0, 0)).orElseThrow().position().equals(start), "Inside ray");
	}

	private static void checkHitDistance() {
		// 离线只比较命中位置，无需构造世界和实体。
		var start = new Vec3(7, 3, -8);
		var near = new EntityHitResult(null, start.add(0, 0, 1));
		var far = new EntityHitResult(null, start.add(0, 0, 2));
		var tie = new EntityHitResult(null, near.getLocation());
		check(ProjectilePropHits.nearest(start, 4, near, List.of(far)) == near, "Closer ordinary target");
		check(ProjectilePropHits.nearest(start, 4, far, List.of(near)) == near, "Closer section");
		check(ProjectilePropHits.nearest(start, 4, near, List.of(tie)) == tie, "Equal contact distance");
		check(ProjectilePropHits.nearest(start, 1, null, List.of(far, near)) == near, "Exact pick limit");
		check(ProjectilePropHits.nearest(start, 3, null, List.of(far)) == null, "Squared pick limit");
	}

	private static void checkRope() {
		check(PropRopeSolver.ropePull(-1, 1, 0, false, 1) == 0, "Slack rope");
		check(PropRopeSolver.ropePull(1, 0, 0, true, 1) == 0, "Fixed endpoints");
		check(PropRopeSolver.ropePull(0.5, 2, 0, true, 1) == 0.25, "Rigid rope");
		double soft = PropRopeSolver.ropePull(0.5, 2, 0, false, 0.25);
		check(soft > 0 && soft < 0.25, "Rope compliance");
		check(PropRopeSolver.ropePull(0.001, 2, 5, false, 0.25) == 0, "No compressive force");
	}

	private static void checkAnchor() {
		var tag = new CompoundTag();
		var id = new UUID(23, 47);
		Vec3 pivot = new Vec3(0.25, -0.125, 0.625);
		PhysicsTags.writeAnchor(tag, id);
		tag.putLong("Chunk", -120L);
		tag.put("PivotContact", EntityGlueAnchor.saveVector(pivot));
		var glue = new EntityGlueAnchor(tag);
		check(glue.anchorId.equals(id) && glue.localContact.equals(pivot), "Anchor identity");
		check(glue.save().equals(tag), "Anchor tag round trip");
		check(glue.sample(pivot, 1).equals(pivot), "Anchor initial sample");
		check(glue.sample(Vec3.ZERO, 2).equals(pivot), "Previous anchor position");
		check(glue.sample(Vec3.ZERO, 2).equals(pivot), "Same tick anchor sample");
		check(glue.sample(Vec3.ZERO, 5).equals(Vec3.ZERO), "Stale anchor position");
	}

	private static void checkRest() {
		var pose = new Quaternionf();
		var rest = new PropRestState(Vec3.ZERO, pose, Vec3.ZERO, Vec3.ZERO, 100);
		for (long tick = 100; tick < 119; tick++) {
			check(!rest.ready(tick), "Sleeping too soon");
		}
		check(rest.ready(119) && !rest.continuous(121), "Sleep window");
		rest.markSleeping(Vec3.ZERO, pose, Vec3.ZERO, Vec3.ZERO);
		Vec3 moved = new Vec3(0.02, 0, 0);
		check(!rest.hasDrifted(Vec3.ZERO, pose, 1, Vec3.ZERO, Vec3.ZERO), "Stable support");
		check(rest.hasDrifted(Vec3.ZERO, pose, 1, moved, Vec3.ZERO), "Anchor moved");
		check(rest.hasDrifted(Vec3.ZERO, pose, 1, Vec3.ZERO, null), "Support removed");
		check(rest.hasDrifted(Vec3.ZERO, new Quaternionf().rotateY(0.2F), 1, Vec3.ZERO, Vec3.ZERO), "Rotation");
	}

	private static void checkBigRed() {
		var nodes = new ArrayList<Section>();
		for (int i = 0; i < 200; i++) {
			nodes.add(new Section(new Vec3(12000000 + i * 0.249, 0.1, -9000000 + i * 0.02)));
		}
		var packet = BigRedPhysics.encode(nodes);
		var points = BigRedPhysics.decode(packet);
		check(points.length == 200 && PhysicsTags.readByteArray(packet, "D").length == 598, "Big Red position payload");
		for (int i = 0; i < points.length; i++) {
			check(nodes.get(i).position(1).distanceTo(points[i]) < 0.004, "Accumulated Big Red quantization error");
		}
		var floor = Shapes.create(new AABB(-5, -1, -5, 5, 0, 5));
		var pillar = Shapes.create(new AABB(0, 0, 0, 1, 2, 1));
		BigRedPhysics.Terrain terrain = area -> List.of(floor, pillar);
		nodes.clear();
		for (int i = 0; i < 10; i++) {
			nodes.add(new Section(new Vec3(-0.3, 0.6, 1.45 - i * 0.25)));
		}
		for (int i = 0; i < 30; i++) {
			BigRedPhysics.advance(nodes, terrain, null);
		}
		check(BigRedPhysics.advance(nodes, terrain, null) < 1E-6, "Big Red cannot sleep");
		Vec3 start = nodes.get(0).position(1);
		nodes.get(0).impulse(new Vec3(0.1, 0.15, 0));
		BigRedPhysics.advance(nodes, terrain, null);
		check(nodes.get(0).position(1).y > start.y && nodes.get(0).position(1).x > start.x, "Pinned free end");
		for (int tick = 0; tick < 25; tick++) {
			BigRedPhysics.advance(nodes, terrain, new Vec3(0.85, 0.1, -0.2));
			for (var node : nodes) {
				Vec3 p = node.position(1);
				check(p.y > 0.09 && !pillar.bounds().inflate(0.09).contains(p), "Big Red crossed terrain");
			}
		}
		check(nodes.get(nodes.size() - 1).position(1).x > 0.5, "Big Red failed to slide around pillar");
		for (int i = 1; i < nodes.size(); i++) {
			check(Math.abs(nodes.get(i).position(1).distanceTo(nodes.get(i - 1).position(1)) - 0.25) < 0.03,
					"Stretched Big Red link " + i);
		}
	}

	private static void checkJoinedStrings() {
		Vec3 top = new Vec3(0.55, 3, 0);
		Vec3 axis = new Vec3(0.28, 0.96, 0);
		Vec3 joint = top.subtract(axis);
		Vec3 half = new Vec3(0.25, 0.5, 0.25);
		var upper = straight(new OrientedBox(top.subtract(axis.scale(0.5)), half,
				new Vec3(0.96, -0.28, 0), axis, new Vec3(0, 0, 1)), 0);
		var lower = straight(OrientedBox.fromAabb(new AABB(
				joint.add(-0.25, -1, -0.25), joint.add(0.25, 0, 0.25))), 0);
		var bottom = upper.parts().get(0);
		var start = lower.parts().get(5);
		check(bottom.center().subtract(bottom.axisY().scale(bottom.halfExtents().y)).distanceTo(joint) < 1E-6,
				"Upper string missed joint");
		check(start.center().add(start.axisY().scale(start.halfExtents().y)).distanceTo(joint) < 1E-6,
				"Lower string missed joint");
	}

	private static void checkSoftContacts() {
		var links = new StringContacts[18];
		for (int i = 0; i < links.length; i++) {
			links[i] = new StringContacts();
			if (i > 0) {
				links[i].follow(links[i - 1], false);
			}
		}
		check(links[0].ignores(links[5]) && links[0].ignores(links[17]), "Folded string collided with itself");
		check(!links[0].ignores(null) && !links[0].ignores(new StringContacts()), "Ignored independent contact");
		for (int i = 6; i < links.length; i++) {
			links[i].follow(links[i - 1], i == 6);
		}
		check(!links[0].ignores(links[17]) && links[6].ignores(links[17]), "Broken joint retained collision filter");

		var pose = new ChainBodyPhysics().pose(Vec3.ZERO, new Quaternionf(), 1);
		var top = pose.collisionBox(0, 0);
		var bottom = pose.collisionBox(5, 0);
		double r = ChainBodyPhysics.CONTACT_RADIUS;
		check(Math.abs(top.bounds().maxY - 1) < 1E-7 && Math.abs(bottom.bounds().minY) < 1E-7, "String end drift");
		var wall = OrientedBox.fromAabb(new AABB(0, 0, 0, 1, 1, 1));
		var corner = bottom.move(new Vec3(-0.12, 0, -0.12));
		check(StringContacts.separate(corner, r, wall, 0, Vec3.ZERO) == null, "Square corner snag");
		var hit = bottom.move(new Vec3(-0.1, 0, -0.1));
		Vec3 delta = StringContacts.separate(hit, r, wall, 0, Vec3.ZERO);
		check(delta != null && delta.x < 0 && delta.x == delta.z, "Rounded corner normal");
		check(StringContacts.separate(wall, 0, hit, r, Vec3.ZERO).add(delta).lengthSqr() < 1E-12, "Reversed contacts");
		check(StringContacts.separate(bottom, r, bottom.move(new Vec3(0.25, 0, 0)), r, Vec3.ZERO).x < 0,
				"Independent strings passed through each other");
		var fast = bottom.move(new Vec3(2, 0, 0.5));
		check(StringContacts.separate(fast, r, wall, 0, new Vec3(3, 0, 0)).x < -2, "String crossed wall");
	}

	private static void checkChainPhysics() {
		var box = OrientedBox.fromAabb(new AABB(-0.25, 0, -0.25, 0.25, 1, 0.25));
		var chain = straight(box, 2);
		check(chain.parts().size() == 6, "Wrong number of string sections");
		for (int i = 0; i < 6; i++) {
			var part = chain.parts().get(i);
			check(Math.abs(part.center().y - (i + 0.5) / 6) < 1E-8, "Section left its body");
			check(part.halfExtents().x == (i < 2 ? 0.02 : 0.25), "Wrong remaining string width");
		}
		check(EntityContactBoxes.clip(chain, new Vec3(-1, 0.1, 0.2), new Vec3(1, 0.1, 0.2)).isEmpty(),
				"Spent crackers still intercept interaction");
		check(EntityContactBoxes.clip(chain, new Vec3(-1, 0.8, 0.2), new Vec3(1, 0.8, 0.2)).isPresent(),
				"Missed an unspent cracker");
	}

	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
