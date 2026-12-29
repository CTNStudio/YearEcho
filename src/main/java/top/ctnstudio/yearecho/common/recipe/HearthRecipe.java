package top.ctnstudio.yearecho.common.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.registry.HearthRecipes;

public record HearthRecipe(boolean common, Formula formula) implements Recipe<RecipeInput> {
	@Override
	public boolean matches(RecipeInput input, Level level) {
		var items = new ArrayList<ItemStack>();
		for (int i = 0; i < input.size(); i++) {
			if (!input.getItem(i).isEmpty()) {
				items.add(input.getItem(i));
			}
		}
		return formula.accepts(items);
	}

	@Override
	public ItemStack assemble(RecipeInput input) {
		return formula.output();
	}

	@Override
	public boolean isSpecial() {
		return true;
	}

	@Override
	public RecipeType<HearthRecipe> getType() {
		return (common ? HearthRecipes.COMMON : HearthRecipes.LOCAL).get();
	}

	@Override
	public RecipeSerializer<HearthRecipe> getSerializer() {
		return (common ? HearthRecipes.COMMON_SERIALIZER : HearthRecipes.LOCAL_SERIALIZER).get();
	}

	@Override
	public PlacementInfo placementInfo() {
		return PlacementInfo.NOT_PLACEABLE;
	}

	@Override
	public RecipeBookCategory recipeBookCategory() {
		return RecipeBookCategories.FURNACE_FOOD;
	}

	@Override
	public boolean showNotification() {
		return false;
	}

	@Override
	public String group() {
		return "";
	}

	public static RecipeSerializer<HearthRecipe> serializer(boolean common) {
		MapCodec<HearthRecipe> fields = Formula.CODEC.xmap(value -> new HearthRecipe(common, value),
				HearthRecipe::formula);
		StreamCodec<RegistryFriendlyByteBuf, HearthRecipe> network = ByteBufCodecs.fromCodecWithRegistries(fields.codec());
		return new RecipeSerializer<>(fields, network);
	}

	public record Formula(List<String> ingredients, Optional<String> container, String result, int count, int time, int water) {
		private static final MapCodec<Formula> CODEC = RecordCodecBuilder.<Formula>mapCodec(builder -> builder.group(
				Codec.STRING.listOf().fieldOf("ingredients").forGetter(Formula::ingredients),
				Codec.STRING.optionalFieldOf("container").forGetter(Formula::container),
				Codec.STRING.fieldOf("result").forGetter(Formula::result),
				Codec.intRange(1, 99).optionalFieldOf("count", 1).forGetter(Formula::count),
				Codec.intRange(1, 72000).fieldOf("time").forGetter(Formula::time),
				Codec.intRange(0, HearthBatch.TANK).optionalFieldOf("water", 100).forGetter(Formula::water)
		).apply(builder, Formula::new)).validate(Formula::validate);

		public Formula(List<String> ingredients, Optional<String> container, String result, int count, int time) {
			this(ingredients, container, result, count, time, 100);
		}

		private DataResult<Formula> validate() {
			if (count < 1 || ingredients.isEmpty() || size() > HearthBatch.LIMIT || ingredients.stream().anyMatch(key -> !valid(key))
					|| container.filter(key -> !valid(key)).isPresent() || !validResult()) {
				return DataResult.error(() -> "Invalid cooking ingredients, container or result: " + this);
			}
			return DataResult.success(this);
		}

		private boolean validResult() {
			Identifier id = Identifier.tryParse(result);
			if (id == null || id.getPath().isEmpty()) return false;
			Optional<Holder.Reference<Item>> entry = BuiltInRegistries.ITEM.get(id);
			if (entry.isEmpty() || !entry.get().isBound() || entry.get().value() == Items.AIR) return false;
			// 数据包首次解码早于组件绑定。绑定前只核对注册项，运行时匹配再核对实际堆叠上限。
			return !entry.get().areComponentsBound() || !output().isEmpty();
		}

		private static boolean valid(String key) {
			boolean tag = key.startsWith("#");
			var name = Identifier.tryParse(tag ? key.substring(1) : key);
			return name != null && !name.getPath().isEmpty() && (tag || BuiltInRegistries.ITEM.getOptional(name)
					.filter(item -> item != Items.AIR).isPresent());
		}

		public ItemStack output() {
			Holder.Reference<Item> target = BuiltInRegistries.ITEM.get(Identifier.parse(result)).orElseThrow();
			if (!target.areComponentsBound()) return ItemStack.EMPTY;
			ItemStack stack = new ItemStack(target, count);
			return count > stack.getMaxStackSize() ? ItemStack.EMPTY : stack;
		}

		public int size() {
			return ingredients.size() + (container.isPresent() ? 1 : 0);
		}

		public boolean accepts(List<ItemStack> items) {
			int size = items.size();
			int batches = HearthBatch.batches(size, size());
			if (batches == 0 || output().isEmpty()) return false;
			if (result.equals(YearEcho.MOD_ID + ":wanhua_tea_set") && !distinctFlowers(items, batches)) return false;
			int[] owners = new int[size];
			for (int slot = 0; slot < size; slot++) {
				if (!assign(items, slot, owners, new boolean[size])) return false;
			}
			return true;
		}

		// 每份万花茶需要三种不同的花，同种花在整锅中最多出现批次数次。
		private static boolean distinctFlowers(List<ItemStack> items, int batches) {
			for (ItemStack flower : items) {
				if (!flower.is(Items.SUGAR) && items.stream().filter(item -> item.is(flower.getItem())).count() > batches) {
					return false;
				}
			}
			return true;
		}

		// Reassign a broad tag match when a later ingredient needs the same item.
		private boolean assign(List<ItemStack> items, int slot, int[] owners, boolean[] seen) {
			int ingredient = slot % size();
			String key = ingredient < ingredients.size() ? ingredients.get(ingredient) : container.orElseThrow();
			for (int i = 0; i < items.size(); i++) {
				if (seen[i] || !test(key, items.get(i))) continue;
				seen[i] = true;
				if (owners[i] == 0 || assign(items, owners[i] - 1, owners, seen)) {
					owners[i] = slot + 1;
					return true;
				}
			}
			return false;
		}

		private static boolean test(String key, ItemStack item) {
			if (key.startsWith("#")) return item.is(TagKey.create(Registries.ITEM, Identifier.tryParse(key.substring(1))));
			return item.is(BuiltInRegistries.ITEM.getOptional(Identifier.tryParse(key)).orElseThrow());
		}
	}
}
