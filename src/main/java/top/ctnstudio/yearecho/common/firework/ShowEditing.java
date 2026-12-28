package top.ctnstudio.yearecho.common.firework;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;
import top.ctnstudio.yearecho.world.menu.WorkbenchMenu;

import java.util.Objects;

public class ShowEditing {
	public static int revision(ItemStack stack) {
		int result = Objects.hash(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.getCount(),
				ShowItems.progress(stack), ShowItems.data(stack));
		var fireworks = ShowItems.inherited(stack);
		if (fireworks == null) {
			return result;
		}
		result = 31 * result + fireworks.flightDuration();
		for (var star : fireworks.explosions()) {
			result = 31 * result + Objects.hash(star.shape().name(), star.colors(), star.fadeColors(), star.hasTrail(), star.hasTwinkle());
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
