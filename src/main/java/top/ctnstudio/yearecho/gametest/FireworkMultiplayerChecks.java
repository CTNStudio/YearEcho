package top.ctnstudio.yearecho.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.network.CommonListenerCookie;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import java.util.UUID;
import net.minecraft.world.level.GameType;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import top.ctnstudio.yearecho.api.firework.FireworkProgram;
import top.ctnstudio.yearecho.common.firework.ShowEditing;
import top.ctnstudio.yearecho.common.firework.ShowPayload;
import top.ctnstudio.yearecho.common.firework.WorkbenchOrder;
import top.ctnstudio.yearecho.common.gameplay.placement.PropPlacement;
import top.ctnstudio.yearecho.network.serverbound.RocketChairInputPayload;
import top.ctnstudio.yearecho.network.serverbound.ServerActions;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;
import top.ctnstudio.yearecho.registry.YearEchoEntityTypes;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.world.block.firework.ShowBlock;
import top.ctnstudio.yearecho.world.entity.firework.FireworkCarrierEntity;
import top.ctnstudio.yearecho.world.entity.firework.FireworkRack;
import top.ctnstudio.yearecho.world.entity.firework.RocketChairEntity;
import top.ctnstudio.yearecho.world.menu.WorkbenchMenu;

import java.util.List;
import java.util.Map;

public class FireworkMultiplayerChecks {
	private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

	public static void fireworkMultiplayer(GameTestHelper helper) {
		var origin = new BlockPos(0, 32, 0);
		PropPhysicsGameTests.inTickingArea(helper, origin, 4, 4, () -> {
			var first = join(helper, "rack-loader");
			try {
				var second = join(helper, "rack-operator");
				try {
					check(helper, helper.absolutePos(origin), first, second);
				} finally {
					helper.getLevel().getServer().getPlayerList().remove(second);
				}
			} finally {
				helper.getLevel().getServer().getPlayerList().remove(first);
			}
			helper.succeed();
		});
	}

	private static ServerPlayer join(GameTestHelper helper, String name) {
		var level = helper.getLevel();
		var profile = new GameProfile(UUID.randomUUID(), name);
		var cookie = CommonListenerCookie.createInitial(profile, false);
		// ConfigSync 以 ServerPlayer 子类识别无配置握手的测试玩家，沿用原生测试方式。
		var player = new ServerPlayer(level.getServer(), level, profile, cookie.clientInformation()) {};
		var connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		NetworkRegistry.configureMockConnection(connection);
		level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setGameMode(GameType.SURVIVAL);
		helper.assertTrue(player.gameMode() == GameType.SURVIVAL && !player.isCreative()
				&& !player.getAbilities().instabuild && player.getAbilities().mayBuild, "Expected survival test player");
		return player;
	}

	private static void check(GameTestHelper helper, BlockPos pos, ServerPlayer first, ServerPlayer second) {
		var level = helper.getLevel();
		var original = level.getBlockState(pos);
		first.setPos(pos.getCenter().add(2, 0, 0));
		second.setPos(pos.getCenter().add(-2, 0, 0));
		try {
			level.setBlockAndUpdate(pos, YearEchoBlocks.FIREWORK_WORKBENCH.get().defaultBlockState());
			checkMenus(helper, pos, first, second);
			checkFullInventory(helper, first);
			for (boolean large : List.of(false, true)) {
				level.setBlockAndUpdate(pos, YearEchoBlocks.FIREWORK_RACK.get().defaultBlockState());
				checkRack(helper, pos, first, second, large);
			}
			checkSeat(helper, pos.above(3), first, second);
		} finally {
			first.closeContainer();
			second.closeContainer();
			level.setBlockAndUpdate(pos, original);
		}
	}

	private static WorkbenchMenu open(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
		ShowBlock.interact(helper.getLevel(), pos, player, HAND);
		helper.assertTrue(player.containerMenu instanceof WorkbenchMenu, "Workbench did not open");
		return (WorkbenchMenu) player.containerMenu;
	}

