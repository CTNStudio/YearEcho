package top.ctnstudio.yearecho.common.firework;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FireworkRocketItem;
import net.minecraft.world.item.ItemStack;
import top.ctnstudio.yearecho.api.firework.FireworkProgram;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;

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

	public static void save(Player player, BlockPos pos, int revision, String data) {
		var level = player.level();
		if (!player.isAlive() || !player.mayBuild() || player.isSpectator() || player.isUsingItem()
				|| player.distanceToSqr(pos.getCenter()) > 36 || !level.hasChunkAt(pos)
				|| !level.getBlockState(pos).is(YearEchoBlocks.FIREWORK_WORKBENCH.get())) return;
		ItemStack stack = player.getMainHandItem();
		int capacity = ShowItems.count(stack);
		if (capacity == 0 || revision != revision(stack)) return;
		var program = FireworkProgram.decode(data);
		if (program == null || program.shots().size() != capacity) return;
		ShowItems.apply(stack, program);
		player.getInventory().setChanged();
		player.containerMenu.broadcastChanges();
	}
}
