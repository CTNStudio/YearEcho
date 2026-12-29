package top.ctnstudio.yearecho.common.gameplay.festival;

import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.registry.YearEchoCriteriaTriggers;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public final class FestivalProgress {
	public static final Identifier LABA_PREP = YearEcho.id("laba_prep");
	public static final Identifier KITCHEN_GOD_BLESSING = YearEcho.id("kitchen_god_blessing");

	/** 供旧档和测试只读查询，不能作为新版解锁前置条件。 */
	public static boolean hasCompleted(ServerPlayer player, Identifier id) {
		AdvancementHolder advancement = player.level().getServer().getAdvancements().get(id);
		return advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone();
	}

	/** 兼容旧点火入口，不再把点火与年兽主线绑定。 */
	public static void ignited(ServerPlayer player) {
		// 旧事件没有提供实际爆炸结果，不能用来判定新版开门红。
	}

	/** 兼容旧档的延迟爆响事件，不再写入永久的绿色过年标识。 */
	public static void burst(ServerPlayer player) {
		// 历史事件没有来源凭据，不转入新版进度。
	}

	/** 保留外部数据包使用的旧触发器。内置留档条目不再监听这些事件。 */
	public static void trigger(ServerPlayer player, String event) {
		if (player == null) return;
		if (KITCHEN_GOD_BLESSING.getPath().equals(event)) {
			YearEchoCriteriaTriggers.KITCHEN_GOD_OFFERING.get().trigger(player);
			return;
		}
		YearEchoCriteriaTriggers.festival(event).trigger(player);
	}

	/** 旧仙女棒调用方保留此签名，不再检查主线条件。 */
	public static void checkGreenNewYear(ServerPlayer player) {
		// 新版没有绿色过年总成就。
	}

	/** 兼容旧手册载荷页码，固定返回历史首页，不读取玩家进度。 */
	public static String guidePage(ServerPlayer player) {
		return "prepare";
	}
}
