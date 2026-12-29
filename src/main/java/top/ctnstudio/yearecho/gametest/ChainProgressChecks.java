package top.ctnstudio.yearecho.gametest;

import net.minecraft.world.item.Items;
import top.ctnstudio.yearecho.util.server.firecracker.FuseInventory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RedstoneSide;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.SavedDataStorage;
import net.minecraft.world.phys.Vec3;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.common.advancement.FestivalCatalogue;
import top.ctnstudio.yearecho.common.gameplay.festival.FestivalProgress;
import top.ctnstudio.yearecho.common.gameplay.firecracker.fuse.FuseState;
import top.ctnstudio.yearecho.network.clientbound.FirecrackerBurstPayload.Style;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.registry.YearEchoEntityTypes;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.server.firecracker.FirecrackerContainerIndex;
import top.ctnstudio.yearecho.server.firecracker.FirecrackerExplosion;
import top.ctnstudio.yearecho.server.firecracker.PyroProgress;
import top.ctnstudio.yearecho.util.server.firecracker.FuseStackUtil;
import top.ctnstudio.yearecho.world.block.firecracker.FuseWireBlock;
import top.ctnstudio.yearecho.world.blockentity.firecracker.FuseWireBlockEntity;
import top.ctnstudio.yearecho.world.entity.firecracker.BigRedFirecracker;
import top.ctnstudio.yearecho.world.entity.firework.FirecrackerChainEntity;
import top.ctnstudio.yearecho.world.entity.projectile.firecracker.ThrownFirecracker;
import top.ctnstudio.yearecho.world.item.firecracker.FirecrackerItem;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

class ChainProgressChecks {
	static void verify(GameTestHelper helper, ServerPlayer player) {
		ServerLevel level = helper.getLevel();
		var storage = level.getDataStorage();
		var original = PyroProgress.get(storage);
		storage.set(PyroProgress.DATA_KEY, new PyroProgress());
		BlockPos pos = helper.absolutePos(new BlockPos(0, 48, 0));
		try {
			wireReload(helper, player, pos);
			ordinaryChain(helper, pos);
			containers(helper, player, pos);
			containerDetonations(helper, player, pos);
		} finally {
			storage.set(PyroProgress.DATA_KEY, original);
			level.removeBlock(pos, false);
			level.removeBlock(pos.below(), false);
		}
	}

	/** 只在同一测试的同步用例全部结束后调用。异步运行期间保留已登录的测试玩家。 */
	static void verifyLive(GameTestHelper helper, ServerPlayer player) {
		BlockPos relative = new BlockPos(0, 70, 0);
		PropPhysicsGameTests.inTickingArea(helper, relative, 5, 5, () -> {
			LiveChain live = new LiveChain(helper, player, helper.absolutePos(relative));
			live.step(live::start);
		});
	}

	private static class LiveChain {
		private static final int STRING_TICKS = FirecrackerChainEntity.STRING_CRACKER_COUNT
				* FirecrackerChainEntity.STRING_POP_INTERVAL_TICKS;
		private final List<FirecrackerChainEntity> chain = new ArrayList<>();
		private final List<ThrownFirecracker> targets = new ArrayList<>();
		private final GameTestHelper helper;
		private final ServerPlayer player;
		private final ServerLevel level;
		private final BlockPos anchor;
		private final BlockPos center;
		private boolean closed;

		private LiveChain(GameTestHelper helper, ServerPlayer player, BlockPos anchor) {
			this.helper = helper;
			this.player = player;
			this.level = helper.getLevel();
			this.anchor = anchor;
			this.center = anchor.below(12);
		}

		private void step(Runnable action) {
			if (closed) return;
			try {
				action.run();
			} catch (RuntimeException | Error failure) {
				close();
				throw failure;
			}
		}

