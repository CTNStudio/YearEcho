package top.ctnstudio.yearecho.common.advancement;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.registry.YearEchoItems;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Predicate;

/** 新版成就只接收服务端已经验证的动作，旧版进度、客户端载荷均不作为凭据。 */
public class FestivalAchievements {
	private static final Map<ServerLevel, Map<UUID, AchievementWindows>> WINDOWS = new WeakHashMap<>();

	/** 登录时补发离线共享，并把模组的普通合成配方交给原版配方书。 */
	public static void login(ServerPlayer player) {
		ServerLevel level = player.level();
		SharedAwards.get(level).claim(player);
		player.awardRecipes(level.getServer().getRecipeManager().getRecipes().stream()
				.filter(recipe -> recipe.id().identifier().getNamespace().equals(YearEcho.MOD_ID))
				.filter(recipe -> !recipe.id().identifier().getPath().equals("festival_guide"))
				.filter(recipe -> recipe.value().getType() == RecipeType.CRAFTING && !recipe.value().isSpecial()).toList());
	}

	/** 直接授予单项，不检查任何旧记录或分组页。原版对已完成的判定项自动去重。 */
	public static void award(@Nullable ServerPlayer player, int number) {
		if (player == null) return;
		AdvancementHolder advancement = player.level().getServer().getAdvancements()
				.get(YearEcho.id(FestivalCatalogue.entry(number).path()));
		if (advancement != null) {
			player.getAdvancements().award(advancement, FestivalCatalogue.CRITERION);
		}
	}

	/** 鱼和门神允许单人完成。铜钱饺子与同碗分食必须是不同的两名玩家。 */
	public static void share(ServerLevel level, int number, @Nullable UUID first, @Nullable UUID second) {
		if ((number == 39 || number == 40) && (first == null || second == null || first.equals(second))) return;
		if (number != 19 && number != 35 && number != 39 && number != 40) return;
		if (first != null) {
			SharedAwards.deliver(level, first, number);
		}
		if (second != null && !second.equals(first)) {
			SharedAwards.deliver(level, second, number);
		}
	}

	/** 只由手投摔炮直接命中生物时调用，距离取出手时到命中时的水平投影。 */
	public static void snapHit(@Nullable ServerPlayer player, Vec3 origin, LivingEntity target) {
		if (player != null && player.level() == target.level() && origin.subtract(target.position()).horizontalDistanceSqr() >= 256) {
			award(player, 4);
		}
	}

	/** 每枚二踢脚只在空中第二响时上报其实体标识。 */
	public static void secondBurst(@Nullable ServerPlayer player, UUID projectile) {
		if (player != null && windows(player).secondBurst(projectile, player.level().getGameTime())) {
			award(player, 6);
		}
	}

	/** 同一火源完成一整挂，单挂的多次爆响不重复计数。 */
	public static void relay(@Nullable ServerPlayer player, UUID ignition, UUID stringId) {
		if (player != null && windows(player).chain(8, ignition, stringId, 3)) {
			award(player, 8);
		}
	}

	/** 支路已点响末端鞭炮，按独立支路而非爆响次数累计。 */
	public static void branch(@Nullable ServerPlayer player, UUID ignition, UUID branchId) {
		if (player != null && windows(player).chain(10, ignition, branchId, 4)) {
			award(player, 10);
		}
	}

	/** 长筒成功发射后、消耗手持物之前调用，两次发射时均须双持。 */
	public static void tubeShot(@Nullable ServerPlayer player, InteractionHand hand) {
		if (player == null || !player.getMainHandItem().is(YearEchoItems.FIREWORK_TUBE_LONG.get())
				|| !player.getOffhandItem().is(YearEchoItems.FIREWORK_TUBE_LONG.get())) return;
		if (windows(player).tubeShot(hand == InteractionHand.MAIN_HAND, player.level().getGameTime())) {
			award(player, 22);
		}
	}

	/** 只在红石成功点火时调用，相同信号、相同世界刻和不同架位须同时满足。 */
	public static void rack(@Nullable ServerPlayer player, UUID signal, BlockPos rack) {
		if (player != null && windows(player).rack(signal, rack.asLong(), player.level().getGameTime())) {
			award(player, 23);
		}
	}

	/** 传入亲手点燃者及该挂的稳定标识，末响使本挂仍有效的纸屑具备清扫资格。 */
	public static void paper(ServerLevel level, @Nullable UUID player, UUID stringId, Vec3 origin, boolean last) {
		if (player != null) {
			StringScraps.burst(level, player, stringId, origin, last);
		}
	}

	/** 仅从服务端本刻真实扫把刷毛范围调用，预览、簸箕和铲子不触发。 */
	public static void sweep(ServerPlayer player, Predicate<Vec3> touched) {
		if (StringScraps.sweep(player.level(), player.getUUID(), touched)) {
			award(player, 30);
		}
	}

	private static AchievementWindows windows(ServerPlayer player) {
		return WINDOWS.computeIfAbsent(player.level(), ignored -> new HashMap<>())
				.computeIfAbsent(player.getUUID(), ignored -> new AchievementWindows());
	}
}
