package top.ctnstudio.yearecho.gametest;

import net.minecraft.core.BlockPos;
import top.ctnstudio.yearecho.mixin.entity.FireworkRocketInvoker;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.crafting.CraftingInput;
import it.unimi.dsi.fastutil.ints.IntList;
import top.ctnstudio.yearecho.common.recipe.LongTubeRecipe;
import top.ctnstudio.yearecho.world.item.firecracker.SparklerItem;
import top.ctnstudio.yearecho.world.entity.firework.PlacedSparkler;
import net.minecraft.world.entity.Display.ItemDisplay;
import net.minecraft.core.Direction;
import net.minecraft.world.level.GameType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.api.firework.BloomPattern;
import top.ctnstudio.yearecho.api.firework.FireworkProgram.Shot;
import top.ctnstudio.yearecho.api.firework.FireworkProgram;
import top.ctnstudio.yearecho.common.firework.ShowEditing;
import top.ctnstudio.yearecho.common.firework.ShowPayload;
import top.ctnstudio.yearecho.common.firework.WorkbenchOrder;
import top.ctnstudio.yearecho.common.firework.WorkbenchRules;
import top.ctnstudio.yearecho.common.firework.ShowItems;
import top.ctnstudio.yearecho.common.firework.ShowRocketFlight;
import top.ctnstudio.yearecho.common.gameplay.firecracker.fuse.FuseState;
import top.ctnstudio.yearecho.common.gameplay.placement.PropPlacement;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.util.collision.EntityContactBoxes;
import top.ctnstudio.yearecho.world.block.firework.ShowBlock;
import top.ctnstudio.yearecho.world.entity.firework.FirecrackerChainEntity;
import top.ctnstudio.yearecho.world.entity.firework.FireworkCarrierEntity;
import top.ctnstudio.yearecho.world.entity.firework.FireworkRack;
import top.ctnstudio.yearecho.world.entity.firework.FireworkTubeEntity;
import top.ctnstudio.yearecho.world.entity.firework.LargeFireworkTubeEntity;
import top.ctnstudio.yearecho.world.item.firecracker.FirecrackerChainItem;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

final class SalvoChecks {
	private static void checkSavedSalvo(GameTestHelper helper, Player player, BlockPos pos, int interval) {
		var level = helper.getLevel();
		var stack = new ItemStack(YearEchoItems.FIREWORK_TUBE_NORMAL.get());
		if (interval != 20) {
			ShowItems.write(stack, new FireworkProgram(3, interval, Collections.nCopies(4, Shot.festival())).encode());
		}
		ShowItems.progress(stack, 1);
		var tube = (FireworkTubeEntity) PropPlacement.create(level, stack, player);
		tube.setPos(pos.getCenter());
		tube.ignite(null);
		var saved = TestEntityData.save(tube);
		var state = saved.getCompoundOrEmpty("firework_carrier_entity");
		int total = interval == 20 ? FireworkTubeEntity.DEFAULT_FUSE_TICKS : 3;
		helper.assertTrue(state.getIntOr("FuseTotalTicks", -1) == total && tube.fuseRemainingRatio(0.5F) == (total - 0.5F) / total,
				"Incorrect initial fuse duration or interpolation");
		saved.getCompoundOrEmpty("festival_firework_entity").putInt("FuseTicks", 0);
		state.putInt("ShowWait", interval);
		TestEntityData.load(tube, saved);
		helper.assertTrue(tube.getFuseTotalTicks() == total && tube.shouldHideFuse() && tube.fuseRemainingRatio(0) == 0,
				"Burned fuse reappeared during a saved salvo");
		for (int tick = 1; tick <= 3 * interval; tick++) {
			tube.tick();
			var rockets = level.getEntitiesOfClass(FireworkRocketEntity.class, new AABB(pos).inflate(3));
			helper.assertTrue(rockets.size() == (tick % interval == 0 ? 1 : 0), "Saved interval " + interval + " at " + tick);
			for (var rocket : rockets) {
				rocket.discard();
			}
			if (tick == interval + 2) {
				TestEntityData.load(tube, TestEntityData.save(tube));
			}
		}
		helper.assertTrue(tube.isSpentTube(), "Saved salvo did not finish");
	}

	private static void checkRocketEvents(GameTestHelper helper, FireworkProgram program) {
		var level = helper.getLevel();
		var stack = new ItemStack(Items.FIREWORK_ROCKET);
		ShowItems.apply(stack, program);
		var origin = helper.absolutePos(new BlockPos(0, 32, 0)).getCenter();
		var rocket = new FireworkRocketEntity(level, stack, origin.x, origin.y, origin.z, true);
		ShowRocketFlight.begin(rocket, program, 0, false);
		helper.assertTrue(ShowRocketFlight.ignoresBlock(rocket), "Timed shot triggered a block");
		rocket.setPos(origin.add(0, 1, 0));
		helper.assertTrue(!ShowRocketFlight.takeLaunch(level, origin)
				&& ShowRocketFlight.takeLaunch(level, rocket.position())
				&& !ShowRocketFlight.takeLaunch(level, rocket.position()), "Wrong launch sound source or count");
		ShowRocketFlight.begin(rocket, program, 1, true);
		helper.assertTrue(!ShowRocketFlight.ignoresBlock(rocket), "Attached rocket ignored a block");
		var impact = new FireworkProgram(1, program.interval(), List.of(program.shot(2)));
		rocket.setSilent(true);
		ShowRocketFlight.begin(rocket, impact, 0, false);
		helper.assertTrue(!ShowRocketFlight.ignoresBlock(rocket) && !ShowRocketFlight.takeLaunch(level, rocket.position()),
				"Impact shot or silent salvo state lost");
	}

