package top.ctnstudio.yearecho.gametest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.ctnstudio.yearecho.common.firework.CrackerProgram;
import top.ctnstudio.yearecho.common.firework.ShowItems;
import top.ctnstudio.yearecho.common.gameplay.firecracker.fuse.FuseState;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.world.entity.firework.FirecrackerChainEntity;
import top.ctnstudio.yearecho.world.item.decoration.IncenseItem;
import top.ctnstudio.yearecho.world.item.firecracker.FirecrackerChainItem;
import top.ctnstudio.yearecho.world.item.firecracker.SparklerItem;

final class HeldIgnitionChecks {
	private HeldIgnitionChecks() {}

	static void run(GameTestHelper helper, Player player) {
		var main = player.getMainHandItem();
		var off = player.getOffhandItem();
		try {
			checkChain(helper, player);
			var sparkler = light(helper, player, new ItemStack(YearEchoItems.FIREWORK_SPARKLER.get()));
			helper.assertTrue(SparklerItem.isLit(sparkler), "Sparkler lost its fuse after hand replacement");
			var incense = light(helper, player, new ItemStack(YearEchoItems.INCENSE.get()));
			helper.assertTrue(IncenseItem.isLit(incense), "Incense lost its flame after hand replacement");
		} finally {
			player.setItemInHand(InteractionHand.MAIN_HAND, main);
			player.setItemInHand(InteractionHand.OFF_HAND, off);
		}
	}

	private static ItemStack light(GameTestHelper helper, Player player, ItemStack input) {
		var hand = InteractionHand.MAIN_HAND;
		player.setItemInHand(hand, input);
		player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(YearEchoItems.LIGHTER.get()));
		// Native instant use wraps the returned stack before ServerPlayerGameMode writes it back.
		var result = input.use(helper.getLevel(), player, hand);
		helper.assertTrue(result instanceof InteractionResult.Success success
				&& success.heldItemTransformedTo() == player.getItemInHand(hand),
				"Instant use would overwrite the lit stack: " + result);
		return player.getItemInHand(hand);
	}

	private static void checkChain(GameTestHelper helper, Player player) {
		var level = helper.getLevel();
		var chain = new ItemStack(YearEchoItems.FIRECRACKER_CHAIN.get());
		var program = CrackerProgram.original(chain);
		int count = FirecrackerChainItem.capacity();
		for (int index = 0; index < count; index++) {
			program = program.recolor(index, index % 2 == 0 ? 15 : 12);
		}
		ShowItems.write(chain, program.encode());
		var lit = light(helper, player, chain);
		helper.assertTrue(FirecrackerChainEntity.isPopping(lit) && FirecrackerChainItem.remaining(lit) == count - 1,
				"First pop lost the remaining chain");
		int interval = FirecrackerChainEntity.STRING_POP_INTERVAL_TICKS;
		long now = FuseState.now(level);
		for (int tick = 1; tick <= (count - 1) * interval; tick++) {
			if (tick == 4) {
				player.setItemInHand(InteractionHand.MAIN_HAND, player.getOffhandItem());
				player.setItemInHand(InteractionHand.OFF_HAND, lit);
			}
			var held = tick < 4 ? player.getMainHandItem() : player.getOffhandItem();
			FirecrackerChainEntity.tickHeld(level, player, held, now + tick);
			int popped = 1 + tick / interval;
			helper.assertTrue(popped == count ? held.isEmpty()
					: held.is(YearEchoItems.FIRECRACKER_CHAIN.get()) && FirecrackerChainItem.popped(held) == popped
					&& CrackerProgram.tint(held) == program.tint(popped), "Chain progress or color at tick " + tick);
		}
	}
}
