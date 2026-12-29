package top.ctnstudio.yearecho.world.blockentity.festival;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.RecipeType;
import org.jetbrains.annotations.Nullable;
import top.ctnstudio.yearecho.common.recipe.HearthBatch;
import top.ctnstudio.yearecho.common.recipe.HearthRecipe;
import top.ctnstudio.yearecho.food.Dumplings;
import top.ctnstudio.yearecho.registry.HearthRecipes;
import top.ctnstudio.yearecho.registry.YearEchoItems;

record HearthCooking(String key, int ticks, int water, int batches, @Nullable HearthRecipe.Formula formula) {
	@Nullable
	static HearthCooking match(ServerLevel server, List<ItemStack> batch) {
		if (batch.isEmpty() || batch.size() > HearthBatch.LIMIT) return null;
		if (batch.stream().allMatch(stack -> stack.is(YearEchoItems.RAW_DUMPLING.get()))) {
			return new HearthCooking("dumplings", 600, HearthBatch.dumplingWater(batch.size()), batch.size(), null);
		}
		HearthRecipe recipe = find(server, batch, HearthRecipes.COMMON.get());
		if (recipe == null) {
			recipe = find(server, batch, HearthRecipes.LOCAL.get());
		}
		if (recipe == null) return null;
		HearthRecipe.Formula formula = recipe.formula();
		int batches = batch.size() / formula.size();
		return new HearthCooking(formula.toString(), formula.time(), formula.water() * batches, batches, formula);
	}

	@Nullable
	private static HearthRecipe find(ServerLevel server, List<ItemStack> batch, RecipeType<HearthRecipe> type) {
		return server.recipeAccess().recipeMap().byType(type).stream()
				.filter(entry -> entry.value().formula().accepts(batch))
				.min(Comparator.comparing(entry -> entry.id().identifier().toString()))
				.map(entry -> entry.value()).orElse(null);
	}

	List<ItemStack> finish(ServerLevel server, List<ItemStack> batch) {
		List<ItemStack> output = new ArrayList<ItemStack>();
		if (formula == null) {
			for (ItemStack raw : batch) {
				output.add(Dumplings.cook(raw, server));
			}
			return output;
		}
		for (int n = 0; n < batches; n++) {
			output.add(formula.output());
		}
		for (ItemStack item : batch) {
			ItemStackTemplate remainder = item.getItem().getCraftingRemainder();
			if (remainder != null) {
				output.add(remainder.create());
			}
		}
		return output;
	}
}
