package top.ctnstudio.yearecho.common.recipe;

import java.util.ArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import top.ctnstudio.yearecho.api.firework.FireworkProgram;
import top.ctnstudio.yearecho.common.firework.ShowItems;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.registry.YearEchoRecipeSerializers;

public final class LongTubeRecipe extends CustomRecipe {
	private static ItemStack result(CraftingInput input) {
		if (input.width() != 3 || input.height() < 2) return ItemStack.EMPTY;
		int start = input.getItem(0).isEmpty() ? 3 : 0;
		if (start + 6 > input.size()) return ItemStack.EMPTY;
		for (int i = 0; i < input.size(); i++) {
			if ((i < start || i >= start + 6) && !input.getItem(i).isEmpty()) return ItemStack.EMPTY;
		}
		var shots = new ArrayList<FireworkProgram.Shot>();
		for (int i = start; i < start + 3; i++) {
			var rocket = input.getItem(i);
			if (!rocket.is(Items.FIREWORK_ROCKET) || !input.getItem(i + 3).is(YearEchoItems.RED_PAPER.get())) {
				return ItemStack.EMPTY;
			}
			var payload = ShowItems.inherited(rocket);
			if (payload != null && payload.explosions().size() > 256) return ItemStack.EMPTY;
			shots.add(ShowItems.tubeShot(rocket));
		}
		shots.addAll(new ArrayList<>(shots));
		var program = new FireworkProgram(16, 20, shots);
		if (program.encode().length() > FireworkProgram.MAX_LENGTH) return ItemStack.EMPTY;
		var tube = new ItemStack(YearEchoItems.FIREWORK_TUBE_LONG.get());
		ShowItems.write(tube, program.encode());
		return tube;
	}

	@Override
	public boolean matches(@NotNull CraftingInput input, @NotNull Level level) {
		return !result(input).isEmpty();
	}

	@Override
	public @NotNull ItemStack assemble(@NotNull CraftingInput input) {
		return result(input);
	}

	@Override
	public @NotNull RecipeSerializer<? extends CustomRecipe> getSerializer() {
		return YearEchoRecipeSerializers.LONG_TUBE.get();
	}
}
