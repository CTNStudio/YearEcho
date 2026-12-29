package top.ctnstudio.yearecho.world.entity.firework;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import top.ctnstudio.yearecho.common.advancement.FestivalAchievements;

public final class WorkbenchCredit {
	public static String read(ItemStack stack, String key) {
		return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr(key, "");
	}

	public static void write(ItemStack stack, String key, String value) {
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(key, value));
	}

	public static void award(ServerPlayer player, ItemStack stack) {
		if (read(stack, "ShowEdited").equals("1")) {
			FestivalAchievements.award(player, 24);
		}
		if (read(stack, "ShowArtist").equals(player.getUUID().toString())) {
			FestivalAchievements.award(player, 25);
		}
	}
}
