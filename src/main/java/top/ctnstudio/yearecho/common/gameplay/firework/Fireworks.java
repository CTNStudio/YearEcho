package top.ctnstudio.yearecho.common.gameplay.firework;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.FireworkRocketItem;

import java.util.List;
import java.util.Optional;

public record Fireworks(int flightDuration, List<CompoundTag> explosions) {
	public static final Codec<Fireworks> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			// 旧存档缺省为一级。原版按键是否存在读取时长，写入时必须保留一级。
			Codec.BYTE.optionalFieldOf("Flight").xmap(value -> value.orElse((byte) 1), Optional::of)
					.forGetter(value -> (byte) value.flightDuration()),
			CompoundTag.CODEC.listOf().optionalFieldOf("Explosions", List.of()).forGetter(Fireworks::explosions)
	).apply(instance, (flight, effects) -> new Fireworks(Byte.toUnsignedInt(flight), effects)));

	public Fireworks {
		explosions = explosions.stream().map(CompoundTag::copy).toList();
	}

	public static CompoundTag effect(FireworkRocketItem.Shape shape,
			IntList colors, IntList fadeColors, boolean trail, boolean flicker) {
		CompoundTag effect = new CompoundTag();
		effect.putByte("Type", (byte) shape.getId());
		effect.putIntArray("Colors", colors.toIntArray());
		effect.putIntArray("FadeColors", fadeColors.toIntArray());
		effect.putBoolean("Trail", trail);
		effect.putBoolean("Flicker", flicker);
		return effect;
	}

	public static CompoundTag effectTag(List<CompoundTag> effects) {
		CompoundTag result = new CompoundTag();
		ListTag list = new ListTag();
		list.addAll(effects);
		result.put("Explosions", list);
		return result;
	}
}
