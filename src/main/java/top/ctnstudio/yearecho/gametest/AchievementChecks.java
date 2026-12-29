package top.ctnstudio.yearecho.gametest;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.common.advancement.FestivalAchievements;
import top.ctnstudio.yearecho.common.advancement.FestivalCatalogue;
import top.ctnstudio.yearecho.common.advancement.SharedAwardChecks;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** 只使用新建的服务端 GameTest 玩家。调用前需加载新版数据包。 */
public class AchievementChecks {
	/** 验证旧档隔离、六组 40 项、末项独立解锁与同源计数，不修改开发存档。 */
	public static void run(ServerPlayer player) {
		require(FestivalCatalogue.GROUPS.size() == 6 && FestivalCatalogue.ENTRIES.size() == 40, "catalogue size");
		SharedAwardChecks.verify();
		Set<String> seen = new HashSet<>();
		for (FestivalCatalogue.Group group : FestivalCatalogue.GROUPS) {
			require(find(player, group.path()).value().display().isPresent(), group.path());
		}
		for (FestivalCatalogue.Entry entry : FestivalCatalogue.ENTRIES) {
			require(seen.add(entry.path()) && FestivalCatalogue.entry(entry.number()) == entry, entry.path());
			AdvancementHolder advancement = find(player, entry.path());
			require(advancement.value().display().isPresent() && advancement.value().criteria().keySet()
					.equals(Set.of(FestivalCatalogue.CRITERION)), entry.path());
			require(!done(player, entry.number()), "expected fresh test player: " + entry.path());
		}

		AdvancementHolder old = find(player, "wan_hu_firework");
		require(old.value().display().isEmpty() && find(player, "root").value().display().isEmpty(), "visible legacy tree");
		require(player.getAdvancements().award(old, "wan_hu_firework"), "legacy criterion not preserved");
		try {
			require(!done(player, 26), "inherited legacy record");
			FestivalAchievements.award(player, 41);
			FestivalAchievements.award(player, 41);
			require(done(player, 41) && !done(player, 1), "last entry requires first entry");
			checkSources(player);
			checkSharing(player);
		} finally {
			player.getAdvancements().revoke(old, "wan_hu_firework");
			for (FestivalCatalogue.Entry entry : FestivalCatalogue.ENTRIES) {
				player.getAdvancements().revoke(find(player, entry.path()), FestivalCatalogue.CRITERION);
			}
		}
	}

	private static void checkSources(ServerPlayer player) {
		UUID source = UUID.randomUUID();
		UUID other = UUID.randomUUID();
		UUID first = UUID.randomUUID();
		UUID second = UUID.randomUUID();
		UUID third = UUID.randomUUID();
		FestivalAchievements.secondBurst(player, first);
		FestivalAchievements.secondBurst(player, first);
		FestivalAchievements.secondBurst(player, second);
		require(!done(player, 6), "duplicate second burst");
		FestivalAchievements.secondBurst(player, third);
		require(done(player, 6), "three independent bursts");
		FestivalAchievements.rack(player, source, BlockPos.ZERO);
		FestivalAchievements.rack(player, source, BlockPos.ZERO);
		FestivalAchievements.rack(player, other, BlockPos.ZERO.east());
		FestivalAchievements.rack(player, source, BlockPos.ZERO.west());
		require(!done(player, 23), "duplicate rack or multiple signals");
		FestivalAchievements.rack(player, source, BlockPos.ZERO.east());
		require(done(player, 23), "three simultaneous racks");
	}

	private static void checkSharing(ServerPlayer player) {
		UUID same = player.getUUID();
		FestivalAchievements.share(player.level(), 39, same, same);
		FestivalAchievements.share(player.level(), 40, same, null);
		require(!done(player, 39) && !done(player, 40), "one player counted as two");
	}

	private static AdvancementHolder find(ServerPlayer player, String path) {
		AdvancementHolder advancement = player.level().getServer().getAdvancements().get(YearEcho.id(path));
		if (advancement == null) throw new AssertionError("Missing advancement " + path);
		return advancement;
	}

	private static boolean done(ServerPlayer player, int number) {
		return player.getAdvancements().getOrStartProgress(find(player, FestivalCatalogue.entry(number).path())).isDone();
	}

	private static void require(boolean ok, String message) {
		if (!ok) throw new AssertionError(message);
	}
}
