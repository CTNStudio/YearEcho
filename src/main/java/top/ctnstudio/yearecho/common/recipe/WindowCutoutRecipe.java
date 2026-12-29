package top.ctnstudio.yearecho.common.recipe;

import top.ctnstudio.yearecho.world.block.decoration.WindowCutout;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.registry.YearEchoRecipeSerializers;

public final class WindowCutoutRecipe extends CustomRecipe {
	@Override
	public boolean matches(CraftingInput input, Level level) {
		boolean paper = false;
		boolean shears = false;
		for (int slot = 0; slot < input.size(); slot++) {
			ItemStack stack = input.getItem(slot);
			if (stack.isEmpty()) continue;
			if (!paper && stack.is(YearEchoItems.RED_PAPER.get())) {
				paper = true;
				continue;
			}
			if (!shears && stack.is(Items.SHEARS) && stack.getDamageValue() < stack.getMaxDamage()) {
				shears = true;
			} else {
				return false;
			}
		}
		return paper && shears;
	}

	@Override
	public ItemStack assemble(CraftingInput input) {
		ItemStack result = new ItemStack(YearEchoItems.PAPER_CUT.get());
		WindowCutout.Placement.prepare(result);
		return result;
	}

	@Override
	public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
		// 只在取走产物时由原版配方槽应用余物，预览和容量不足都不改原剪刀。
		NonNullList<ItemStack> remaining = NonNullList.withSize(input.size(), ItemStack.EMPTY);
		for (int slot = 0; slot < remaining.size(); slot++) {
			ItemStack tool = input.getItem(slot);
			if (!tool.is(Items.SHEARS)) continue;
			int damage = tool.getDamageValue() + 1;
			if (damage < tool.getMaxDamage()) {
				ItemStack worn = tool.copyWithCount(1);
				worn.setDamageValue(damage);
				remaining.set(slot, worn);
			}
			break;
		}
		return remaining;
	}

	@Override
	public RecipeSerializer<? extends CustomRecipe> getSerializer() {
		return YearEchoRecipeSerializers.PAPER_CUT.get();
	}
}
