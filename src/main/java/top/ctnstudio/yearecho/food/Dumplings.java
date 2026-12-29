package top.ctnstudio.yearecho.food;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmokingRecipe;
import top.ctnstudio.yearecho.common.advancement.FestivalAchievements;
import top.ctnstudio.yearecho.registry.YearEchoItems;

public final class Dumplings {
	private Dumplings() {}

	public static ItemStack cook(ItemStack raw, ServerLevel level) {
		ItemStack result = new ItemStack(YearEchoItems.DUMPLING.get());
		UUID author = KitchenData.person(raw);
		if (author != null) {
			KitchenData.mark(result, author);
		}
		List<ItemStack> cooked = KitchenData.contents(raw).stream().limit(3).map(item -> cookFilling(item, level)).toList();
		KitchenData.pack(result, cooked);
		return result;
	}

	private static boolean edible(ItemStack item) {
		return item.has(DataComponents.FOOD);
	}

	private static ItemStack cookFilling(ItemStack item, ServerLevel level) {
		if (!edible(item)) return item;
		SingleRecipeInput input = new SingleRecipeInput(item);
		RecipeManager manager = level.recipeAccess();
		Optional<RecipeHolder<SmokingRecipe>> smoked = manager.getRecipeFor(RecipeType.SMOKING, input, level);
		if (smoked.isPresent()) return smoked.get().value().assemble(input);
		return manager.getRecipeFor(RecipeType.SMELTING, input, level)
				.map(recipe -> recipe.value().assemble(input)).orElse(item);
	}

	public static void eat(ServerPlayer player, ItemStack dumpling) {
		UUID author = KitchenData.person(dumpling);
		boolean lucky = false;
		for (ItemStack item : KitchenData.contents(dumpling).stream().limit(3).toList()) {
			if (item.is(YearEchoItems.COPPER_COIN.get())) {
				lucky = true;
			}
			if (edible(item)) {
				ItemStack rest = item.finishUsingItem(player.level(), player);
				if (!rest.isEmpty() && !player.getAbilities().instabuild) {
					player.getInventory().placeItemBackInInventory(rest);
				}
			} else {
				player.getInventory().placeItemBackInInventory(item);
			}
		}
		if (lucky && author != null && !author.equals(player.getUUID())) {
			FestivalAchievements.share(player.level(), 39, author, player.getUUID());
		}
	}
}