	private static void checkMenus(GameTestHelper helper, BlockPos pos, ServerPlayer first, ServerPlayer second) {
		var a = open(helper, first, pos);
		var b = open(helper, second, pos);
		var paper = new ItemStack(Items.PAPER, 2);
		first.setItemInHand(HAND, paper);
		second.setItemInHand(HAND, paper.copy());
		var data = "save:Test:" + new FireworkProgram(10, 20, List.of(FireworkProgram.Shot.festival())).encode();
		var stale = a.revision();
		a.removed(second);
		helper.assertTrue(a.stillValid(first) && !a.stillValid(second), "Foreign close invalidated the owner");
		ShowEditing.save(second, new ShowPayload(b.containerId, stale, true, data));
		helper.assertTrue(second.getMainHandItem().getCount() == 2, "Foreign revision accepted");
		first.closeContainer();
		first.setItemInHand(HAND, new ItemStack(Items.FIREWORK_ROCKET));
		helper.assertTrue(!a.stillValid(first) && a.quickMoveStack(first, 29).isEmpty()
				&& first.getMainHandItem().is(Items.FIREWORK_ROCKET), "Closed menu accepted a transfer");
		first.setItemInHand(HAND, paper);
		var reopened = open(helper, first, pos);
		// Replay the old revision under a reused vanilla menu id, with identical empty inputs.
		ShowEditing.save(first, new ShowPayload(reopened.containerId, stale, true, data));
		helper.assertTrue(first.getMainHandItem().getCount() == 2, "Stale claim consumed paper");
		var claim = new ShowPayload(reopened.containerId, reopened.revision(), true, data);
		ShowEditing.save(first, claim);
		ShowEditing.save(first, claim);
		var plan = YearEchoItems.FIREWORK_BLUEPRINT.get();
		helper.assertTrue(first.getInventory().countItem(plan) == 1 && first.getInventory().countItem(Items.PAPER) == 1,
				"Repeated claim changed the material balance");
		second.setItemInHand(HAND, new ItemStack(Items.FIREWORK_ROCKET, 2));
		helper.assertTrue(!b.quickMoveStack(second, 29).isEmpty(), "Second editor lost its input slot");
		first.closeContainer();
		helper.assertTrue(b.getSlot(0).getItem().getCount() == 2 && second.getInventory().countItem(plan) == 0,
				"Closing one menu changed the other");
		second.closeContainer();
		b.removed(second);
		helper.assertTrue(second.getInventory().countItem(Items.FIREWORK_ROCKET) == 2, "Closing duplicated or lost input");
	}

	private static void checkFullInventory(GameTestHelper helper, ServerPlayer player) {
		var bag = player.getInventory();
		for (int slot = 0; slot < 36; slot++) {
			bag.setItem(slot, new ItemStack(Items.STONE, 64));
		}
		bag.setItem(0, new ItemStack(Items.PAPER, 2));
		var order = new WorkbenchOrder(new ItemStack(Items.FIREWORK_ROCKET, 2), Map.of(Items.PAPER, 1));
		helper.assertTrue(order.plan(bag, false, true) == null && bag.getItem(0).getCount() == 2,
				"Full inventory charged for rejected output");
		bag.setItem(1, new ItemStack(Items.FIREWORK_ROCKET, 63));
		helper.assertTrue(order.plan(bag, false, true) == null && bag.getItem(1).getCount() == 63,
				"Partial output merge escaped a rejected order");
		bag.setItem(1, new ItemStack(Items.FIREWORK_ROCKET, 62));
		var after = order.plan(bag, false, true);
		helper.assertTrue(after != null && after[0].getCount() == 1 && after[1].getCount() == 64
				&& bag.getItem(0).getCount() == 2 && bag.getItem(1).getCount() == 62, "Plan mutated live materials");
		var surplus = new WorkbenchOrder(order.result(), order.price(), new ItemStack(Items.STICK));
		helper.assertTrue(surplus.plan(bag, false, false) == null, "Cursor claim discarded surplus");
		bag.setItem(2, ItemStack.EMPTY);
		var cursor = surplus.plan(bag, false, false);
		helper.assertTrue(cursor != null && cursor[0].getCount() == 1 && cursor[1].getCount() == 62
				&& cursor[2].is(Items.STICK) && cursor[2].getCount() == 1, "Surplus or cursor output duplicated");
		bag.clearContent();
	}

