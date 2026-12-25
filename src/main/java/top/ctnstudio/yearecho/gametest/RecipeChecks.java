package top.ctnstudio.yearecho.gametest;

import io.netty.buffer.Unpooled;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.network.payload.RecipeContentPayload;
import top.ctnstudio.yearecho.YearEcho;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

class RecipeChecks {
	static void recipeSync(GameTestHelper helper) {
		var level = helper.getLevel();
		var manager = level.getServer().getRecipeManager();
		var recipes = new ArrayList<RecipeHolder<?>>();
		for (String name : List.of("sticky_firecracker", "waxing", "unwaxing")) {
			var key = ResourceKey.create(Registries.RECIPE, YearEcho.id(name));
			recipes.add(manager.byKey(key).orElseThrow());
		}
		var payload = new RecipeContentPayload(Set.of(RecipeType.CRAFTING), recipes);
		var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
		try {
			RecipeContentPayload.STREAM_CODEC.encode(buffer, payload);
			var decoded = RecipeContentPayload.STREAM_CODEC.decode(buffer);
			helper.assertTrue(decoded.equals(payload) && !buffer.isReadable(), "Recipe synchronization changed the packet");
		} finally {
			buffer.release();
		}
		helper.succeed();
	}
}
