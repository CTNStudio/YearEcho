package top.ctnstudio.yearecho.gametest;

import java.util.Set;
import java.util.HashSet;
import java.util.ArrayList;
import top.ctnstudio.yearecho.server.firecracker.PotTransfer;
import top.ctnstudio.yearecho.server.firecracker.FirecrackerContainerIndex;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.registry.YearEchoEntityTypes;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.common.gameplay.firecracker.fuse.FuseState;
import top.ctnstudio.yearecho.world.entity.projectile.firecracker.ThrownFirecracker;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

final class PotChecks {
	static void run(GameTestHelper helper, BlockPos pos) {
		var level = helper.getLevel();
		for (var cursor : BlockPos.betweenClosed(pos.offset(-3, -1, -3), pos.offset(3, 4, 3))) {
			level.setBlockAndUpdate(cursor, Blocks.AIR.defaultBlockState());
		}
		level.setBlockAndUpdate(pos, Blocks.DECORATED_POT.defaultBlockState());
		level.setBlockAndUpdate(pos.north(), Blocks.GLASS.defaultBlockState());
		level.setBlockAndUpdate(pos.east(), Blocks.RED_STAINED_GLASS_PANE.defaultBlockState());
		level.setBlockAndUpdate(pos.south(), Blocks.STONE.defaultBlockState());
		level.setBlockAndUpdate(pos.south(2), Blocks.GLASS.defaultBlockState());
		level.setBlockAndUpdate(pos.west(), Blocks.BARREL.defaultBlockState());
		checkMouthAndFuse(helper, pos);
		helper.assertTrue(level.getBlockState(pos).isAir(), "Pot did not break");
		helper.assertTrue(level.getBlockState(pos.north()).isAir() && level.getBlockState(pos.east()).isAir(), "Glass or pane survived");
		helper.assertTrue(level.getBlockState(pos.west()).is(Blocks.BARREL) && level.getBlockState(pos.south()).is(Blocks.STONE)
				&& level.getBlockState(pos.south(2)).is(Blocks.GLASS), "Collateral damage or obstruction ignored");
		var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1));
		helper.assertTrue(drops.stream().allMatch(drop -> drop.getItem().is(Items.BRICK))
				&& drops.stream().mapToInt(drop -> drop.getItem().getCount()).sum() == 4, "Unexpected pot loot: " + drops);
		drops.forEach(ItemEntity::discard);
		level.setBlockAndUpdate(pos.west(), Blocks.AIR.defaultBlockState());
		level.setBlockAndUpdate(pos.south(), Blocks.AIR.defaultBlockState());
		level.setBlockAndUpdate(pos.south(2), Blocks.AIR.defaultBlockState());
	}

	private static void checkMouthAndFuse(GameTestHelper helper, BlockPos pos) {
		var level = helper.getLevel();
		var pot = (DecoratedPotBlockEntity) level.getBlockEntity(pos);
		helper.assertTrue(FirecrackerContainerIndex.isSupported(pot), "Untracked pot");
		var mouth = pos.getCenter().add(0, 0.5, 0);
		var stack = new ItemStack(YearEchoItems.FIRECRACKER_NORMAL.get());
		helper.assertTrue(!PotTransfer.atMouth(level, mouth.add(0.4, 0, 0), stack, null), "Rim accepted a throw");
		var fuse = FuseState.ignite(level, null);
		YearEchoDataComponents.FUSE.set(stack, fuse);
		var thrown = new ThrownFirecracker(YearEchoEntityTypes.FIRECRACKER_NORMAL.get(), level);
		thrown.setItem(stack);
		thrown.setPos(mouth.add(0, 1, 0));
		thrown.setAirborne(true);
		thrown.setDeltaMovement(0, -3, 0);
		thrown.tick();
		var deposited = YearEchoDataComponents.FUSE.get(PotTransfer.stored(pot));
		helper.assertTrue(thrown.isRemoved() && PotTransfer.stored(pot).is(stack.getItem()) && deposited != null
				&& deposited.deadline() == fuse.deadline() && !deposited.id().equals(fuse.id()), "Lost or shared thrown fuse");
		var index = new FirecrackerContainerIndex();
		var bursts = new ArrayList<Runnable>();
		index.markDirty(pos);
		index.consumeDue(level, fuse.deadline() - 1, new HashSet<>(), bursts);
		helper.assertTrue(bursts.isEmpty() && !PotTransfer.stored(pot).isEmpty(), "Pot fired early");
		index.consumeDue(level, fuse.deadline(), new HashSet<>(Set.of(fuse.id())), bursts);
		helper.assertTrue(bursts.size() == 1 && PotTransfer.stored(pot).isEmpty(), "Pot fuse did not settle once");
		bursts.get(0).run();
	}
}
