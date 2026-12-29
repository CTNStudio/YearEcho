package top.ctnstudio.yearecho.common.gameplay.festival;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import top.ctnstudio.yearecho.world.item.festival.LanternRiddleItem;
import top.ctnstudio.yearecho.world.item.festival.RedEnvelopeItem;

/** 创造槽包只有目标与客户端副本，不包含可验证的原槽或服务端操作。 */
public final class PrivateItems {
	private PrivateItems() {}

	/** 识别当前值和嵌套物品中的隐藏内容、封口占位及旧格式记录。 */
	public static boolean protectedStack(ServerPlayer player, ItemStack stack) {
		if (stack.isEmpty()) return false;
		if (RedEnvelopeItem.sealed(stack) || LanternRiddleItem.written(stack)) return true;
		if (stack.getComponentsPatch().isEmpty()) return false;
		return ItemStack.OPTIONAL_CODEC.encodeStart(player.registryAccess().createSerializationContext(NbtOps.INSTANCE), stack)
				.result().map(PrivateItems::contains).orElse(true);
	}

	/** 检查已序列化的容器副本及其嵌套数据是否带私密标记。 */
	public static boolean contains(Tag value) {
		if (value instanceof CompoundTag data) {
			for (String key : data.keySet()) {
				if (privateKey(key) || contains(data.get(key))) return true;
			}
		}
		if (value instanceof ListTag list) {
			for (Tag entry : list) {
				if (contains(entry)) return true;
			}
		}
		return false;
	}

	private static boolean privateKey(String key) {
		return switch (key) {
			case "yearecho:envelope_gifts", "yearecho:private_paper", "yearecho:dumpling_contents", "yearecho:dumpling_maker",
					"yearecho:fillings", "yearecho:mixed_dumplings", "yearecho:seal", "yearecho:diner",
					"yearecho_gift", "yearecho_sender", "yearecho_wish", "yearecho_signature",
					"yearecho_riddle", "yearecho_riddle_paper" -> true;
			default -> false;
		};
	}
}
