package top.ctnstudio.yearecho.common.recipe;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import top.ctnstudio.yearecho.registry.HearthRecipes;

public record HearthRecipe(ResourceLocation id, boolean common, Formula formula) implements Recipe<Container> {
	@Override
	public boolean matches(Container input, Level level) {
		var items = new ArrayList<ItemStack>();
		for (int i = 0; i < input.getContainerSize(); i++) {
			if (!input.getItem(i).isEmpty()) {
				items.add(input.getItem(i));
			}
		}
		return formula.accepts(items);
	}

	@Override
	public ItemStack assemble(Container input, RegistryAccess access) {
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
	public ItemStack getResultItem(RegistryAccess access) {
		return formula.output();
	}

	@Override
	public boolean canCraftInDimensions(int width, int height) {
		return width * height >= formula.ingredients().size() + (formula.container().isPresent() ? 1 : 0);
	}

	@Override
	public ResourceLocation getId() {
		return id;
	}

	public static RecipeSerializer<HearthRecipe> serializer(boolean common) {
		return new RecipeSerializer<>() {
			@Override
			public HearthRecipe fromJson(ResourceLocation id, JsonObject json) {
				if (json.has("count") && (!json.get("count").isJsonPrimitive() || !json.getAsJsonPrimitive("count").isNumber()
						|| !json.get("count").getAsString().matches("[1-9][0-9]?"))) {
					throw new JsonParseException("Invalid cooking count");
				}
				if (json.has("container") && (!json.get("container").isJsonPrimitive() || !json.getAsJsonPrimitive("container").isString())) {
					throw new JsonParseException("Invalid cooking container");
				}
				return new HearthRecipe(id, common, Formula.CODEC.parse(JsonOps.INSTANCE, json)
						.getOrThrow(false, message -> {}));
			}

			@Override
			public HearthRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
				return new HearthRecipe(id, common, buffer.readJsonWithCodec(Formula.CODEC));
			}

			@Override
			public void toNetwork(FriendlyByteBuf buffer, HearthRecipe recipe) {
				buffer.writeJsonWithCodec(Formula.CODEC, recipe.formula);
			}
		};
	}

	public record Formula(List<String> ingredients, Optional<String> container, String result, int count, int time) {
		private static final Codec<Formula> CODEC = RecordCodecBuilder.<Formula>create(builder -> builder.group(
				Codec.STRING.listOf().fieldOf("ingredients").forGetter(Formula::ingredients),
				Codec.STRING.optionalFieldOf("container").forGetter(Formula::container),
				Codec.STRING.fieldOf("result").forGetter(Formula::result),
				Codec.intRange(1, 99).optionalFieldOf("count", 1).forGetter(Formula::count),
				Codec.intRange(1, 72000).fieldOf("time").forGetter(Formula::time)
		).apply(builder, Formula::new)).flatXmap(Formula::validate, Formula::validate);

		private DataResult<Formula> validate() {
			if (count < 1 || ingredients.isEmpty() || ingredients.size() > 6 || ingredients.stream().anyMatch(key -> !valid(key))
					|| container.filter(key -> !valid(key)).isPresent() || result.startsWith("#") || !valid(result)
					|| count > output().getMaxStackSize()) {
				return DataResult.error(() -> "Invalid cooking ingredients, container or result: " + this);
			}
			return DataResult.success(this);
		}

		private static boolean valid(String key) {
			boolean tag = key.startsWith("#");
			var name = ResourceLocation.tryParse(tag ? key.substring(1) : key);
			return name != null && !name.getPath().isEmpty() && (tag || BuiltInRegistries.ITEM.getOptional(name)
					.filter(item -> item != Items.AIR).isPresent());
		}

		public ItemStack output() {
			return new ItemStack(BuiltInRegistries.ITEM.getOptional(ResourceLocation.tryParse(result)).orElseThrow(), count);
		}

		public boolean accepts(List<ItemStack> items) {
			int size = ingredients.size() + (container.isPresent() ? 1 : 0);
			if (items.size() != size) return false;
			int[] owners = new int[size];
			for (int slot = 0; slot < size; slot++) {
				if (!assign(items, slot, owners, new boolean[size])) return false;
			}
			return true;
		}

		// Reassign a broad tag match when a later ingredient needs the same item.
		private boolean assign(List<ItemStack> items, int slot, int[] owners, boolean[] seen) {
			String key = slot < ingredients.size() ? ingredients.get(slot) : container.orElseThrow();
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
			if (key.startsWith("#")) return item.is(TagKey.create(Registries.ITEM, ResourceLocation.tryParse(key.substring(1))));
			return item.is(BuiltInRegistries.ITEM.getOptional(ResourceLocation.tryParse(key)).orElseThrow());
		}
	}
}
