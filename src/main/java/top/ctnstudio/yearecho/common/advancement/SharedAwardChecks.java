package top.ctnstudio.yearecho.common.advancement;

import net.minecraft.nbt.CompoundTag;

import java.util.UUID;

/** 在独立 NBT 内验证离线奖励迁移，不触碰世界的待领队列。 */
public class SharedAwardChecks {
	/** 两名玩家之间插入坏键，验证旧位不挤占后续编号及两次存读。 */
	public static void verify() {
		String first = UUID.randomUUID().toString();
		String second = UUID.randomUUID().toString();
		CompoundTag source = new CompoundTag();
		source.putLong(first, (1L << 29) | (1L << 30) | (1L << 31));
		source.putLong(second, (1L << 39) | (1L << 40) | (1L << 41));
		CompoundTag damaged = source.copy();
		damaged.putLong("not-a-uuid", 1L << 35);
		damaged.putLong("1-2-3-4-5", 1L << 39);
		CompoundTag saved = SharedAwards.load(damaged).snapshot();
		if (!source.equals(saved) || !source.equals(SharedAwards.load(saved).snapshot())) {
			throw new AssertionError("Invalid player key changed valid pending rewards");
		}
		if (FestivalCatalogue.ENTRIES.stream().anyMatch(entry -> entry.number() == 30)
				|| !FestivalCatalogue.entry(29).id().equals("three_sticks")
				|| !FestivalCatalogue.entry(31).id().equals("painting")
				|| !FestivalCatalogue.entry(39).id().equals("coin")
				|| !FestivalCatalogue.entry(40).id().equals("bowl")
				|| !FestivalCatalogue.entry(41).id().equals("gift")) {
			throw new AssertionError("Persistent achievement numbers shifted");
		}
	}
}
