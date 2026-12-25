package top.ctnstudio.yearecho.api.physics;

import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import org.joml.Quaternionf;
import net.minecraft.nbt.CompoundTag;

public class PhysicsTags {
	public static double readDouble(CompoundTag tag, String key) {
		return tag.getDoubleOr(key, 0);
	}

	public static void writeDouble(CompoundTag tag, String key, double value) {
		tag.putDouble(key, value);
	}

	public static byte[] readByteArray(CompoundTag tag, String key) {
		return tag.getByteArray(key).orElseThrow();
	}

	public static void writeByteArray(CompoundTag tag, String key, byte[] value) {
		tag.putByteArray(key, value);
	}

	public static UUID anchorId(CompoundTag tag) {
		return tag.read("Anchor", UUIDUtil.CODEC).orElseThrow();
	}

	public static long anchorChunk(CompoundTag tag) {
		return tag.getLongOr("Chunk", 0L);
	}

	public static CompoundTag contact(CompoundTag tag) {
		return tag.getCompoundOrEmpty("PivotContact");
	}

	public static void writeAnchor(CompoundTag tag, UUID anchor) {
		tag.store("Anchor", UUIDUtil.CODEC, anchor);
	}

	public static Quaternionf readRotation(CompoundTag pose) {
		if (!pose.contains("W")) {
			return new Quaternionf();
		}
		return new Quaternionf(pose.getFloatOr("X", 0.0F), pose.getFloatOr("Y", 0.0F), pose.getFloatOr("Z", 0.0F), pose.getFloatOr("W", 0.0F));
	}
}