		private void start() {
			helper.assertTrue(!completed(player, 8) && !completed(player, 10), "Unrelated earlier devices earned a relay");
			player.getAbilities().invulnerable = true;
			// 为两轮支路测试提供支撑，玩家远离爆点。
			for (BlockPos floor : BlockPos.betweenClosed(center.offset(-2, -1, -2), center.offset(2, -1, 2))) {
				level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
			}
			level.setBlockAndUpdate(anchor, Blocks.STONE.defaultBlockState());
			for (int i = 0; i < 3; i++) {
				attach();
			}
			ItemStack held = player.getMainHandItem();
			try {
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(YearEchoItems.LIGHTER.get()));
				helper.assertTrue(chain.get(2).interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO).consumesAction()
						&& chain.get(2).isBurning(), "The player did not light the bottom string");
			} finally {
				player.setItemInHand(InteractionHand.MAIN_HAND, held);
			}
			helper.assertTrue(chain.get(2).isBurning() && !chain.get(1).isBurning(), "Only the bottom string should be lit");
			cross(false);
			helper.runAfterDelay(30, () -> step(this::fourthBranch));
			helper.runAfterDelay(2 * STRING_TICKS + 8, () -> step(this::checkPartial));
			helper.runAfterDelay(3 * STRING_TICKS + 40, () -> step(this::finish));
		}

		private void attach() {
			FirecrackerChainEntity body = FirecrackerChainEntity.create(level, new ItemStack(YearEchoItems.FIRECRACKER_CHAIN.get()));
			Vec3 contact = chain.isEmpty() ? Vec3.atBottomCenterOf(anchor)
					: chain.get(chain.size() - 1).pose(1).end(FirecrackerChainEntity.SECTIONS);
			body.setPos(contact.add(0, -YearEchoEntityTypes.FIRECRACKER_CHAIN_BOUNDS.getYsize(), 0));
			helper.assertTrue(level.addFreshEntity(body), "String did not spawn");
			chain.add(body);
			boolean attached = chain.size() == 1 ? body.attachToBlock(anchor, contact, Direction.DOWN)
					: body.attachToEntity(chain.get(chain.size() - 2), contact);
			helper.assertTrue(attached, "String did not attach");
		}

		private void cross(boolean allTargets) {
			BlockState white = YearEchoBlocks.WHITE_FUSE.get().defaultBlockState();
			level.setBlockAndUpdate(center.below(), Blocks.STONE.defaultBlockState());
			BlockState hub = white;
			for (Direction direction : Direction.Plane.HORIZONTAL) {
				hub = hub.setValue(FuseWireBlock.propertyFor(direction), RedstoneSide.SIDE);
				for (int i = 1; i <= 3; i++) {
					BlockPos pos = center.relative(direction, i);
					level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
					BlockState arm = white.setValue(FuseWireBlock.propertyFor(direction.getOpposite()), RedstoneSide.SIDE);
					if (i < 3) {
						arm = arm.setValue(FuseWireBlock.propertyFor(direction), RedstoneSide.SIDE);
					}
					level.setBlockAndUpdate(pos, arm);
				}
				if (allTargets || direction != Direction.WEST) {
					ThrownFirecracker target = new ThrownFirecracker(YearEchoEntityTypes.FIRECRACKER_NORMAL.get(), level);
					target.setItem(new ItemStack(YearEchoItems.FIRECRACKER_NORMAL.get()));
					target.setPos(Vec3.atBottomCenterOf(center.relative(direction, 3)).add(0, .03, 0));
					helper.assertTrue(level.addFreshEntity(target) && !target.isLit(), "Missing unlit branch target");
					targets.add(target);
				}
			}
			level.setBlockAndUpdate(center, hub);
			FuseWireBlockEntity wire = (FuseWireBlockEntity) level.getBlockEntity(center);
			helper.assertTrue(wire != null && wire.startBurningFromEdge(level, null, player.getUUID()), "Center did not ignite");
		}

		private void fourthBranch() {
			helper.assertTrue(targets.stream().allMatch(ThrownFirecracker::isRemoved), "Three targets did not burst");
			helper.assertTrue(!completed(player, 10), "An empty fourth branch earned the award");
			targets.clear();
			cross(true);
		}

		private void checkPartial() {
			helper.assertTrue(targets.stream().allMatch(ThrownFirecracker::isRemoved) && completed(player, 10),
					"Four independently fired branches did not count");
			helper.assertTrue(chain.get(2).isRemoved() && chain.get(1).isRemoved() && chain.get(0).isBurning()
					&& !completed(player, 8), "Relay awarded before the last string finished");
		}

		private void finish() {
			helper.assertTrue(chain.stream().allMatch(body -> body.isRemoved()
					&& body.getPoppedCount() == FirecrackerChainEntity.STRING_CRACKER_COUNT), "String missing final burst");
			helper.assertTrue(completed(player, 8), "Relay did not count three completed strings");
			close();
			helper.succeed();
		}

		private void close() {
			closed = true;
			chain.forEach(FirecrackerChainEntity::discard);
			targets.forEach(ThrownFirecracker::discard);
			level.removeBlock(anchor, false);
			level.removeBlock(center, false);
			for (BlockPos floor : BlockPos.betweenClosed(center.offset(-2, -1, -2), center.offset(2, -1, 2))) {
				level.removeBlock(floor, false);
			}
			for (Direction direction : Direction.Plane.HORIZONTAL) {
				for (int i = 1; i <= 3; i++) {
					BlockPos pos = center.relative(direction, i);
					level.removeBlock(pos, false);
					if (i == 3) {
						level.removeBlock(pos.below(), false);
					}
				}
			}
			level.getServer().getPlayerList().remove(player);
		}
	}

	private static void wireReload(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
		ServerLevel level = helper.getLevel();
		UUID owner = player.getUUID();
		level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
		level.setBlockAndUpdate(pos, YearEchoBlocks.GREEN_FUSE.get().defaultBlockState());
		FuseWireBlockEntity wire = (FuseWireBlockEntity) level.getBlockEntity(pos);
		helper.assertTrue(wire != null && wire.startBurningFromEdge(level, null, owner), "Wire failed to light");
		// 将当前分支向前传递 31 步，保存时只保留仍在燃烧的末端。
		for (int i = 1; i < 31; i++) {
			PyroProgress.advanceWire(level, pos, owner, () -> PyroProgress.startWire(level, pos, owner));
		}
		FuseState first = FuseState.ignite(level, owner);
		FuseState second = FuseState.ignite(level, owner);
		PyroProgress.advanceWire(level, pos, owner, () -> {
			PyroProgress.fuseLit(level, first);
			PyroProgress.fuseLit(level, second);
		});
		reload(level);
		PyroProgress.fuseLit(level, first);
		helper.assertTrue(!completed(player, 10), "A restored fuse counted as a new branch");
		PyroProgress.advanceWire(level, pos, owner, () -> PyroProgress.startWire(level, pos, owner));
		BigRedFirecracker red = new BigRedFirecracker(YearEchoEntityTypes.BIG_RED_FIRECRACKER.get(), level);
		red.setPos(pos.above().getBottomCenter());
		helper.assertTrue(level.addFreshEntity(red), "Missing Big Red");
		PyroProgress.advanceWire(level, pos, owner, () -> red.igniteNear(level, owner, pos.getCenter(), 1));
		helper.assertTrue(red.size() == 1 && red.section(0).remaining(level.getGameTime(), 0) == 1,
				"Wire did not ignite the nearest Big Red section");
		helper.assertTrue(!completed(player, 10), "Three devices cannot complete four branches");
		reload(level);
		helper.assertTrue(!done(player, "long_fuse_32") && !done(player, "fuse_chain"), "Legacy wire awards changed");
		helper.assertTrue(!completed(player, 8), "A single roll counted as a string relay");
		red.discard();
		wire.extinguish(level);
	}

	private static void ordinaryChain(GameTestHelper helper, BlockPos pos) {
		ServerLevel level = helper.getLevel();
		long now = FuseState.now(level);
		var resting = new ThrownFirecracker(YearEchoEntityTypes.FIRECRACKER_NORMAL.get(), level);
		resting.setPos(pos.getCenter());
		resting.setItem(new ItemStack(YearEchoItems.FIRECRACKER_NORMAL.get()));
		var thrown = new ThrownFirecracker(YearEchoEntityTypes.FIRECRACKER_NORMAL.get(), level);
		thrown.setPos(pos.east(2).getCenter());
		helper.assertTrue(level.addFreshEntity(resting) && level.addFreshEntity(thrown), "Missing chain target");
		try {
			var center = pos.east().getCenter();
			FirecrackerExplosion.burst(level, center, null, null);
			var placed = FuseStackUtil.explosiveFuse(resting.getItem());
			var projectile = FuseStackUtil.explosiveFuse(thrown.getItem());
			helper.assertTrue(placed != null && projectile != null && placed.remaining(now) == 1 && projectile.remaining(now) == 1
					&& FirecrackerExplosion.ordinaryStyle(placed) == Style.INSTANT
					&& FirecrackerExplosion.ordinaryStyle(projectile) == Style.INSTANT, "Unlit targets need one instant burst");
			FirecrackerExplosion.burst(level, center, null, null);
			helper.assertTrue(placed.equals(FuseStackUtil.explosiveFuse(resting.getItem())) && projectile.equals(FuseStackUtil.explosiveFuse(thrown.getItem())),
					"Repeated explosion replaced a pending fuse");

			var lastTick = FuseState.igniteAt(now - 99, null, 100);
			var almostSpent = resting.getItem().copy();
			almostSpent.set(YearEchoDataComponents.FUSE.get(), lastTick);
			resting.setItem(almostSpent);
			var lit = new ItemStack(YearEchoItems.FIRECRACKER_NORMAL.get());
			lit.set(YearEchoDataComponents.FUSE.get(), FuseState.ignite(level, null));
			thrown.setItem(lit);
			FirecrackerExplosion.burst(level, center, null, null);
			var accelerated = FuseStackUtil.explosiveFuse(thrown.getItem());
			helper.assertTrue(lastTick.id().equals(FuseStackUtil.explosiveFuse(resting.getItem()).id()) && accelerated.remaining(now) == 1
					&& FirecrackerExplosion.ordinaryStyle(FuseStackUtil.explosiveFuse(resting.getItem())) == Style.STANDARD
					&& FirecrackerExplosion.ordinaryStyle(accelerated) == Style.STANDARD, "Already lit targets lost standard burst");
		} finally {
			resting.discard();
			thrown.discard();
		}
	}

	private static void containers(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
		ServerLevel level = helper.getLevel();
		level.setBlockAndUpdate(pos, Blocks.BARREL.defaultBlockState());
		var barrel = (BarrelBlockEntity) level.getBlockEntity(pos);
		for (int slot = 0; slot < 4; slot++) {
			barrel.setItem(slot, new ItemStack(YearEchoItems.FIRECRACKER_NORMAL.get()));
		}
		FirecrackerExplosion.burst(level, pos.getCenter(), null, player.getUUID());
		reload(level);
		Set<UUID> ids = new HashSet<>();
		for (int slot = 0; slot < 4; slot++) {
			FuseState fuse = FuseStackUtil.explosiveFuse(barrel.removeItemNoUpdate(slot));
			helper.assertTrue(fuse != null && ids.add(fuse.id()) && FirecrackerExplosion.ordinaryStyle(fuse) == Style.INSTANT,
					"Explosion did not light each stack independently");
		}
		helper.assertTrue(!completed(player, 15), "Manual container changes counted as a hopper");
		helper.assertTrue(!done(player, "chain_container_blast") && !done(player, "chain_25_bursts"), "Legacy chain awards changed");
	}

	private static void containerDetonations(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
		ServerLevel level = helper.getLevel();
		BlockPos from = pos.east(3);
		level.setBlockAndUpdate(from, Blocks.BARREL.defaultBlockState());
		try {
			Container source = (Container) level.getBlockEntity(from);
			detonateAfterMove(helper, player, source, pos);
			helper.assertTrue(!completed(player, 14) && !completed(player, 15), "A barrel is not a chest or a hopper");
			level.setBlockAndUpdate(pos, Blocks.CHEST.defaultBlockState());
			detonateAfterMove(helper, player, source, pos);
			helper.assertTrue(completed(player, 14), "Lit cracker failed to burst in a chest");
			helper.assertTrue(!completed(player, 15), "Manual move into a chest counted as a hopper");
			level.setBlockAndUpdate(pos, Blocks.BARREL.defaultBlockState());
			level.setBlockAndUpdate(pos.above(), Blocks.HOPPER.defaultBlockState());
			detonateAfterMove(helper, player, (HopperBlockEntity) level.getBlockEntity(pos.above()), pos);
			helper.assertTrue(completed(player, 15), "A lit cracker transferred from a hopper into a barrel did not count");
			for (int count : new int[]{1, 3}) {
				checkSplitRoute(level, player, pos, count, true);
				checkSplitRoute(level, player, pos, count, false);
			}
		} finally {
			level.removeBlock(pos.above(), false);
			level.removeBlock(from, false);
		}
	}

	static void checkSplitRoute(ServerLevel level, ServerPlayer player, BlockPos pos, int count, boolean sameId) {
		level.removeBlock(pos.above(), false);
		level.setBlockAndUpdate(pos.above(), Blocks.HOPPER.defaultBlockState());
		HopperBlockEntity hopper = (HopperBlockEntity) level.getBlockEntity(pos.above());
		Container target = (Container) level.getBlockEntity(pos);
		ItemStack lit = new ItemStack(YearEchoItems.FIRECRACKER_NORMAL.get());
		if (!FirecrackerItem.igniteStack(lit, player)) throw new AssertionError("Missing split route fuse");
		FuseState original = FuseStackUtil.explosiveFuse(lit);
		if (original == null) throw new AssertionError("Missing source fuse");

		ItemStack previous = lit.copyWithCount(lit.getMaxStackSize());
		if (!sameId) {
			FuseInventory.write(previous, original.withNewId());
		}
		hopper.setItem(0, lit.copyWithCount(count));
		try {
			target.setItem(0, previous.copy());
			for (int i = 1; i < target.getContainerSize(); i++) {
				target.setItem(i, new ItemStack(Items.STONE, 64));
			}
			HopperBlockEntity.pushItemsTick(level, pos.above(), hopper.getBlockState(), hopper);
			if (!ItemStack.matches(hopper.getItem(0), lit.copyWithCount(count)) || !ItemStack.matches(previous, target.getItem(0))) {
				throw new AssertionError("Rejected hopper changed a fuse");
			}
			target.setItem(1, ItemStack.EMPTY);
			HopperBlockEntity.pushItemsTick(level, pos.above(), hopper.getBlockState(), hopper);
			FuseState moved = FuseStackUtil.explosiveFuse(target.getItem(1));
			FuseState prior = FuseStackUtil.explosiveFuse(previous);
			FuseState rest = FuseStackUtil.explosiveFuse(hopper.getItem(0));
			if (prior == null || moved == null || target.getItem(1).getCount() != 1 || !ItemStack.matches(previous, target.getItem(0))
					|| hopper.getItem(0).getCount() != count - 1 || prior.id().equals(moved.id())
					|| original.id().equals(moved.id()) == (count > 1 || sameId)
					|| original.deadline() != moved.deadline() || !player.getUUID().equals(moved.owner())) {
				throw new AssertionError("Hopper split changed fuse identity or time");
			}
			if (count > 1 && (rest == null || rest.id().equals(prior.id()) || rest.id().equals(moved.id())
					|| rest.id().equals(original.id()) == sameId || original.deadline() != rest.deadline()
					|| !player.getUUID().equals(rest.owner()))) throw new AssertionError("Wrong remaining fuse");
			checkDue(target, hopper, count, original.deadline());
		} finally {
			target.clearContent();
			hopper.clearContent();
		}
	}

	// 使用生产扣量和去重入口；计数回调代替爆炸效果，避免在人工放大的同号用例中连锁引爆。
	private static void checkDue(Container target, Container source, int count, long deadline) {
		Set<UUID> consumed = new HashSet<>();
		List<UUID> triggers = new ArrayList<>();
		ItemStack repeat = target.getItem(1).copy();
		checkOneDue(target, 0, target.getItem(0).getMaxStackSize(), deadline, consumed, triggers);
		checkOneDue(target, 1, 1, deadline, consumed, triggers);
		if (count > 1) {
			checkOneDue(source, 0, count - 1, deadline, consumed, triggers);
		}
		int expected = count > 1 ? 3 : 2;
		FuseStackUtil.consume(repeat, FuseStackUtil.explosiveFuse(repeat), deadline, consumed,
				ignored -> {}, fuse -> triggers.add(fuse.id()));
		if (triggers.size() != expected || consumed.size() != expected) throw new AssertionError("Duplicate fuse triggered twice");
	}

	private static void checkOneDue(Container box, int slot, int expected, long deadline,
			Set<UUID> consumed, List<UUID> triggers) {
		ItemStack stack = box.getItem(slot);
		FuseState fuse = FuseStackUtil.explosiveFuse(stack);
		if (stack.getCount() != expected || fuse == null || fuse.deadline() != deadline) throw new AssertionError("Wrong fuse due");
		int before = triggers.size();
		boolean fired = FuseStackUtil.consume(stack, fuse, deadline, consumed, rest -> box.setItem(slot, rest),
				trigger -> triggers.add(trigger.id()));
		if (!fired || !box.getItem(slot).isEmpty() || triggers.size() != before + 1 || !triggers.get(before).equals(fuse.id())) {
			throw new AssertionError("Lost stack trigger");
		}
	}

	private static void detonateAfterMove(GameTestHelper helper, ServerPlayer player, Container source, BlockPos pos) {
		ServerLevel level = helper.getLevel();
		Container target = (Container) level.getBlockEntity(pos);
		ItemStack stack = new ItemStack(YearEchoItems.FIRECRACKER_NORMAL.get());
		helper.assertTrue(FirecrackerItem.igniteStack(stack, player), "Could not light a normal cracker");
		FuseState fuse = FuseStackUtil.explosiveFuse(stack);
		if (fuse == null) throw new AssertionError("Ignition did not attach a fuse");
		source.setItem(0, stack);
		if (source instanceof HopperBlockEntity hopper) {
			HopperBlockEntity.pushItemsTick(level, pos.above(), hopper.getBlockState(), hopper);
			helper.assertTrue(source.isEmpty() && !target.isEmpty(), "Hopper did not transfer to the barrel");
			helper.assertTrue(!completed(player, 15), "Hopper transfer counted before explosion");
		} else {
			target.setItem(0, source.removeItemNoUpdate(0));
		}
		FirecrackerContainerIndex index = new FirecrackerContainerIndex();
		List<Runnable> bursts = new ArrayList<>();
		Set<UUID> consumed = new HashSet<>();
		index.markDirty(pos);
		index.consumeDue(level, fuse.deadline() - 1, consumed, bursts);
		helper.assertTrue(bursts.isEmpty() && !target.getItem(0).isEmpty(), "Container fired before the deadline");
		index.consumeDue(level, fuse.deadline(), consumed, bursts);
		helper.assertTrue(bursts.size() == 1 && target.getItem(0).isEmpty(), "Container did not consume exactly once");
		bursts.get(0).run();
	}

	private static boolean completed(ServerPlayer player, int number) {
		return done(player, FestivalCatalogue.entry(number).path());
	}

	private static boolean done(ServerPlayer player, String name) {
		return FestivalProgress.hasCompleted(player, YearEcho.id(name));
	}

	// 序列化内部编号允许重排，比较实际引线位置、装置标识及点火距离。
	private static Set<String> savedLinks(ServerLevel level) {
		PyroProgress progress = PyroProgress.get(level.getDataStorage());
		CompoundTag data = (CompoundTag) PyroProgress.DATA_KEY.codec().encodeStart(NbtOps.INSTANCE, progress).getOrThrow();
		Set<String> links = new HashSet<>();
		for (Tag element : data.getListOrEmpty("Links")) {
			CompoundTag link = (CompoundTag) element;
			links.add(link.contains("Wire") ? "wire:" + link.getLongOr("Wire", 0L) : "device:" + link.getStringOr("Device", ""));
		}
		for (Tag element : data.getListOrEmpty("Ignitions")) {
			CompoundTag ignition = (CompoundTag) element;
			links.add("length:" + ignition.getIntOr("Length", -1));
		}
		return links;
	}

	private static void reload(ServerLevel level) {
		Set<String> before = savedLinks(level);
		if (before.isEmpty()) throw new AssertionError("Nothing to reload");
		var server = level.getServer();
		var live = level.getDataStorage();
		var progress = PyroProgress.get(live);
		if (!progress.isDirty()) throw new AssertionError("Progress changes must schedule a save");
		try {
			var path = Files.createTempDirectory(server.getWorldPath(LevelResource.ROOT), "chain-test-");
			try (var output = new SavedDataStorage(path, server.getFixerUpper(), level.registryAccess())) {
				output.set(PyroProgress.DATA_KEY, progress);
				output.saveAndJoin();
			}
			try (var input = new SavedDataStorage(path, server.getFixerUpper(), level.registryAccess())) {
				live.set(PyroProgress.DATA_KEY, PyroProgress.get(input));
			}
		} catch (IOException error) {
			throw new UncheckedIOException(error);
		}
		if (!before.equals(savedLinks(level))) throw new AssertionError("Wire or device links changed on reload");
	}
}