	private static void checkPlayerShot(GameTestHelper helper, Player player, ItemStack stack, long due, int shot) {
		var level = helper.getLevel();
		var candle = YearEchoItems.FIREWORK_TUBE_LONG.get();
		var fuse = stack.get(YearEchoDataComponents.FUSE.get());
		var consumed = new HashSet<UUID>();
		var bursts = new ArrayList<Runnable>();
		helper.assertTrue(fuse != null && fuse.deadline() == due && !candle.tickSalvo(level, player, stack, due - 1, consumed, bursts),
				"Wrong deadline for long tube shot " + shot);
		helper.assertTrue(candle.tickSalvo(level, player, stack, due, consumed, bursts) && ShowItems.progress(stack) == shot
				&& !candle.tickSalvo(level, player, stack, due, consumed, bursts), "Wrong long tube progress at shot " + shot);
		var rockets = level.getEntitiesOfClass(FireworkRocketEntity.class, player.getBoundingBox().inflate(3));
		helper.assertTrue(rockets.size() == 1, "Expected a single rocket per shot");
		var rocket = rockets.get(0);
		var program = FireworkProgram.decode(ShowItems.data(stack));
		if (program != null) {
			var payload = FireworkProgram.decode(ShowItems.data(rocket.getItem()));
			helper.assertTrue(payload != null && payload.shot(0).equals(program.shot(shot - 1)), "Wrong shot loaded from program");
		}
		helper.assertTrue(bursts.isEmpty() && rocket.getDeltaMovement().dot(player.getLookAngle()) > 0.9,
				"Held shot did not follow the player aim");
		rocket.discard();
	}

	private static void checkPlayerSalvo(GameTestHelper helper, Player player, BlockPos rack) {
		var level = helper.getLevel();
		long now = FuseState.now(level);
		var main = InteractionHand.MAIN_HAND;
		var off = InteractionHand.OFF_HAND;
		var candle = YearEchoItems.FIREWORK_TUBE_LONG.get();
		player.setItemInHand(main, new ItemStack(candle));
		player.setItemInHand(off, ItemStack.EMPTY);
		candle.use(level, player, main);
		helper.assertTrue(!player.getMainHandItem().has(YearEchoDataComponents.FUSE.get()), "Long tube lit without an igniter");
		player.setItemInHand(off, new ItemStack(Items.FIRE_CHARGE, 2));
		candle.use(level, player, main);
		candle.use(level, player, main);
		helper.assertTrue(!player.isUsingItem() && player.getOffhandItem().getCount() == 1, "Long tube consumed a second igniter");
		var lit = player.getMainHandItem();
		checkPlayerShot(helper, player, lit, now + 16, 1);
		player.setItemInHand(main, player.getOffhandItem());
		player.setItemInHand(off, lit);
		checkPlayerShot(helper, player, player.getOffhandItem(), now + 36, 2);
		checkPlayerShot(helper, player, lit, now + 56, 3);
		checkPlayerShot(helper, player, lit, now + 76, 4);
		player.setItemInHand(off, player.getMainHandItem());
		player.setItemInHand(main, lit);
		checkPlayerShot(helper, player, player.getMainHandItem(), now + 96, 5);
		checkPlayerShot(helper, player, player.getMainHandItem(), now + 116, 6);
		candle.use(level, player, main);
		helper.assertTrue(ShowItems.isSpentTube(lit) && !lit.has(YearEchoDataComponents.FUSE.get())
				&& player.getOffhandItem().getCount() == 1, "Spent tube lost its shell or used an igniter");

		var partial = new ItemStack(candle);
		ShowItems.progress(partial, 2);
		var shots = new ArrayList<>(Collections.nCopies(6, Shot.festival()));
		shots.set(2, new Shot(FireworkProgram.Shape.RING, 0x112233, 0x445566, -1, false, true, 2, 10, 12, 64, 32,
				FireworkProgram.Trigger.IMPACT, FireworkProgram.Action.BLOOM, 0L));
		var program = new FireworkProgram(3, 5, shots);
		checkRocketEvents(helper, program);
		ShowItems.apply(partial, program);
		player.setItemInHand(main, player.getOffhandItem());
		player.setItemInHand(off, partial);
		candle.use(level, player, off);
		lit = player.getOffhandItem();
		checkPlayerShot(helper, player, lit, now + 16, 3);
		player.setItemInHand(off, ItemStack.EMPTY);
		player.setItemInHand(main, lit);
		var next = lit.get(YearEchoDataComponents.FUSE.get());
		helper.assertTrue(next != null && next.deadline() == now + 36, "Long tube ignored fixed interval");
		lit.set(YearEchoDataComponents.FUSE.get(), next.withRemaining(now, 2));
		var stored = lit.copy();
		ShowBlock.interact(level, rack, player, main);
		var mounted = level.getEntitiesOfClass(FireworkTubeEntity.class, new AABB(rack).inflate(2), tube -> tube.onRack(rack));
		helper.assertTrue(mounted.size() == 1 && player.getMainHandItem().isEmpty(), "Lit tube duplicated on the rack");
		var tube = mounted.get(0);
		tube.tick();
		var recovered = tube.recoveryStack();
		helper.assertTrue(tube.isIgnited() && tube.getFuseTicks() == 0 && ShowItems.progress(recovered) == 3
						&& !recovered.has(YearEchoDataComponents.FUSE.get()) && ShowItems.data(recovered).equals(program.encode()),
				"Rack restarted the fuse or lost the loaded program");
		TestEntityData.load(tube, TestEntityData.save(tube));
		tube.tick();
		helper.assertTrue(ShowItems.progress(tube.recoveryStack()) == 4, "Rack lost the remaining interval on reload");
		player.getInventory().setItem(9, stored);
		var consumed = new HashSet<UUID>();
		helper.assertTrue(!stored.isEmpty() && candle.tickSalvo(level, player, stored, now, consumed, new ArrayList<>())
				&& stored.isEmpty(), "Stowed long tube was not transferred");
		helper.assertTrue(!candle.tickSalvo(level, player, stored, now, consumed, new ArrayList<>()), "Repeated transfer");
		var fallen = level.getEntitiesOfClass(FireworkTubeEntity.class, player.getBoundingBox().inflate(2),
				item -> item.isLongTube() && !item.mounted() && item.isIgnited());
		helper.assertTrue(fallen.size() == 1 && ShowItems.progress(fallen.get(0).recoveryStack()) == 3,
				"Stowed tube lost its remaining shots");
		var dropped = fallen.get(0);
		dropped.tick();
		helper.assertTrue(ShowItems.progress(dropped.recoveryStack()) == 3, "Stowed tube skipped the delay");
		dropped.tick();
		helper.assertTrue(ShowItems.progress(dropped.recoveryStack()) == 4, "Stowed tube failed to resume");
		dropped.discard();
		tube.discard();
		for (var launch : level.getEntitiesOfClass(FireworkRocketEntity.class, new AABB(rack).inflate(3))) {
			launch.discard();
		}
	}