	private static void checkRack(GameTestHelper helper, BlockPos pos, ServerPlayer first, ServerPlayer second, boolean large) {
		var level = helper.getLevel();
		var item = large ? YearEchoItems.FIREWORK_TUBE_LARGE.get() : YearEchoItems.FIREWORK_TUBE_NORMAL.get();
		first.setItemInHand(HAND, new ItemStack(item));
		second.setItemInHand(HAND, ItemStack.EMPTY);
		ShowBlock.interact(level, pos, first, HAND);
		var row = FireworkRack.loads(level, pos);
		helper.assertTrue(row.size() == 1 && first.getMainHandItem().isEmpty(), "Rack failed to take one load");
		var old = row.get(0);
		second.setShiftKeyDown(true);
		ShowBlock.interact(level, pos, second, HAND);
		second.setShiftKeyDown(false);
		helper.assertTrue(old.mouthPosition().x < old.getX(), "Other player could not aim the slot");
		ShowBlock.interact(level, pos, second, HAND);
		helper.assertTrue(old.isRemoved() && second.getInventory().countItem(item) == 1, "Load did not transfer");
		// Deliberately retain a removed reference. Fresh network lookups normally cannot resolve this id.
		old.interact(first, HAND, Vec3.ZERO);
		helper.assertTrue(first.getInventory().countItem(item) == 0, "Removed load paid out twice");
		first.setItemInHand(HAND, new ItemStack(item));
		ShowBlock.interact(level, pos, first, HAND);
		var live = FireworkRack.loads(level, pos).get(0);
		helper.assertTrue(old.rackSlot() == live.rackSlot(), "Replacement did not reuse the slot");
		second.setItemInHand(HAND, new ItemStack(Items.FIRE_CHARGE, 2));
		old.interact(second, HAND, Vec3.ZERO);
		old.igniteFromWire(second.getUUID());
		helper.assertTrue(!old.isIgnited() && !live.isIgnited() && second.getMainHandItem().getCount() == 2,
				"Old reference lit replacement");
		checkIgnition(helper, pos, first, second, live);
	}

	private static void checkIgnition(GameTestHelper helper, BlockPos pos, ServerPlayer first, ServerPlayer second,
	                                  FireworkCarrierEntity live) {
		var level = helper.getLevel();
		live.interact(second, HAND, Vec3.ZERO);
		helper.assertTrue(live.isIgnited() && live.getFuseTicks() > 0 && second.getMainHandItem().getCount() == 1, "Valid ignition rejected");
		var position = live.position();
		first.setShiftKeyDown(true);
		ShowBlock.interact(level, pos, first, HAND);
		first.setShiftKeyDown(false);
		first.setItemInHand(HAND, new ItemStack(Items.FIRE_CHARGE));
		live.interact(first, HAND, Vec3.ZERO);
		helper.assertTrue(live.isAlive() && live.position().equals(position) && first.getMainHandItem().getCount() == 1,
				"Late aim or second ignition changed the live slot");
		live = reloadRack(helper, pos, first, live);
		int delay = live.getFuseTicks();
		for (int tick = 0; tick < delay; tick++) {
			live.tick();
		}
		var launches = level.getEntitiesOfClass(FireworkRocketEntity.class, new AABB(pos).inflate(3));
		helper.assertTrue(launches.size() == 1 && launches.get(0).getOwner() == second, "Shot credited to the wrong player");
		launches.get(0).discard();
		level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
		live.tick();
		helper.assertTrue(!live.mounted() && live.isIgnited(), "Rack removal lost the active salvo");
		live.discard();
	}

