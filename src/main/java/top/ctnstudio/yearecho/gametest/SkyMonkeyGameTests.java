package top.ctnstudio.yearecho.gametest;

import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import top.ctnstudio.yearecho.api.firework.FireworkProgram;
import top.ctnstudio.yearecho.common.firework.ShowItems;
import top.ctnstudio.yearecho.common.gameplay.placement.PropPlacement;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.world.entity.firework.FireworkTubeEntity;

import java.util.List;

@GameTestHolder()
@PrefixGameTestTemplate(false)
public class SkyMonkeyGameTests {
	@GameTest(template = "bastion/mobs/empty", batch = "sky_monkey")
	public static void skyMonkey(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BlockPos pos = helper.absolutePos(new BlockPos(0, 48, 0));
		ItemStack output = craft(helper, player);
		for (Direction face : Direction.values()) {
			FireworkTubeEntity sample = place(helper, player, pos, face, output);
			sample.discard();
		}
		FireworkTubeEntity loose = place(helper, player, pos, Direction.EAST, output);
		level.removeBlock(pos, false);
		FireworkTubeEntity rocket = place(helper, player, pos.offset(6, 0, 0), Direction.UP, output);
		rocket.ignite(player.getUUID());
		helper.assertTrue(rocket.getFuseTicks() == 10 && rocket.isGlued(), "Missing ten-tick charge");
		helper.runAfterDelay(5, () -> {
			helper.assertTrue(!loose.isGlued() && loose.getY() < pos.getY() + 0.5, "Unsupported monkey suspended");
			loose.discard();
			helper.assertTrue(rocket.isGlued() && rocket.getFuseTicks() == 5, "Charge drift");
		});
		helper.runAfterDelay(10, () -> helper.assertTrue(!rocket.isGlued() && rocket.getFuseTicks() == 0
				&& rocket.getFlightTicks() == 0 && rocket.getDeltaMovement().y > 0, "Launch tick"));
		helper.runAfterDelay(14, () -> {
			helper.assertTrue(!rocket.isGlued() && rocket.getFlightTicks() == 4 && rocket.getY() > pos.getY() + 2, "Reattached");
			rocket.discard();
			level.removeBlock(pos.offset(6, 0, 0), false);
			helper.succeed();
		});
	}

	private static FireworkTubeEntity place(GameTestHelper helper, Player player, BlockPos pos, Direction face, ItemStack output) {
		ServerLevel level = helper.getLevel();
		level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
		Vec3 normal = Vec3.atLowerCornerOf(face.getNormal());
		Vec3 point = pos.getCenter().add(normal.scale(0.5));
		player.setPos(point.add(normal.scale(3)).subtract(0, player.getEyeHeight(), 0));
		player.setItemInHand(InteractionHand.MAIN_HAND, output.copy());
		BlockHitResult hit = new BlockHitResult(point, face, pos, false);
		helper.assertTrue(PropPlacement.place(player, InteractionHand.MAIN_HAND, hit).consumesAction(), "Placement " + face);
		FireworkTubeEntity entity = level.getEntitiesOfClass(FireworkTubeEntity.class, new AABB(pos).inflate(2),
				firework -> firework.isAlive() && firework.isSkyMonkey()).getFirst();
		helper.assertTrue(entity.isGlued() && player.getMainHandItem().getCount() == 3 && !entity.isSalvo(), "Attachment " + face);
		FireworkTubeEntity copy = (FireworkTubeEntity) PropPlacement.create(level, new ItemStack(YearEchoItems.SKY_MONKEY.get()), player);
		copy.load(entity.saveWithoutId(new CompoundTag()));
		ItemStack picked = copy.getPickedResult(new EntityHitResult(copy));
		helper.assertTrue(ItemStack.isSameItemSameComponents(output, picked)
				&& ItemStack.isSameItemSameComponents(output, copy.recoveryStack()), "Rocket payload lost");
		return entity;
	}

	private static ItemStack craft(GameTestHelper helper, Player player) {
		ServerLevel level = helper.getLevel();
		FireworkExplosion star = ShowItems.effects(FireworkProgram.Shot.festival()).explosions().getFirst();
		ItemStack stick = new ItemStack(Items.STICK, 3);
		ItemStack source = new ItemStack(Items.FIREWORK_ROCKET, 3);
		ItemStack result = ItemStack.EMPTY;
		for (Fireworks data : List.of(new Fireworks(2, List.of()), new Fireworks(3, List.of(star, star)))) {
			source.set(DataComponents.FIREWORKS, data);
			source.set(YearEchoDataComponents.FIREWORK_TUBE_LAUNCH.get(), true);
			String show = data.explosions().isEmpty() ? "" : new FireworkProgram(5, 20, List.of(FireworkProgram.Shot.festival())).encode();
			source.set(YearEchoDataComponents.FIREWORK_SHOW.get(), show);
			for (List<ItemStack> slots : List.of(List.of(stick, source), List.of(source, stick))) {
				CraftingInput input = CraftingInput.of(2, 1, slots);
				result = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow().value()
						.assemble(input, level.registryAccess());
				helper.assertTrue(result.is(YearEchoItems.SKY_MONKEY.get()) && result.getCount() == 4
						&& data.equals(ShowItems.inherited(result)) && show.equals(ShowItems.data(result))
						&& !result.has(YearEchoDataComponents.FIREWORK_TUBE_LAUNCH.get()), "Recipe payload or count");
			}
		}
		TransientCraftingContainer grid = new TransientCraftingContainer(new CraftingMenu(0, player.getInventory()), 2, 2);
		grid.setItem(0, stick);
		grid.setItem(3, source);
		ResultSlot slot = new ResultSlot(player, grid, new ResultContainer(), 0, 0, 0);
		ItemStack batch = ItemStack.EMPTY;
		for (int remaining = 2; remaining >= 0; remaining--) {
			CraftingInput input = grid.asCraftInput();
			ItemStack made = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow().value()
					.assemble(input, level.registryAccess());
			slot.onTake(player, made);
			helper.assertTrue(grid.getItem(0).getCount() == remaining && grid.getItem(3).getCount() == remaining, "Ingredient debit");
			helper.assertTrue(ItemStack.isSameItemSameComponents(result, made) && made.isStackable(), "Batch variant");
			if (batch.isEmpty()) {
				batch = made.copy();
			} else {
				batch.grow(made.getCount());
			}
		}
		helper.assertTrue(batch.getCount() == 12 && grid.isEmpty(), "Batch output");
		return result;
	}
}