	private static void checkHeldChain(GameTestHelper helper, Player player) {
		HeldIgnitionChecks.run(helper, player);
		var level = helper.getLevel();
		var hand = InteractionHand.MAIN_HAND;
		var held = new ItemStack(YearEchoItems.FIRECRACKER_CHAIN.get());
		player.setItemInHand(hand, held);
		player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.FIRE_CHARGE));
		var before = player.getDeltaMovement();
		float initialHealth = player.getHealth();
		held.use(level, player, hand);
		held = player.getMainHandItem();
		for (int tick = 0; tick <= 46; tick++) {
			FirecrackerChainEntity.tickHeld(level, player, held, FuseState.now(level) + tick);
			helper.assertTrue(tick == 46 ? held.isEmpty() : FirecrackerChainItem.popped(held) == 1 + tick / 2,
					"Incorrect held pop at tick " + tick);
			helper.assertTrue(player.getHealth() == initialHealth && player.getDeltaMovement().equals(before),
					"Hand-held chain applied blast impact");
		}
	}

	static void run(GameTestHelper helper, Player player, BlockPos pos) {
		checkChainAndRecipes(helper, player, pos);
		helper.assertTrue(FireworkProgram.decode("v1;1;0;" + Shot.festival().encode()) == null, "Invalid interval accepted");
		helper.assertTrue(FireworkProgram.DEFAULT_INTERVAL == 20, "Expected one second between shots");
		checkSavedSalvo(helper, player, pos, 20);
		checkSavedSalvo(helper, player, pos, 5);
		checkTubeLifecycle(helper, player, pos);
		checkRackCycle(helper, player, pos);
	}

	static void fixtures(GameTestHelper helper) {
		var anchor = new BlockPos(0, 40, 0);
		PropPhysicsGameTests.inTickingArea(helper, anchor, 3, 3, () -> {
			var player = helper.makeMockPlayer(GameType.SURVIVAL);
			var pos = helper.absolutePos(anchor);
			player.setPos(pos.getCenter().add(2, 0, 0));
			checkRackCycle(helper, player, pos);
			helper.succeed();
		});
	}

	private static void checkRackCycle(GameTestHelper helper, Player player, BlockPos pos) {
		var level = helper.getLevel();
		checkWorkbenchAndRack(helper, player, pos);
		var hand = InteractionHand.MAIN_HAND;
		player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
		player.setItemInHand(hand, new ItemStack(YearEchoItems.FIREWORK_TUBE_LARGE.get()));
		ShowBlock.interact(level, pos, player, hand);
		var large = level.getEntitiesOfClass(LargeFireworkTubeEntity.class, new AABB(pos).inflate(3)).get(0);
		helper.assertTrue(!player.startRiding(large), "Large tube still rideable");
		level.setBlockAndUpdate(pos.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
		large.tick();
		helper.assertTrue(large.isIgnited() && large.carriedBasin() == null, "Rack redstone did not start the salvo");
		int remaining = large.getFuseTicks() + 7 * FireworkProgram.DEFAULT_INTERVAL + 5;
		for (int tick = 0; tick < remaining; tick++) {
			large.tick();
		}
		helper.assertTrue(large.onRack(pos) && !large.isRemoved() && !large.isIgnited() && large.isSpentTube(),
				"Powered rack did not retain an empty tube");
		var launches = level.getEntitiesOfClass(FireworkRocketEntity.class, new AABB(pos).inflate(5));
		helper.assertTrue(launches.size() == 8, "Powered rack repeated the salvo");
		for (var launch : launches) {
			launch.discard();
		}
		ShowBlock.interact(level, pos, player, hand);
		boolean foundEmpty = false;
		for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
			ItemStack recoveredTube = player.getInventory().getItem(slot);
			if (ShowItems.progress(recoveredTube) == 8) {
				foundEmpty = true;
			}
		}
		helper.assertTrue(large.isRemoved() && foundEmpty, "Unloading the rack lost the spent tube");
		level.setBlockAndUpdate(pos.below(), Blocks.AIR.defaultBlockState());
		level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
	}

	static void stringBursts(GameTestHelper helper) {
		var origin = new BlockPos(0, 40, 0);
		PropPhysicsGameTests.inTickingArea(helper, origin, 3, 3, () ->
				checkStringBursts(helper, helper.makeMockPlayer(GameType.SURVIVAL), helper.absolutePos(origin)));
	}

	private static void checkStringBursts(GameTestHelper helper, Player player, BlockPos pos) {
		var level = helper.getLevel();
		var chain = (FirecrackerChainEntity) PropPlacement.create(level,
				new ItemStack(YearEchoItems.FIRECRACKER_CHAIN.get()), player);
		chain.setPos(pos.getBottomCenter());
		var box = chain.localContactBounds();
		var sections = EntityContactBoxes.at(chain).parts();
		helper.assertTrue(sections.size() == 6 && FirecrackerChainEntity.PER_SECTION == 4
						&& sections.stream().allMatch(part -> Math.abs(part.halfExtents().y - 1.0 / 12) < 1e-6),
				"Expected six physical sections of four crackers each");
		helper.assertTrue(box.getXsize() == 0.5 && box.getYsize() == 1 && box.getZsize() == 0.5,
				"Incorrect chain collision box");
		var anchor = pos.above();
		helper.assertTrue(level.getBlockState(anchor).isAir(), "String anchor needs clear space");
		level.setBlockAndUpdate(anchor, Blocks.STONE.defaultBlockState());
		var target = new ArmorStand(level, pos.getX() + 1.5, pos.getY(), pos.getZ() + 0.5);
		target.setNoGravity(true);
		helper.assertTrue(level.addFreshEntity(target), "Could not add chain knockback target");
		helper.assertTrue(level.addFreshEntity(chain), "Could not add chain");
		helper.assertTrue(chain.attachToBlock(anchor, anchor.getBottomCenter(), Direction.DOWN), "Chain did not hang");
		float health = target.getHealth();
		chain.ignite(level, player.getUUID());

		// The rope solver runs the burst after entity motion at the end of each server tick.
		var sequence = helper.startSequence();
		for (int frame = 1; frame <= 48; frame++) {
			int tick = frame;
			sequence.thenExecuteAfter(1, () -> {
				helper.assertTrue(chain.getPoppedCount() == tick / 2 && chain.isRemoved() == (tick == 48),
						"Unexpected chain progress at tick " + tick + ": " + chain.getPoppedCount());
				if (tick == 1) {
					helper.assertTrue(chain.isGlued() && target.getDeltaMovement().equals(Vec3.ZERO), "Early chain push");
				}
				if (tick == 2) {
					var motion = target.getDeltaMovement();
					helper.assertTrue(chain.isGlued() && motion.x > 0 && motion.length() < 0.1,
							"Expected a small outward chain push, got " + motion);
					helper.assertTrue(target.getHealth() == health, "Chain caused damage");
					target.discard();
				}
			});
		}
		sequence.thenExecute(() -> level.removeBlock(anchor, false)).thenSucceed();
	}

	private static void checkChainAndRecipes(GameTestHelper helper, Player player, BlockPos pos) {
		var level = helper.getLevel();
		checkHeldChain(helper, player);
		var recipes = level.getServer().getRecipeManager();
		for (String name : List.of("firework_rocket", "firework_rocket_simple", "firework_star", "firework_star_fade")) {
			helper.assertTrue(recipes.byKey(ResourceKey.create(Registries.RECIPE, Identifier.withDefaultNamespace(name))).isPresent(), "Missing vanilla recipe: " + name);
		}
		helper.assertTrue(recipes.byKey(ResourceKey.create(Registries.RECIPE, YearEcho.id("firework_inheritance"))).isEmpty(), "Legacy tube assembly is still registered");

		for (BlockPos cell : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(2, 3, 1))) {
			level.setBlockAndUpdate(cell, Blocks.AIR.defaultBlockState());
		}
		player.setShiftKeyDown(false);
		player.setPos(pos.getCenter().add(2, 0, 0));
		for (var shape : FireworkProgram.Shape.values()) {
			var shot = new Shot(shape, 0x123456, 0xffa040, 0x111111, true, true, 3, 20, 12, 64, 30,
					FireworkProgram.Trigger.TIMER, FireworkProgram.Action.BLOOM, -1L);
			var standard = new Shot(shape, 0xffffff, 0xffff00, -1, false, false, 1, 10, 10, 96, 40,
					FireworkProgram.Trigger.TIMER, FireworkProgram.Action.BLOOM, 0L);
			helper.assertTrue(standard.usesVanillaBloom() == (shape.ordinal() < 5) && !shot.usesVanillaBloom(), "Wrong bloom route: " + shape);
			for (int point = 0; point < BloomPattern.pointCount(standard); point++) {
				helper.assertTrue(Double.isFinite(BloomPattern.point(standard, point, 0.8).lengthSqr()), "Invalid preview: " + shape);
			}
			var test = new FireworkProgram(10, 5, Collections.nCopies(8, shot));
			helper.assertTrue(FireworkProgram.decode(test.encode()).shot(7).equals(shot), "Shot round trip " + shape);
			for (int index = 0; index < shot.density(); index++) {
				helper.assertTrue(Double.isFinite(BloomPattern.point(shot, index, 0.75).lengthSqr()), "Invalid bloom " + shape);
			}
		}
	}

	private static void checkTubeLifecycle(GameTestHelper helper, Player player, BlockPos pos) {
		var level = helper.getLevel();
		for (var item : List.of(YearEchoItems.FIREWORK_TUBE_NORMAL.get(), YearEchoItems.FIREWORK_TUBE_LARGE.get(), YearEchoItems.FIREWORK_TUBE_LONG.get())) {
			var stack = new ItemStack(item);
			int count = stack.is(YearEchoItems.FIREWORK_TUBE_LARGE.get()) ? 8 : stack.is(YearEchoItems.FIREWORK_TUBE_LONG.get()) ? 6 : 4;
			helper.assertTrue(ShowItems.count(stack) == count, "Bad capacity");
			var wired = (FireworkCarrierEntity) PropPlacement.create(level, stack, player);
			wired.setPos(pos.getCenter());
			wired.igniteFromWire(player.getUUID());
			helper.assertTrue(wired.getFuseTotalTicks() == 1 && !wired.shouldHideFuse(), "Incorrect wire fuse");
			wired.tick();
			helper.assertTrue(ShowItems.progress(wired.recoveryStack()) == 1, "Wire delayed the first shot");
			for (var rocket : level.getEntitiesOfClass(FireworkRocketEntity.class, new AABB(pos).inflate(3))) {
				rocket.discard();
			}
			var tube = (FireworkCarrierEntity) PropPlacement.create(level, stack, player);
			tube.setPos(pos.getCenter());
			if (tube instanceof FireworkTubeEntity normal) {
				normal.ignite(null);
			}
			if (tube instanceof LargeFireworkTubeEntity large) {
				large.ignite(null);
			}
			int fuse = tube.getFuseTicks();
			int seen = 0;
			var ports = new HashSet<Vec3>();
			for (int tick = 1; tick <= fuse + (count - 1) * FireworkProgram.DEFAULT_INTERVAL; tick++) {
				var mouth = tube.launchPosition(1.0F);
				var center = tube.mouthPosition();
				helper.assertTrue(center.x == tube.getX() && center.z == tube.getZ() && center.y == mouth.y,
						"Ready spark left the center of the tube");
				tube.tick();
				helper.assertTrue(tube.shouldHideFuse() == (tick >= fuse), "Fuse visibility at tick " + tick);
				var spawned = level.getEntitiesOfClass(FireworkRocketEntity.class, new AABB(pos).inflate(3));
				int expected = tick >= fuse && (tick - fuse) % FireworkProgram.DEFAULT_INTERVAL == 0 ? 1 : 0;
				helper.assertTrue(spawned.size() == expected, "Wrong volley at tick " + tick + " for " + item);
				for (var rocket : spawned) {
					helper.assertTrue(mouth.equals(rocket.position()), "Shot missed the selected launch port");
					helper.assertTrue(ports.add(rocket.position()), "Repeated launch position at shot " + seen);
					helper.assertTrue(rocket.getItem().has(YearEchoDataComponents.TUBE_LAUNCH.get()), "Missing tube-only launch marker");
					var colors = ShowItems.initial(rocket.getItem());
					helper.assertTrue(colors.primary() == FireworkProgram.RED && colors.secondary() == FireworkProgram.GOLD, "Default colors lost");
					rocket.discard();
					seen++;
				}
				helper.assertTrue(tube.position().distanceToSqr(pos.getCenter()) < 0.001, "Ground tube moved");
				if (tick == fuse + 2) {
					var restored = (FireworkCarrierEntity) PropPlacement.create(level, stack, player);
					TestEntityData.load(restored, TestEntityData.save(tube));
					tube = restored;
				}
			}
			helper.assertTrue(seen == count && !tube.isRemoved() && !tube.isIgnited()
					&& ShowItems.isSpentTube(tube.recoveryStack()), "Expected a spent tube after the last shot");
			var empty = (FireworkCarrierEntity) PropPlacement.create(level, stack, player);
			TestEntityData.load(empty, TestEntityData.save(tube));
			empty.armChainFuse(level, player.getUUID(), 0);
			helper.assertTrue(empty.isSpentTube() && !empty.isIgnited() && empty.shouldHideFuse()
					&& empty.fuseRemainingRatio(0) == 0 && ShowItems.progress(empty.recoveryStack()) == count,
					"Spent tube lost its state on reload or chain ignition");
		}
	}

	private static void checkWorkbenchAndRack(GameTestHelper helper, Player player, BlockPos pos) {
		var level = helper.getLevel();
		level.setBlockAndUpdate(pos, YearEchoBlocks.FIREWORK_WORKBENCH.get().defaultBlockState());
		var rocket = new ItemStack(Items.FIREWORK_ROCKET);
		var firstStar = ShowItems.effects(Shot.festival()).explosions().get(0);
		var stars = new Fireworks(3, List.of(firstStar, firstStar));
		rocket.set(DataComponents.FIREWORKS, stars);
		player.setItemInHand(InteractionHand.MAIN_HAND, rocket);
		String data = new FireworkProgram(3, 5, List.of(Shot.festival())).encode();
		ShowEditing.save(player, new ShowPayload(player.containerMenu.containerId, ShowEditing.revision(rocket), false, data));
		helper.assertTrue(ShowItems.data(rocket).isEmpty(), "Accepted a claim outside the workbench");
		var order = WorkbenchOrder.quote(rocket, data, WorkbenchRules.DEFAULTS);
		helper.assertTrue(order != null && ShowItems.data(order.result()).equals(data), "Invalid output preview");
		helper.assertTrue(ShowItems.inherited(order.result()).explosions().size() == 2, "Workbench removed second star");
		helper.assertTrue(ShowItems.data(rocket).isEmpty(), "Preview changed input");
		for (var entry : YearEchoBlocks.BLOCKS.getEntries()) {
			helper.assertTrue(entry.get().asItem() != Items.AIR, "No pick source for " + entry.getId());
		}
		helper.assertTrue(YearEchoBlocks.WOODEN_BOWL.get().asItem() == Items.BOWL
				&& YearEchoBlocks.DUSTPAN.get().asItem() == YearEchoItems.DUSTPAN.get(), "Wrong kitchen pick source");
		for (var item : List.of(Items.FIREWORK_ROCKET, YearEchoItems.FIREWORK_TUBE_NORMAL.get(), YearEchoItems.FIREWORK_TUBE_LARGE.get(), YearEchoItems.FIREWORK_TUBE_LONG.get())) {
			var stack = new ItemStack(item, 2);
			stack.set(DataComponents.CUSTOM_NAME, Component.literal("Sample"));
			stack.set(DataComponents.FIREWORKS, stars);
			ShowItems.apply(stack, new FireworkProgram(3, 5, Collections.nCopies(ShowItems.count(stack), Shot.festival())));
			if (item != Items.FIREWORK_ROCKET) {
				ShowItems.progress(stack, 2);
			}
			var original = (FireworkCarrierEntity) PropPlacement.create(level, stack, player);
			original.setWaterproof(true);
			var restored = (FireworkCarrierEntity) PropPlacement.create(level, new ItemStack(item), player);
			TestEntityData.load(restored, TestEntityData.save(original));
			var remote = (FireworkCarrierEntity) PropPlacement.create(level, new ItemStack(item), player);
			remote.getEntityData().assignValues(restored.getEntityData().getNonDefaultValues());
			var picked = remote.getPickResult();
			helper.assertTrue(picked != null && picked.getCount() == 1 && picked.is(item)
							&& ShowItems.inherited(picked).explosions().size() == 2 && ShowItems.progress(picked) == 0
							&& picked.getHoverName().getString().equals("Sample") && ShowItems.data(picked).equals(ShowItems.data(stack)),
					"Pick lost appearance or copied progress: " + item);
			restored.setWaterproof(false);
			helper.assertTrue(ItemStack.isSameItemSameComponents(stack, restored.recoveryStack()), "Stale coating in recovered stack");
		}
		level.setBlockAndUpdate(pos, YearEchoBlocks.FIREWORK_RACK.get().defaultBlockState());
		var configured = order.result().copy();
		player.setItemInHand(InteractionHand.MAIN_HAND, configured);
		ShowBlock.interact(level, pos, player, InteractionHand.MAIN_HAND);
		var mounted = level.getEntitiesOfClass(FireworkCarrierEntity.class, new AABB(pos).inflate(2), holder -> holder.onRack(pos));
		helper.assertTrue(mounted.size() == 1 && configured.isEmpty(), "Rack did not load: " + mounted.size() + " / " + rocket + " / " + level.getBlockState(pos.above()));
		var holder = mounted.get(0);
		checkRackCapacity(helper, player, pos, holder);
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		player.setShiftKeyDown(true);
		ShowBlock.interact(level, pos, player, InteractionHand.MAIN_HAND);
		helper.assertTrue(holder.getPhysicsRotation(1.0F).transformUnitPositiveY(new Vector3f()).x > 0.4F, "Rack did not turn");
		player.setShiftKeyDown(false);
		ShowBlock.interact(level, pos, player, InteractionHand.MAIN_HAND);
		int recovered = 0;
		for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
			if (ShowItems.data(player.getInventory().getItem(slot)).equals(data)) {
				recovered++;
			}
		}
		helper.assertTrue(holder.isRemoved() && recovered == 1, "Rack did not return a single configured rocket");
		var standalone = (FireworkTubeEntity) PropPlacement.create(level, holder.recoveryStack(), player);
		standalone.mount(pos, new Vec3(0, 1, 0));
		helper.assertTrue(standalone.rackScale() == 1, "Physical rocket inherited a tube scale");
		standalone.ignite(null);
		int fuseTicks = standalone.getFuseTicks();
		helper.assertTrue(fuseTicks == 10, "Rocket rack delay must be ten ticks");
		for (int tick = 0; tick < fuseTicks; tick++) {
			standalone.tick();
		}
		helper.assertTrue(!standalone.isRemoved() && !standalone.mounted() && !standalone.isSalvo()
				&& standalone.getDeltaMovement().y > 0.9, "Programmed rocket did not detach and launch");
		helper.assertTrue(level.getEntitiesOfClass(FireworkRocketEntity.class, new AABB(pos).inflate(3)).isEmpty(),
				"Physical rocket spawned a second projectile");
		standalone.tick();
		helper.assertTrue(standalone.getFlightTicks() == 1 && standalone.getY() > pos.getY() + 1, "Physical rocket did not fly");
		standalone.discard();
		checkPlayerSalvo(helper, player, pos);
		checkRocketRows(helper, player);
		checkInvalidRack(helper, player, pos);
		checkMixedRack(helper, player, pos);
		RackGeometryChecks.run(helper, player, pos);
		checkPlacedSparkler(helper, player, pos.above());
	}

	private static void checkInvalidRack(GameTestHelper helper, Player player, BlockPos pos) {
		var level = helper.getLevel();
		var original = level.getBlockState(pos);
		var hand = InteractionHand.MAIN_HAND;
		var saved = player.getItemInHand(hand);
		boolean shifting = player.isShiftKeyDown();
		var item = new ItemStack(YearEchoItems.FIREWORK_TUBE_LONG.get());
		ShowItems.progress(item, 2);
		var probe = (FireworkTubeEntity) PropPlacement.create(level, item, player);
		var area = new AABB(pos).inflate(3);
		var rockets = level.getEntitiesOfClass(FireworkRocketEntity.class, area).size();
		FireworkCarrierEntity tube = null;
		try {
			level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
			player.setItemInHand(hand, item);
			probe.mount(pos, new Vec3(0, 1, 0));
			helper.assertTrue(!probe.mounted() && !FireworkRack.install(level, pos, player, probe)
					&& !ShowBlock.interact(level, pos, player, hand) && player.getMainHandItem().getCount() == 1
					&& ShowItems.progress(player.getMainHandItem()) == 2, "Missing rack accepted a tube");
			level.setBlockAndUpdate(pos, original);
			ShowBlock.interact(level, pos, player, hand);
			var loads = FireworkRack.loads(level, pos);
			helper.assertTrue(loads.size() == 1 && player.getMainHandItem().isEmpty(), "Rack transfer was not unique");
			tube = loads.get(0);
			var full = EntityContactBoxes.at(probe).halfExtents();
			helper.assertTrue(tube.rackScale() < 1 && EntityContactBoxes.at(tube).halfExtents()
					.distanceToSqr(full.scale(1.0 / 3)) < 1E-6, "Mounted long tube retained full size");
			level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
			helper.assertTrue(FireworkRack.loads(level, pos).isEmpty(), "Removed rack retained its queue");
			player.setShiftKeyDown(true);
			tube.interact(player, hand, Vec3.ZERO);
			helper.assertTrue(tube.rackScale() == 1 && EntityContactBoxes.at(tube).halfExtents().equals(full)
					&& tube.getBoundingBox().getYsize() == probe.getBoundingBox().getYsize(), "Removed rack left a scaled tube");
			helper.assertTrue(!tube.mounted() && !tube.isRemoved() && !tube.isIgnited()
					&& ShowItems.progress(tube.recoveryStack()) == 2, "Stale rack lost or launched the load");
			tube.tick();
			helper.assertTrue(!tube.isIgnited() && ShowItems.progress(tube.recoveryStack()) == 2
					&& level.getEntitiesOfClass(FireworkRocketEntity.class, area).size() == rockets, "Unexpected second salvo");
		} finally {
			player.setShiftKeyDown(shifting);
			player.setItemInHand(hand, saved);
			probe.discard();
			if (tube != null) {
				tube.discard();
			}
			level.setBlockAndUpdate(pos, original);
		}
	}

	private static void checkRackCapacity(GameTestHelper helper, Player player, BlockPos pos, FireworkCarrierEntity holder) {
		var level = helper.getLevel();
		var hand = InteractionHand.MAIN_HAND;
		var spare = new ItemStack(Items.FIREWORK_ROCKET, 3);
		player.setItemInHand(hand, spare);
		ShowBlock.interact(level, pos, player, hand);
		helper.assertTrue(spare.getCount() == 2 && holder.onRack(pos), "Second rocket displaced the first load");
		ShowBlock.interact(level, pos, player, hand);
		helper.assertTrue(spare.getCount() == 1, "Third rocket did not fill the rack");
		ShowBlock.interact(level, pos, player, hand);
		var loads = FireworkRack.loads(level, pos);
		helper.assertTrue(spare.getCount() == 1 && loads.size() == 3 && loads.get(0) == holder,
				"Occupied rack consumed another rocket");
		checkRackPositions(helper, pos, Direction.NORTH, loads);
		loads.get(1).discard();
		loads.get(2).discard();
	}

	private static void checkRackPositions(GameTestHelper helper, BlockPos pos, Direction facing, List<FireworkCarrierEntity> loads) {
		// The top of the beam is at nine model pixels. Only the middle load sits on its center.
		var center = pos.getBottomCenter().add(0, 9.0 / 16, 0);
		var right = facing.getClockWise();
		var axis = new Vec3(right.getStepX(), 0, right.getStepZ());
		var first = loads.get(0);
		var middle = loads.get(1);
		var last = loads.get(2);
		helper.assertTrue(first.rackSlot() == 0 && middle.rackSlot() == 1 && last.rackSlot() == 2,
				"Incorrect rack order for " + facing);
		helper.assertTrue(middle.position().distanceToSqr(center) < 1E-6, "Rack load is off center for " + facing);
		var near = first.position().subtract(center);
		var far = last.position().subtract(center);
		helper.assertTrue(near.dot(axis) > 0 && near.lengthSqr() < 0.25 && near.cross(axis).lengthSqr() < 1E-6
				&& near.add(far).lengthSqr() < 1E-6, "Side loads missed the beam for " + facing);
		helper.assertTrue(!first.getBoundingBox().intersects(middle.getBoundingBox())
				&& !middle.getBoundingBox().intersects(last.getBoundingBox()), "Rack loads overlap for " + facing);
	}

	private static void checkMixedRack(GameTestHelper helper, Player player, BlockPos pos) {
		var level = helper.getLevel();
		var original = level.getBlockState(pos);
		try {
			for (var facing : Direction.Plane.HORIZONTAL) {
				level.setBlockAndUpdate(pos, original.setValue(BlockStateProperties.HORIZONTAL_FACING, facing));
				checkRackLaunch(helper, player, pos, facing);
			}
		} finally {
			level.setBlockAndUpdate(pos, original);
		}
	}

	private static void checkRackLaunch(GameTestHelper helper, Player player, BlockPos pos, Direction facing) {
		var level = helper.getLevel();
		var hand = InteractionHand.MAIN_HAND;
		for (var item : List.of(Items.FIREWORK_ROCKET, YearEchoItems.FIREWORK_TUBE_LONG.get(),
				YearEchoItems.SKY_MONKEY.get(), Items.FIREWORK_ROCKET)) {
			player.setItemInHand(hand, new ItemStack(item));
			ShowBlock.interact(level, pos, player, hand);
		}
		var below = level.getBlockState(pos.below());
		var loads = FireworkRack.loads(level, pos);
		helper.assertTrue(loads.size() == 3 && player.getMainHandItem().getCount() == 1, "Rack overflow lost the fourth load");
		checkRackPositions(helper, pos, facing, loads);
		var origin = loads.get(0).position();
		level.setBlockAndUpdate(pos.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
		for (var load : loads) {
			load.tick();
		}
		helper.assertTrue(loads.get(0).isIgnited() && !loads.get(1).isIgnited() && !loads.get(2).isIgnited(),
				"Redstone started more than the first fuse");
		for (int tick = 1; tick < 10; tick++) {
			loads.get(0).tick();
		}
		helper.assertTrue(!loads.get(0).mounted() && loads.get(1).isIgnited() && !loads.get(2).isIgnited(),
				"Rack failed to pass the flame after departure");
		helper.assertTrue(loads.get(0).position().distanceToSqr(origin) < 1E-6 && loads.get(0).getDeltaMovement().y > 0,
				"Rocket moved away from its slot before launch for " + facing);
		checkMountedShot(helper, pos, loads.get(1));
		level.setBlockAndUpdate(pos.below(), below);
		for (var load : loads) {
			load.discard();
		}
		player.setItemInHand(hand, ItemStack.EMPTY);
	}

	private static void checkMountedShot(GameTestHelper helper, BlockPos pos, FireworkCarrierEntity tube) {
		// The mounted long tube and its first half-pixel port offset are both at one third scale.
		var mouth = pos.getBottomCenter().add(0, (9 + 6) / 16.0, 0);
		var firstShot = mouth.add(1.0 / 96, 0, 0);
		helper.assertTrue(tube.mouthPosition().distanceToSqr(mouth) < 1E-6, "Rack changed the long tube axis");
		int fuse = tube.getFuseTicks();
		helper.assertTrue(fuse == 16, "Rack skipped the second fuse");
		for (int tick = 0; tick < fuse; tick++) {
			tube.tick();
		}
		var shots = helper.getLevel().getEntitiesOfClass(FireworkRocketEntity.class, new AABB(pos).inflate(3));
		helper.assertTrue(shots.size() == 1 && shots.get(0).position().distanceToSqr(firstShot) < 1E-6,
				"Mounted shot missed the long tube port");
		shots.get(0).discard();
	}

	private static void checkPlacedSparkler(GameTestHelper helper, Player player, BlockPos support) {
		var level = helper.getLevel();
		var saved = level.getBlockState(support);
		var hand = InteractionHand.MAIN_HAND;
		for (var face : List.of(Direction.UP, Direction.NORTH)) {
			level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
			var cell = support.relative(face);
			player.setItemInHand(hand, new ItemStack(YearEchoItems.FIREWORK_SPARKLER.get()));
			helper.assertTrue(PlacedSparkler.use(level, player, hand, support, face), "Sparkler placement failed");
			var displays = level.getEntitiesOfClass(ItemDisplay.class, new AABB(cell));
			helper.assertTrue(displays.size() == 1, "Expected one mounted sparkler");
			var display = displays.get(0);
			player.setItemInHand(hand, new ItemStack(Items.FIRE_CHARGE));
			helper.assertTrue(PlacedSparkler.use(level, player, hand, support, face)
					&& SparklerItem.isLit(display.getSlot(0).get()), "Mounted sparkler did not light");
			player.setItemInHand(hand, new ItemStack(YearEchoItems.FIREWORK_SPARKLER.get()));
			helper.assertTrue(PlacedSparkler.use(level, player, hand, support, face)
					&& SparklerItem.isLit(player.getMainHandItem()), "Mounted sparkler did not pass its flame");
			player.setItemInHand(hand, ItemStack.EMPTY);
			level.setBlockAndUpdate(support, Blocks.AIR.defaultBlockState());
			PlacedSparkler.tick(display);
			helper.assertTrue(display.isRemoved(), "Sparkler remained after losing support");
		}
		level.setBlockAndUpdate(support, saved);
	}

	private static void checkRocketRows(GameTestHelper helper, Player player) {
		var level = helper.getLevel();
		var star = new FireworkExplosion(FireworkExplosion.Shape.STAR, IntList.of(12, 34, 56), IntList.of(78, 90), true, false);
		var tail = new FireworkExplosion(FireworkExplosion.Shape.BURST, IntList.of(33, 44, 55), IntList.of(66, 77), false, true);
		var expected = List.of(new Fireworks(1, List.of(star, tail)), new Fireworks(2, List.of()),
				new Fireworks(3, List.of(tail, star, tail)));
		var grid = new ArrayList<ItemStack>();
		for (var firework : expected) {
			var rocket = new ItemStack(Items.FIREWORK_ROCKET);
			rocket.set(DataComponents.FIREWORKS, firework);
			grid.add(rocket);
		}
		for (int paper = 0; paper < 3; paper++) {
			grid.add(new ItemStack(YearEchoItems.RED_PAPER.get()));
		}
		var tube = new LongTubeRecipe().assemble(CraftingInput.of(3, 2, grid));
		var program = FireworkProgram.decode(ShowItems.data(tube));
		helper.assertTrue(program != null && program.shots().size() == 6 && program.fuse() == 16 && program.interval() == 20,
				"Invalid six-shot tube");
		var order = WorkbenchOrder.quote(tube, program.encode(), WorkbenchRules.DEFAULTS);
		helper.assertTrue(order != null && order.price().isEmpty(), "Unchanged tube charged twice");
		var restored = FireworkProgram.decode(ShowItems.data(order.result()));
		for (int index = 0; index < 6; index++) {
			var target = helper.spawn(EntityType.PIG, new BlockPos(1, 12, 1));
			var rocket = ShowItems.spawnRocket(level, player, target.position(), new Vec3(0, 1, 0),
					ShowItems.inherited(order.result()), restored, index);
			helper.assertTrue(rocket != null && expected.get(index % 3).equals(ShowItems.inherited(rocket.getItem()))
					&& ShowItems.soundCue(rocket.getItem()) == index + 13, "Wrong inherited stars or launch cue at " + index);
			float health = target.getHealth();
			((FireworkRocketInvoker) rocket).yearEcho$damage(level);
			int stars = expected.get(index % 3).explosions().size();
			float damage = stars == 0 ? 0 : (5 + 2 * stars) * 0.5F;
			helper.assertTrue(Math.abs(health - target.getHealth() - damage) < 0.001F, "Wrong tube damage at " + index);
			target.discard();
			checkAttached(helper, rocket.getItem(), damage);
			if (index == 0) {
				checkAttached(helper, grid.get(0), 9.0F);
				ItemStack monkey = new ItemStack(YearEchoItems.SKY_MONKEY.get());
				monkey.set(DataComponents.FIREWORKS, expected.get(0));
				checkAttached(helper, monkey, 2.25F);
			}
			rocket.discard();
		}
	}

	private static void checkAttached(GameTestHelper helper, ItemStack rocket, float expected) {
		var level = helper.getLevel();
		var passenger = helper.spawn(EntityType.PIG, new BlockPos(1, 12, 1));
		var attached = new FireworkRocketEntity(level, rocket.copy(), passenger);
		float health = passenger.getHealth();
		((FireworkRocketInvoker) attached).yearEcho$damage(level);
		helper.assertTrue(Math.abs(health - passenger.getHealth() - expected) < 0.001F,
				"Wrong attached rocket damage: " + expected + " vs " + (health - passenger.getHealth()));
		passenger.discard();
		attached.discard();
	}
}