	private static FireworkCarrierEntity reloadRack(GameTestHelper helper, BlockPos pos, ServerPlayer player,
	                                               FireworkCarrierEntity previous) {
		var level = helper.getLevel();
		int remaining = previous.getFuseTicks();
		var restored = (FireworkCarrierEntity) PropPlacement.create(level, previous.recoveryStack(), player);
		var saved = TestEntityData.save(previous);
		previous.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
		helper.assertTrue(FireworkRack.loads(level, pos).isEmpty() && level.getEntity(previous.getUUID()) == null,
				"Untracked rack load stayed visible");
		TestEntityData.load(restored, saved);
		helper.assertTrue(level.addFreshEntity(restored) && restored.getUUID().equals(previous.getUUID())
				&& restored.getFuseTicks() == remaining && restored.isIgnited()
				&& FireworkRack.loads(level, pos).equals(List.of(restored)), "Reload lost or duplicated the active slot");
		return restored;
	}

	private static void checkDelayedControls(GameTestHelper helper, ServerPlayer pilot, RocketChairEntity old, BlockPos pos) {
		var level = helper.getLevel();
		var next = new RocketChairEntity(YearEchoEntityTypes.ROCKET_CHAIR.get(), level);
		next.setPos(pos.getCenter());
		next.place(false, 100);
		// Simulate a server-forced transfer while the old vehicle's packets are still in transit.
		helper.assertTrue(level.addFreshEntity(next) && pilot.startRiding(next, true, true), "Forced transfer failed");
		try {
			ServerActions.drive(pilot, new RocketChairInputPayload(80, 45, true, false, old.getId()));
			ServerActions.drive(pilot, new RocketChairInputPayload(80, 45, false, true, old.getId()));
			helper.assertTrue(pilot.getVehicle() == next && next.mode() == RocketChairEntity.IDLE,
					"The previous chair's packet ignited or dismounted its replacement");
			ServerActions.drive(pilot, new RocketChairInputPayload(0, 0, true, false, next.getId()));
			helper.assertTrue(next.mode() == RocketChairEntity.CHARGE, "Valid ignition after transfer was rejected");
			ServerActions.drive(pilot, new RocketChairInputPayload(0, 0, false, true, next.getId()));
			helper.assertTrue(!pilot.isPassenger() && next.mode() == RocketChairEntity.OVERHEAT_SPIN,
					"Valid dismount after transfer was rejected");
		} finally {
			next.discard();
		}
	}

	private static void checkSeat(GameTestHelper helper, BlockPos pos, ServerPlayer first, ServerPlayer second) {
		var level = helper.getLevel();
		var chair = new RocketChairEntity(YearEchoEntityTypes.ROCKET_CHAIR.get(), level);
		chair.setPos(pos.getCenter());
		chair.place(false, 100);
		helper.assertTrue(level.addFreshEntity(chair) && first.startRiding(chair), "First rider could not mount");
		ServerActions.drive(first, new RocketChairInputPayload(80, 45, false, false, chair.getId()));
		first.stopRiding();
		checkDelayedControls(helper, first, chair, pos.above(3));
		second.setYRot(0);
		second.setXRot(0);
		helper.assertTrue(second.startRiding(chair) && chair.getFirstPassenger() == second, "Rider swap failed");
		ServerActions.drive(first, new RocketChairInputPayload(80, 45, true, false, chair.getId()));
		helper.assertTrue(chair.mode() == RocketChairEntity.IDLE && chair.launch(), "Former rider controlled chair");
		chair.tick();
		helper.assertTrue(Math.abs(chair.getYRot()) < 1E-5 && Math.abs(chair.getXRot()) < 1E-5, "Previous aim leaked");
		second.stopRiding();
		helper.assertTrue(!chair.isVehicle() && chair.mode() == RocketChairEntity.OVERHEAT_SPIN, "Empty chair remained controlled");
		chair.discard();
		first.setItemInHand(HAND, ItemStack.EMPTY);
		first.setShiftKeyDown(true);
		chair.interact(first, HAND, Vec3.ZERO);
		first.setShiftKeyDown(false);
		helper.assertTrue(first.getInventory().countItem(YearEchoItems.OAK_ROCKET_CHAIR.get()) == 0, "Removed chair paid out");
	}
}
