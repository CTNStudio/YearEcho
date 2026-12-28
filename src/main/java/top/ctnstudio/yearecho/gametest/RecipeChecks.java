package top.ctnstudio.yearecho.gametest;

import io.netty.buffer.Unpooled;
import org.joml.Quaternionf;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import top.ctnstudio.yearecho.registry.YearEchoEntityTypes;
import top.ctnstudio.yearecho.world.entity.firework.FireworkTubeEntity;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.network.payload.RecipeContentPayload;
import top.ctnstudio.yearecho.YearEcho;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.crafting.CraftingInput;
import top.ctnstudio.yearecho.common.firework.ShowItems;
import top.ctnstudio.yearecho.api.firework.FireworkProgram;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.common.recipe.SkyMonkeyRecipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

class RecipeChecks {
	static void recipeSync(GameTestHelper helper) {
		var level = helper.getLevel();
		var manager = level.getServer().getRecipeManager();
		var recipes = new ArrayList<RecipeHolder<?>>();
		for (String name : List.of("sky_monkey", "sticky_firecracker", "waxing", "unwaxing")) {
			var key = ResourceKey.create(Registries.RECIPE, YearEcho.id(name));
			recipes.add(manager.byKey(key).orElseThrow());
		}
		checkSkyMonkey(helper, (SkyMonkeyRecipe) recipes.getFirst().value());
		var payload = new RecipeContentPayload(Set.of(RecipeType.CRAFTING), recipes);
		var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
		try {
			RecipeContentPayload.STREAM_CODEC.encode(buffer, payload);
			var decoded = RecipeContentPayload.STREAM_CODEC.decode(buffer);
			helper.assertTrue(decoded.equals(payload) && !buffer.isReadable(), "Recipe synchronization changed the packet");
		} finally {
			buffer.release();
		}
		checkSkyPhysics(helper);
		helper.succeed();
	}

	private static void checkSkyPhysics(GameTestHelper helper) {
		var level = helper.getLevel();
		var support = helper.absolutePos(new BlockPos(1, 32, 1));
		var previous = level.getBlockState(support);
		var stack = new ItemStack(YearEchoItems.SKY_MONKEY.get(), 4);
		stack.set(DataComponents.FIREWORKS, new Fireworks(3, List.of()));
		try {
			for (Direction face : Direction.values()) {
				level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
				var point = support.getCenter().relative(face, 0.5);
				var rocket = new FireworkTubeEntity(YearEchoEntityTypes.SKY_MONKEY.get(), level);
				rocket.loadProgram(stack);
				var normal = face.getUnitVec3i();
				rocket.setPhysicsRotation(new Quaternionf().rotationTo(0, 1, 0,
						normal.getX(), normal.getY(), normal.getZ()));
				rocket.setPos(point.add(0.5 * normal.getX(), 0.5 * normal.getY() - 0.5, 0.5 * normal.getZ()));
				helper.assertTrue(rocket.attachToBlock(support, point, face) && rocket.isRigidlyAttached(),
						"Missing rigid anchor " + face);
				helper.assertTrue(ItemStack.isSameItemSameComponents(stack, rocket.getPickResult())
						&& rocket.recoveryStack().getCount() == 1, "Rocket pick or recovery");
				level.setBlockAndUpdate(support, Blocks.AIR.defaultBlockState());
				rocket.tick();
				helper.assertTrue(!rocket.isGlued(), "Missing support did not release " + face);
				level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
				rocket.setPos(point.add(0.5 * normal.getX(), 0.5 * normal.getY() - 0.5, 0.5 * normal.getZ()));
				rocket.attachToBlock(support, point, face);
				rocket.ignite(null);
				for (int tick = 1; tick <= 10; tick++) {
					rocket.tick();
					helper.assertTrue(rocket.getFuseTicks() == 10 - tick && rocket.isGlued() == (tick < 10),
							"Wrong sky monkey countdown " + face + " tick " + tick);
				}
				helper.assertTrue(rocket.getDeltaMovement().lengthSqr() > 0, "No launch velocity");
				rocket.tick();
				helper.assertTrue(!rocket.isGlued() && rocket.getFlightTicks() == 1, "Reattached after launch");
				if (face == Direction.UP) {
					for (int tick = 1; tick < 56; tick++) {
						rocket.tick();
					}
					helper.assertTrue(rocket.isRemoved() && rocket.getFlightTicks() == 56, "Flight 3 burst deadline");
				}
				rocket.discard();
			}
		} finally {
			level.setBlockAndUpdate(support, previous);
		}
	}

	private static void checkSkyMonkey(GameTestHelper helper, SkyMonkeyRecipe recipe) {
		var rocket = new ItemStack(Items.FIREWORK_ROCKET, 8);
		var stick = new ItemStack(Items.STICK, 8);
		var star = ShowItems.effects(FireworkProgram.Shot.festival()).explosions().getFirst();
		for (var value : List.of(new Fireworks(3, List.of()), new Fireworks(2, List.of(star, star)))) {
			rocket.set(DataComponents.FIREWORKS, value);
			ShowItems.write(rocket, "invalid");
			for (var pair : List.of(List.of(rocket, stick), List.of(stick, rocket))) {
				var input = CraftingInput.of(2, 1, pair);
				var result = recipe.assemble(input);
				helper.assertTrue(recipe.matches(input, helper.getLevel()) && result.is(YearEchoItems.SKY_MONKEY.get())
						&& result.getCount() == 4 && value.equals(ShowItems.inherited(result))
						&& ShowItems.data(result).isEmpty(), "Sky monkey recipe lost rocket data");
			}
		}
		String show = new FireworkProgram(42, 5, List.of(FireworkProgram.Shot.festival())).encode();
		ShowItems.write(rocket, show);
		rocket.set(DataComponents.CUSTOM_NAME, Component.literal("source"));
		var batch = recipe.assemble(CraftingInput.of(1, 2, List.of(stick, rocket)));
		helper.assertTrue(show.equals(ShowItems.data(batch)) && !batch.has(DataComponents.CUSTOM_NAME)
				&& batch.getCount() == 4 && batch.getMaxStackSize() >= 8, "Invalid show or unrelated data copied");
		var extra = CraftingInput.of(3, 1, List.of(rocket, stick, stick));
		helper.assertTrue(!recipe.matches(extra, helper.getLevel()) && rocket.getCount() == 8 && stick.getCount() == 8,
				"Sky monkey recipe accepted extra slots or consumed inputs during preview");
	}
}
