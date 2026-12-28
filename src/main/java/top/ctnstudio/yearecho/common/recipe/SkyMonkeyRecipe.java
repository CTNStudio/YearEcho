package top.ctnstudio.yearecho.common.recipe;

import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import org.jetbrains.annotations.NotNull;
import top.ctnstudio.yearecho.api.firework.FireworkProgram;
import top.ctnstudio.yearecho.common.firework.ShowItems;
import top.ctnstudio.yearecho.common.gameplay.firework.Fireworks;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.registry.YearEchoRecipeSerializers;

/** 一根木棍与一枚火箭无序合成四个窜天猴，仅继承烟花数据。 */
public class SkyMonkeyRecipe extends ShapelessRecipe {
	public SkyMonkeyRecipe(ResourceLocation id, CraftingBookCategory category) {
		super(id, "", category, new ItemStack(YearEchoItems.SKY_MONKEY.get(), 4),
				NonNullList.of(Ingredient.EMPTY, Ingredient.of(Items.STICK), Ingredient.of(Items.FIREWORK_ROCKET)));
	}

	@Override
	public @NotNull ItemStack assemble(CraftingContainer input, @NotNull RegistryAccess registries) {
		for (int slot = 0; slot < input.getContainerSize(); slot++) {
			ItemStack rocket = input.getItem(slot);
			if (rocket.is(Items.FIREWORK_ROCKET)) return inherit(rocket);
		}
		return ItemStack.EMPTY;
	}

	private static ItemStack inherit(ItemStack rocket) {
		ItemStack result = new ItemStack(YearEchoItems.SKY_MONKEY.get(), 4);
		CompoundTag original = rocket.getTagElement("Fireworks");
		CompoundTag fireworks = original == null ? new CompoundTag() : original.copy();
		if (fireworks.getList("Explosions", 10).isEmpty()) {
			Fireworks festival = ShowItems.effects(FireworkProgram.Shot.festival());
			fireworks.merge(Fireworks.effectTag(festival.explosions()));
		}
		result.addTagElement("Fireworks", fireworks);
		String data = ShowItems.data(rocket);
		FireworkProgram program = FireworkProgram.decode(data);
		if (program != null && program.shots().size() == 1) {
			ShowItems.write(result, data);
		}
		return result;
	}

	@Override
	public @NotNull RecipeSerializer<?> getSerializer() {
		return YearEchoRecipeSerializers.SKY_MONKEY.get();
	}
}
