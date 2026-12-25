package top.ctnstudio.yearecho.common.gameplay.festival;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import top.ctnstudio.yearecho.YearEcho;

import java.util.List;

/** 拆压岁钱和村民回礼共用的服务端抽取逻辑。 */
public class EnvelopeRewards {
	public static final ResourceKey<LootTable> LUCKY_MONEY = ResourceKey.create(Registries.LOOT_TABLE, YearEcho.id("items/lucky_money"));
	public static final ResourceKey<LootTable> VISIT = ResourceKey.create(Registries.LOOT_TABLE, YearEcho.id("gameplay/red_envelope_visit"));

	/** 每次读取当前数据包。无有效奖励时由调用方保留物品和拜年机会。 */
	public static List<ItemStack> roll(ServerPlayer player, ResourceKey<LootTable> key) {
		var level = player.serverLevel();
		var table = level.getServer().reloadableRegistries().getLootTable(key);
		var params = new LootParams.Builder(level)
				.withParameter(LootContextParams.ORIGIN, player.position())
				.withParameter(LootContextParams.THIS_ENTITY, player)
				.withLuck(player.getLuck())
				.create(LootContextParamSets.CHEST);
		var rewards = table.getRandomItems(params);
		rewards.removeIf(ItemStack::isEmpty);
		if (rewards.isEmpty()) {
			player.sendSystemMessage(Component.translatable("message.yearecho.envelope.empty"));
		}
		return rewards;
	}
}
