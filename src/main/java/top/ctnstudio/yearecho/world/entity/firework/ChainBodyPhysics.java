package top.ctnstudio.yearecho.world.entity.firework;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import top.ctnstudio.yearecho.api.physics.PhysicsTags;
import top.ctnstudio.yearecho.common.collision.OrientedBox;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;

import static top.ctnstudio.yearecho.world.entity.firework.FirecrackerChainEntity.SECTIONS;

/** 从绳头向下编号，第一节的刚体姿态由实体同步，其余五节相对于第一节旋转。 */
public class ChainBodyPhysics {
	public static final double HALF_LENGTH = 0.5 / SECTIONS;
	public static final double CONTACT_RADIUS = 2.5 / 16.0;
	public static final int TAIL = SECTIONS - 1;
	private static final int PACKED_SIZE = TAIL * 8;
	private final Quaternionf[] rotation = new Quaternionf[SECTIONS];
	private final Quaternionf[] previous = new Quaternionf[SECTIONS];
	private final Vec3[] relativeVelocity = new Vec3[SECTIONS];
	private final Vec3[] spin = new Vec3[SECTIONS];
	private CompoundTag received;

	public ChainBodyPhysics() {
		for (int i = 0; i < SECTIONS; i++) {
			rotation[i] = new Quaternionf();
			previous[i] = new Quaternionf();
		}
		rest();
	}

	public void rest() {
		Arrays.fill(relativeVelocity, Vec3.ZERO);
		Arrays.fill(spin, Vec3.ZERO);
	}

	public Vec3 velocity(int index, Vec3 base) {
		return base.add(relativeVelocity[index]);
	}

	public Vec3 spin(int index) {
		return spin[index];
	}

	public void setMotion(int index, Quaternionf head, Quaternionf orientation, Vec3 velocity, Vec3 angular) {
		rotation[index].set(head).conjugate().mul(orientation).normalize();
		relativeVelocity[index] = velocity;
		spin[index] = angular;
	}

	public void impulse(int index, Vec3 delta) {
		relativeVelocity[index] = relativeVelocity[index].add(delta);
	}

	public CompoundTag encode() {
		var tag = new CompoundTag();
		var data = ByteBuffer.allocate(PACKED_SIZE);
		for (int i = 1; i < SECTIONS; i++) {
			Quaternionf q = rotation[i];
			float scale = q.w < 0 ? -32767 : 32767;
			data.putShort((short) Math.round(q.x * scale)).putShort((short) Math.round(q.y * scale));
			data.putShort((short) Math.round(q.z * scale)).putShort((short) Math.round(q.w * scale));
		}
		PhysicsTags.writeByteArray(tag, "StringJoints", data.array());
		return tag;
	}

	public void receive(CompoundTag tag) {
		for (int i = 1; i < SECTIONS; i++) {
			previous[i].set(rotation[i]);
		}
		if (tag == received || !tag.contains("StringJoints")) return;

		byte[] bytes = PhysicsTags.readByteArray(tag, "StringJoints");
		if (bytes.length != PACKED_SIZE) return;

		var data = ByteBuffer.wrap(bytes);
		for (int i = 1; i < SECTIONS; i++) {
			Quaternionf q = rotation[i].set(data.getShort(), data.getShort(), data.getShort(), data.getShort());
			if (q.lengthSquared() > 0) {
				q.normalize();
			} else {
				q.identity();
			}
			if (received == null) {
				previous[i].set(q);
			}
		}
		received = tag;
	}

	public Pose pose(Vec3 origin, Quaternionf head, float partial) {
		return new Pose(origin, head, partial);
	}

	private static Vec3 rotate(Quaternionf angle, double x, double y, double z) {
		return new Vec3(angle.transform(new Vector3f((float) x, (float) y, (float) z)));
	}

	public class Pose {
		private final Quaternionf[] angles = new Quaternionf[SECTIONS];
		private final Vec3[] ends = new Vec3[SECTIONS + 1];

		private Pose(Vec3 origin, Quaternionf head, float partial) {
			ends[0] = origin.add(0, 0.5, 0).add(rotate(head, 0, 0.5, 0));
			for (int i = 0; i < SECTIONS; i++) {
				Quaternionf relative = partial == 1 ? rotation[i] : previous[i].slerp(rotation[i], partial, new Quaternionf());
				angles[i] = new Quaternionf(head).mul(relative).normalize();
				ends[i + 1] = ends[i].add(rotate(angles[i], 0, -1, 0).scale(2 * HALF_LENGTH));
			}
		}

		public Quaternionf angle(int index) {
			return angles[index];
		}

		public Vec3 end(int index) {
			return ends[index];
		}

		public Vec3 locator(int index, Vec3 local) {
			return ends[index].add(rotate(angles[index], local.x, local.y - 1 + index * 2 * HALF_LENGTH, local.z));
		}

		public OrientedBox box(int index, int spent) {
			Quaternionf q = angles[index];
			double radius = TAIL - index < spent ? 0.02 : 0.25;
			return new OrientedBox(ends[index].lerp(ends[index + 1], 0.5), new Vec3(radius, HALF_LENGTH, radius),
					rotate(q, 1, 0, 0), rotate(q, 0, 1, 0), rotate(q, 0, 0, 1));
		}

		// 点选保留炮身的完整宽度。首尾的接触球向内收，直挂仍恰好占一格。
		public OrientedBox collisionBox(int index, int spent) {
			if (TAIL - index < spent) return box(index, spent);

			double inset = CONTACT_RADIUS - HALF_LENGTH;
			double shift = index == 0 ? -inset : index == TAIL ? inset : 0;
			Vec3 center = ends[index].lerp(ends[index + 1], 0.5).add(rotate(angles[index], 0, shift, 0));
			return OrientedBox.fromAabb(new AABB(center, center).inflate(CONTACT_RADIUS));
		}

		public boolean within(Vec3 point, double radiusSqr, int spent) {
			for (int i = 0; i < SECTIONS; i++) {
				var part = box(i, spent);
				Vec3 delta = point.subtract(part.center());
				double x = Math.max(0, Math.abs(delta.dot(part.axisX())) - part.halfExtents().x);
				double y = Math.max(0, Math.abs(delta.dot(part.axisY())) - part.halfExtents().y);
				double z = Math.max(0, Math.abs(delta.dot(part.axisZ())) - part.halfExtents().z);
				if (x * x + y * y + z * z <= radiusSqr) return true;
			}
			return false;
		}

		public OrientedBox sections(OrientedBox body, int spent) {
			var parts = new ArrayList<OrientedBox>(SECTIONS);
			for (int i = TAIL; i >= 0; i--) {
				parts.add(box(i, spent));
			}
			return body.withSectionBounds(parts);
		}
	}
}
