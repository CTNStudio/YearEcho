package top.ctnstudio.yearecho.common.gameplay.festival;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import top.ctnstudio.yearecho.YearEcho;

import java.util.List;

/** 拆压岁钱和村民回礼共用的服务端抽取逻辑。 */
public class EnvelopeRewards {
	public static final ResourceLocation LUCKY_MONEY = YearEcho.id("items/lucky_money");
	public static final ResourceLocation VISIT = YearEcho.id("gameplay/red_envelope_visit");

	/** 每次读取当前数据包。无有效奖励时由调用方保留物品和拜年机会。 */
	public static List<ItemStack> roll(ServerPlayer player, ResourceLocation key) {
		var level = player.serverLevel();
		var table = level.getServer().getLootData().getLootTable(key);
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
