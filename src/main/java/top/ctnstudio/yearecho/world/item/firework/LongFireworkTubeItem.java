package top.ctnstudio.yearecho.world.item.firework;

import net.minecraft.world.level.gameevent.GameEvent;
import top.ctnstudio.yearecho.mixin.entity.FireworkRocketInvoker;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import top.ctnstudio.yearecho.api.firework.FireworkProgram;
import top.ctnstudio.yearecho.common.firework.ShowItems;
import top.ctnstudio.yearecho.common.gameplay.firecracker.fuse.FuseState;
import top.ctnstudio.yearecho.common.resource.FireworkLocators;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.server.firecracker.PyroProgress;
import top.ctnstudio.yearecho.util.firecracker.FuseIgnitionUtil;
import top.ctnstudio.yearecho.world.entity.firework.FireworkTubeEntity;

public class LongFireworkTubeItem extends Item {
	public LongFireworkTubeItem(Properties properties) {
		super(properties.stacksTo(1));
	}

	private static boolean launch(ServerLevel level, Player player, ItemStack stack, @Nullable FireworkProgram program,
	                              int fired, List<Runnable> bursts) {
		InteractionHand hand = player.getMainHandItem() == stack ? InteractionHand.MAIN_HAND
				: player.getOffhandItem() == stack ? InteractionHand.OFF_HAND : null;
		if (hand == null) {
			var rocket = ShowItems.spawnRocket(level, player, player.getBoundingBox().getCenter(), Vec3.ZERO,
					ShowItems.inherited(stack), program, fired);
			if (rocket == null) {
				return false;
			}
			// 先更新背包再结算伤害，防止玩家被这一发炸死后掉落发射前的物品栈。
			bursts.add(() -> {
				level.broadcastEntityEvent(rocket, (byte) 17);
				rocket.gameEvent(GameEvent.EXPLODE, rocket.getOwner());
				((FireworkRocketInvoker) rocket).yearEcho$damage();
				rocket.discard();
			});
			return true;
		}
		var axis = player.getLookAngle();
		var local = FireworkLocators.launch("firework_tube_long", player.getUUID(), fired);
		var side = player.getUpVector(1.0F).cross(axis).normalize();
		var origin = player.getEyePosition().add(axis.scale(local.y - 0.425))
				.add(side.scale(local.x)).add(axis.cross(side).scale(local.z));
		return ShowItems.launch(level, player, origin, axis, ShowItems.inherited(stack), program, fired, hand);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.isUsingItem() || YearEchoDataComponents.FUSE.has(stack) || ShowItems.isSpentTube(stack)) {
			return InteractionResultHolder.pass(stack);
		}
		InteractionHand ignitionHand = FuseIgnitionUtil.findIgnitionHand(player, hand);
		if (ignitionHand == null) {
			return InteractionResultHolder.pass(stack);
		}
		if (level instanceof ServerLevel server) {
			FireworkProgram program = FireworkProgram.decode(ShowItems.data(stack));
			int duration = program == null ? FireworkTubeEntity.DEFAULT_FUSE_TICKS : program.fuse();
			if (FuseIgnitionUtil.igniteInHand(server, player, hand, stack, duration)) {
				return InteractionResultHolder.fail(player.getItemInHand(hand));
			}
			FuseIgnitionUtil.consumeIgniter(player, ignitionHand, player.getItemInHand(ignitionHand));
			PyroProgress.lit(server, player.getUUID());
		}
		return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
	}

	public boolean tickSalvo(ServerLevel level, Player player, ItemStack stack, long now,
	                         Set<UUID> consumed, List<Runnable> bursts) {
		FuseState fuse = YearEchoDataComponents.FUSE.get(stack);
		if (fuse == null || !fuse.isDue(now)) {
			return false;
		}
		int fired = ShowItems.progress(stack);
		int capacity = ShowItems.count(stack);
		if (fired >= capacity || !consumed.add(fuse.id())) {
			YearEchoDataComponents.FUSE.remove(stack);
			return true;
		}
		FireworkProgram program = FireworkProgram.decode(ShowItems.data(stack));
		if (launch(level, player, stack, program, fired, bursts)) {
			ShowItems.progress(stack, ++fired);
		}
		if (fired == capacity) {
			YearEchoDataComponents.FUSE.remove(stack);
		} else {
			int interval = program == null ? FireworkProgram.DEFAULT_INTERVAL : program.interval();
			YearEchoDataComponents.FUSE.set(stack, new FuseState(fuse.id(), interval, now + interval, fuse.owner()));
		}
		return true;
	}
}
