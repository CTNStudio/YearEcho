package top.ctnstudio.yearecho.common.firework;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FireworkRocketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;
import top.ctnstudio.yearecho.world.menu.WorkbenchMenu;

import java.util.Arrays;
import java.util.Objects;

public final class ShowEditing {
	public static int revision(ItemStack stack) {
		int result = Objects.hash(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.getCount(),
				ShowItems.progress(stack), ShowItems.data(stack));
		var fireworks = ShowItems.inherited(stack);
		if (fireworks == null) {
			return result;
		}

		result = 31 * result + fireworks.flightDuration();
		for (var star : fireworks.explosions()) {
			result = 31 * result + Objects.hash(FireworkRocketItem.Shape.getShape(star).name(),
					Arrays.hashCode(star.getIntArray("Colors")), Arrays.hashCode(star.getIntArray("FadeColors")),
					star.getBoolean("Trail"), star.getBoolean("Flicker"));
		}
		return result;
	}

	public static void save(Player player, ShowPayload request) {
		if (player instanceof ServerPlayer sender && player.containerMenu instanceof WorkbenchMenu menu
				&& menu.containerId == request.menuId()) {
			menu.claim(sender, request.revision(), request.data(), request.quick());
		}
	}
 }
