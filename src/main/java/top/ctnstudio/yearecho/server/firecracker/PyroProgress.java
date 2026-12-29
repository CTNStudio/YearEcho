package top.ctnstudio.yearecho.server.firecracker;

import top.ctnstudio.yearecho.registry.YearEchoItems;
import net.minecraft.world.level.block.state.properties.RedstoneSide;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.ChestBlock;
import top.ctnstudio.yearecho.common.advancement.FestivalAchievements;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.SavedDataStorage;
import net.minecraft.world.level.saveddata.SavedDataType;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.world.blockentity.firecracker.FuseWireBlockEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import org.jetbrains.annotations.Nullable;
import top.ctnstudio.yearecho.world.entity.firework.FireworkCarrierEntity;
import top.ctnstudio.yearecho.world.entity.firework.TwoStageFirecrackerEntity;
import top.ctnstudio.yearecho.world.entity.projectile.firecracker.ThrownFirecracker;
import top.ctnstudio.yearecho.common.gameplay.festival.FestivalProgress;
import top.ctnstudio.yearecho.common.gameplay.firecracker.fuse.FuseState;
import top.ctnstudio.yearecho.registry.YearEchoItemTags;
import top.ctnstudio.yearecho.util.server.firecracker.FuseStackUtil;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Consumer;

/** Server-thread attribution. Each device counts once, even for a multi-shot tube or a string. */
public final class PyroProgress extends SavedData {
	public static final SavedDataType<PyroProgress> DATA_KEY = new SavedDataType<>(YearEcho.id("pyro_progress"),
			PyroProgress::new, CompoundTag.CODEC.xmap(PyroProgress::restore, PyroProgress::snapshot));

	public static PyroProgress get(SavedDataStorage storage) {
		return storage.computeIfAbsent(DATA_KEY);
	}

	private static final Set<String> DEFERRED_EVENTS = Set.of("burst", "string_and_bamboo", "fuse_chain", "chain_25_bursts",
			"long_fuse_32", "chain_container_blast", "five_in_one_tick", "triple_two_stage", "hopper_or_gui_chest_prank");
	private final Map<UUID, Set<String>> unclaimed = new HashMap<>();
	private final Map<BlockPos, Ignition> wires = new HashMap<>();
	private final Map<UUID, Ignition> devices = new HashMap<>();
	private final Map<UUID, Counts> players = new HashMap<>();
	private final Map<Explosion, Ignition> blasts = new WeakHashMap<>();
	private long nextCleanup;
	private Ignition parent;

	private static final class Chain {
		int activations;
		int bursts;
		UUID ignition = UUID.randomUUID();
		final Set<BlockPos> containers = new HashSet<>();
	}

	private static final class Ignition {
		final UUID owner;
		final Chain chain;
		final int length;
		final long started;
		boolean counted;
		boolean fromBlast;
		boolean routed;
		boolean hopper;
		boolean handNormal;
		boolean byIncense;
		UUID branch;
		boolean fork;
		boolean cracker = true;
		UUID thrower;
		UUID projectile;
		int pending;
		boolean lastLaunched;
		LaunchSite site;

		private Ignition(ServerLevel level, UUID owner, Ignition previous, int length) {
			this(level.getGameTime(), owner, previous != null && owner != null && owner.equals(previous.owner)
					? previous.chain : new Chain(), length);
		}

		private Ignition(long started, UUID owner, Chain chain, int length) {
			this.owner = owner;
			this.started = started;
			this.length = length;
			this.chain = chain;
		}
	}

	private static final class Counts {
		long tick = -1;
		int simultaneous;
		final ArrayDeque<Long> aerial = new ArrayDeque<>();
	}

	private static PyroProgress state(ServerLevel level) {
		PyroProgress state = get(level.getDataStorage());
		long now = level.getGameTime();
		if (now >= state.nextCleanup) {
			state.nextCleanup = now + 200;
			boolean changed = state.devices.values().removeIf(entry -> now - entry.started > 2400);
			changed |= state.wires.keySet().removeIf(pos -> level.hasChunkAt(pos)
					&& (!(level.getBlockEntity(pos) instanceof FuseWireBlockEntity wire) || !wire.isBurning()));
			changed |= state.players.values().removeIf(entry -> now - entry.tick > 60);
			if (changed) { state.setDirty(); }
		}
		return state;
	}

	private static PyroProgress edit(ServerLevel level) {
		PyroProgress state = state(level);
		state.setDirty();
		return state;
	}

	private void defer(UUID owner, String event) {
		if (unclaimed.computeIfAbsent(owner, ignored -> new HashSet<>()).add(event)) { setDirty(); }
	}

	public static void claim(ServerPlayer player) {
		for (ServerLevel level : player.level().getServer().getAllLevels()) {
			PyroProgress state = get(level.getDataStorage());
			Set<String> events = state.unclaimed.get(player.getUUID());
			if (events == null) continue;
			if (events.contains("burst")) { FestivalProgress.burst(player); }
			for (String event : events) {
				if (!event.equals("burst")) { FestivalProgress.trigger(player, event); }
			}
			state.unclaimed.remove(player.getUUID());
			state.setDirty();
		}
	}

	private static ServerPlayer player(ServerLevel level, UUID owner) {
		return owner == null ? null : level.getServer().getPlayerList().getPlayer(owner);
	}

	public static void award(ServerLevel level, UUID owner, String id) {
		ServerPlayer player = player(level, owner);
		if (player != null) { FestivalProgress.trigger(player, id); }
		else {
			if (owner != null && DEFERRED_EVENTS.contains(id)) { get(level.getDataStorage()).defer(owner, id); }
		}
	}

	public static void lit(ServerLevel level, UUID owner) {
		ServerPlayer player = player(level, owner);
		if (player != null) { FestivalProgress.ignited(player); }
	}

	// The scope only spans synchronous propagation. Scheduled targets retain their own ignition.
	private static void propagate(ServerLevel level, @Nullable Ignition source, Runnable action) {
		PyroProgress state = state(level);
		Ignition previous = state.parent;
		state.parent = source;
		try {
			action.run();
		} finally {
			state.parent = previous;
		}
	}

	public static void startWire(ServerLevel level, BlockPos pos, UUID owner) {
		PyroProgress state = edit(level);
		Ignition parent = state.parent;
		int length = parent == null || parent.fromBlast ? 1 : parent.length + 1;
		Ignition wire = new Ignition(level, owner, parent, length);
		if (parent != null && length > 1) {
			wire.branch = parent.fork ? UUID.randomUUID() : parent.branch;
		}
		if (level.getBlockEntity(pos) instanceof FuseWireBlockEntity block) {
			int arms = 0;
			for (Direction side : Direction.Plane.HORIZONTAL) {
				if (block.sideFor(side) != RedstoneSide.NONE) {
					arms++;
				}
			}
			wire.fork = arms >= (length == 1 ? 2 : 3);
		}
		state.wires.put(pos.immutable(), wire);
	}

	public static void advanceWire(ServerLevel level, BlockPos pos, UUID owner, Runnable action) {
		PyroProgress state = state(level);
		Ignition wire = state.wires.get(pos);
		if (wire == null || !Objects.equals(wire.owner, owner)) {
			// Pre-upgrade worlds only have the burning block and its owner.
			wire = new Ignition(level, owner, null, 1);
			state.wires.put(pos.immutable(), wire);
			state.setDirty();
		}
		propagate(level, wire, action);
	}

	public static void stopWire(ServerLevel level, BlockPos pos) {
		PyroProgress state = get(level.getDataStorage());
		if (state.wires.remove(pos) != null) { state.setDirty(); }
	}

	private static Ignition ignite(ServerLevel level, UUID owner) {
		Ignition parent = state(level).parent;
		int length = parent == null || parent.fromBlast ? 0 : parent.length;
		Ignition device = new Ignition(level, owner, parent, length);
		device.fromBlast = parent != null && parent.fromBlast;
		if (length > 0) {
			device.branch = parent.branch;
		}
		if (length > 0 && ++device.chain.activations == 3) { award(level, owner, "fuse_chain"); }
		lit(level, owner);
		return device;
	}

	public static void entityLit(Entity entity, UUID owner) {
		if (!(entity.level() instanceof ServerLevel level) || !entity.isAddedToLevel() || owner == null) return;
		trackEntity(level, entity, ignite(level, owner));
	}

	public static void transferred(ServerLevel level, Entity entity, FuseState fuse) {
		Ignition device = edit(level).devices.remove(fuse.id());
		if (device == null) { device = new Ignition(level, fuse.owner(), null, 0); }
		trackEntity(level, entity, device);
	}

	private static void trackEntity(ServerLevel level, Entity entity, Ignition device) {
		if (entity instanceof FireworkCarrierEntity carrier && !(entity instanceof TwoStageFirecrackerEntity)) {
			device.cracker = false;
			device.site = new LaunchSite(level, carrier, player(level, device.owner));
		}
		edit(level).devices.put(entity.getUUID(), device);
	}

	public static void fuseLit(ServerLevel level, FuseState fuse) {
		if (fuse == null || fuse.owner() == null) return;
		PyroProgress state = state(level);
		if (state.devices.containsKey(fuse.id())) return;
		state.devices.put(fuse.id(), ignite(level, fuse.owner()));
		state.setDirty();
	}

	public static void handLit(ServerLevel level, ItemStack stack, boolean incense) {
		FuseState fuse = FuseStackUtil.explosiveFuse(stack);
		if (fuse == null || fuse.owner() == null) return;

		Ignition device = edit(level).devices.computeIfAbsent(fuse.id(), key -> new Ignition(level, fuse.owner(), null, 0));
		device.handNormal = stack.is(YearEchoItems.FIRECRACKER_NORMAL.get());
		device.byIncense |= incense;
	}

	public static void incenseLit(ServerLevel level, Entity source) {
		Ignition device = state(level).devices.get(source.getUUID());
		if (device != null) {
			device.byIncense = true;
			state(level).setDirty();
		}
	}

	public static void lateThrow(ServerLevel level, ItemStack stack, ThrownFirecracker thrown, UUID thrower) {
		FuseState fuse = FuseStackUtil.explosiveFuse(stack);
		if (fuse == null) return;
		int remaining = fuse.remaining(FuseState.now(level));
		if (remaining <= 0 || remaining >= 5) return;
		Ignition device = edit(level).devices.computeIfAbsent(fuse.id(), key -> new Ignition(level, fuse.owner(), null, 0));
		device.thrower = thrower;
		device.projectile = thrown.getUUID();
	}

	public static void containerRoute(ServerLevel level, ItemStack stack) {
		containerRoute(level, stack, true);
	}

	/** 手动点燃容器里的一组时保留旧统计，但不记作漏斗转运。 */
	public static void containerRoute(ServerLevel level, ItemStack stack, boolean hopper) {
		FuseState fuse = FuseStackUtil.explosiveFuse(stack);
		if (fuse == null || fuse.owner() == null || !stack.is(YearEchoItemTags.FIRECRACKERS)) return;
		Ignition device = edit(level).devices.computeIfAbsent(fuse.id(), key -> new Ignition(level, fuse.owner(), null, 0));
		device.routed = true;
		device.hopper |= hopper;
	}

	public static void settle(ServerLevel level, FuseState fuse, boolean cracker, @Nullable BlockPos container, Runnable action) {
		Ignition device = edit(level).devices.remove(fuse.id());
		if (device == null) { device = new Ignition(level, fuse.owner(), null, 0); }
		device.cracker = cracker;
		device.thrower = null;
		propagate(level, device, action);
		if (container == null || !device.counted) return;
		if (cracker && level.getBlockState(container).getBlock() instanceof ChestBlock) {
			FestivalAchievements.award(player(level, device.owner), 14);
		}
		if (cracker && device.hopper) {
			FestivalAchievements.award(player(level, device.owner), 15);
		}
		if (device.routed) { award(level, device.owner, "hopper_or_gui_chest_prank"); }
		if (device.fromBlast && device.chain.containers.size() < 3
				&& device.chain.containers.add(container.immutable()) && device.chain.containers.size() == 3) {
			award(level, device.owner, "chain_container_blast");
		}
	}

	public static void stringPop(ServerLevel level, Entity entity, UUID owner) {
		count(level, device(level, entity, owner), false);
	}

	/** 最后一响才计入同一火源的接力。 */
	public static void completedString(ServerLevel level, Entity source, @Nullable UUID owner) {
		Ignition device = device(level, source, owner);
		FestivalAchievements.relay(player(level, device.owner), device.chain.ignition, source.getUUID());
	}

	public static void relayString(ServerLevel level, Entity source, UUID owner, Runnable action) {
		propagate(level, device(level, source, owner), action);
	}

	private static Ignition device(ServerLevel level, @Nullable Entity source, UUID owner) {
		PyroProgress state = state(level);
		Ignition device = source == null ? state.parent : state.devices.get(source.getUUID());
		if (source instanceof ThrownFirecracker thrown) {
			FuseState fuse = FuseStackUtil.explosiveFuse(thrown.getItem());
			if (fuse != null) { device = state.devices.getOrDefault(fuse.id(), device); }
			if (device != null && !thrown.getUUID().equals(device.projectile)) { device.thrower = null; }
		}
		return device != null ? device : new Ignition(level, owner, null, 0);
	}

	public static void exploded(ServerLevel level, Explosion explosion, Entity source, UUID owner) {
		Ignition device = device(level, source, owner);
		state(level).blasts.put(explosion, device);
		if (source instanceof ThrownFirecracker thrown) {
			thrown.awardBurst(level);
		}
		boolean aerial = source instanceof TwoStageFirecrackerEntity stage && stage.getFlightTicks() > 0 && !stage.onGround();
		if (source instanceof TwoStageFirecrackerEntity stage) {
			stage.awardSlimePlacement(level);
			if (stage.hitSideways()) {
				FestivalAchievements.award(player(level, owner), 7);
			}
		}
		if (aerial) {
			FestivalAchievements.secondBurst(player(level, owner), source.getUUID());
		}
		count(level, device, aerial);
	}

	public static void tntJoined(ServerLevel level, PrimedTnt tnt) {
		Ignition wire = state(level).parent;
		if (wire != null && wire.length > 0) { edit(level).devices.put(tnt.getUUID(), wire); }
	}

	public static void chain(ServerLevel level, Explosion explosion, UUID launcher, Consumer<UUID> action) {
		PyroProgress state = state(level);
		Ignition source = state.blasts.get(explosion);
		if (explosion.getDirectSourceEntity() instanceof PrimedTnt tnt) {
			source = state.devices.remove(tnt.getUUID());
			if (source != null) { state.setDirty(); }
			if (source != null && source.length >= 32) { award(level, source.owner, "long_fuse_32"); }
		}
		UUID owner = source == null ? launcher : source.owner;
		Ignition wave = new Ignition(level, owner, source, 0);
		wave.fromBlast = true;
		propagate(level, wave, () -> action.accept(owner));
	}

	public static void harmed(ServerLevel level, Explosion blast, LivingEntity victim) {
		Ignition device = state(level).blasts.get(blast);
		if (device == null) return;
		if (victim.getUUID().equals(device.thrower)) { device.thrower = null; }
		if (device.cracker && (victim instanceof Villager || victim instanceof Animal)) {
			award(level, device.owner, "no_harm_villager_pet");
		}
	}

	public static void afterDamage(ServerLevel level, Explosion blast) {
		Ignition device = state(level).blasts.remove(blast);
		if (device != null && device.thrower != null) { award(level, device.thrower, "last_moment_throw"); }
	}

	private static void count(ServerLevel level, Ignition device, boolean aerial) {
		if (device.counted) return;
		device.counted = true;
		PyroProgress state = edit(level);
		if (device.owner == null) return;
		ServerPlayer owner = player(level, device.owner);
		if (device.handNormal) {
			FestivalAchievements.award(owner, 1);
		}
		if (device.byIncense) {
			FestivalAchievements.award(owner, 27);
		}
		if (device.cracker && device.branch != null) {
			FestivalAchievements.branch(owner, device.chain.ignition, device.branch);
		}
		if (owner == null) { state.defer(device.owner, "burst"); }
		else { FestivalProgress.burst(owner); }
		if (device.cracker) { award(level, device.owner, "string_and_bamboo"); }
		if (device.length >= 32) { award(level, device.owner, "long_fuse_32"); }
		if (++device.chain.bursts == 25) { award(level, device.owner, "chain_25_bursts"); }
		Counts counts = state.players.computeIfAbsent(device.owner, id -> new Counts());
		long now = level.getGameTime();
		if (counts.tick != now) {
			counts.tick = now;
			counts.simultaneous = 0;
		}
		if (++counts.simultaneous == 5) { award(level, device.owner, "five_in_one_tick"); }
		if (aerial) {
			while (!counts.aerial.isEmpty() && now - counts.aerial.peekFirst() > 60) { counts.aerial.removeFirst(); }
			counts.aerial.addLast(now);
			if (counts.aerial.size() == 3) { award(level, device.owner, "triple_two_stage"); }
		}
	}

	public static void heldShot(ServerLevel level, FireworkRocketEntity rocket, Entity owner) {
		Ignition device = new Ignition(level, owner.getUUID(), null, 0);
		device.cracker = false;
		device.site = new LaunchSite(level, rocket.position());
		edit(level).devices.put(rocket.getUUID(), device);
	}

	public static void launched(ServerLevel level, FireworkRocketEntity rocket, FireworkCarrierEntity tube, boolean last) {
		Ignition device = edit(level).devices.get(tube.getUUID());
		if (device == null) return;
		device.pending++;
		device.lastLaunched = last;
		edit(level).devices.put(rocket.getUUID(), device);
	}

	public static void blastDamage(ServerLevel level, ServerPlayer player) {
		for (Ignition device : edit(level).devices.values()) {
			if (device.site != null && player.getUUID().equals(device.owner)) { device.site.safe = false; }
		}
	}

	public static void bloom(ServerLevel level, Entity rocket, UUID owner) {
		Ignition device = edit(level).devices.remove(rocket.getUUID());
		if (device == null) {
			device = new Ignition(level, owner, null, 0);
			device.cracker = false;
		}
		count(level, device, false);
		ServerPlayer player = player(level, device.owner);
		if (player == null || device.site == null) return;
		if (device.pending > 0) { device.pending--; }
		boolean finished = device.pending == 0 && (device.lastLaunched || !(rocket instanceof FireworkRocketEntity));
		device.site.bloom(level, player, rocket, finished);
	}

	// The tables preserve object identity: each salvo can have several live rocket UUIDs,
	// and several different devices can advance the same chain.
	private CompoundTag snapshot() {
		CompoundTag root = new CompoundTag();
		Map<Chain, Integer> chains = new IdentityHashMap<>();
		Map<Ignition, Integer> entries = new IdentityHashMap<>();
		ListTag chainData = new ListTag();
		ListTag ignitions = new ListTag();
		ListTag links = new ListTag();
		devices.forEach((id, device) -> link(links, entries, device).putString("Device", id.toString()));
		wires.forEach((pos, wire) -> link(links, entries, wire).putLong("Wire", pos.asLong()));
		entries.forEach((entry, index) -> {
			CompoundTag tag = new CompoundTag();
			tag.putInt("Id", index);
			tag.putInt("Chain", chains.computeIfAbsent(entry.chain, ignored -> chains.size()));
			putId(tag, "Owner", entry.owner);
			putId(tag, "Thrower", entry.thrower);
			putId(tag, "Projectile", entry.projectile);
			tag.putLong("Started", entry.started);
			tag.putInt("Length", entry.length);
			tag.putBoolean("Counted", entry.counted);
			tag.putBoolean("Blast", entry.fromBlast);
			tag.putBoolean("Routed", entry.routed);
			tag.putBoolean("Hopper", entry.hopper);
			tag.putBoolean("HandNormal", entry.handNormal);
			tag.putBoolean("ByIncense", entry.byIncense);
			tag.putBoolean("Fork", entry.fork);
			putId(tag, "Branch", entry.branch);
			tag.putBoolean("Cracker", entry.cracker);
			tag.putInt("Pending", entry.pending);
			tag.putBoolean("Last", entry.lastLaunched);
			if (entry.site != null) { tag.put("Site", entry.site.save()); }
			ignitions.add(tag);
		});
		chains.forEach((chain, index) -> {
			CompoundTag tag = new CompoundTag();
			tag.putInt("Id", index);
			putId(tag, "Ignition", chain.ignition);
			tag.putInt("Activations", chain.activations);
			tag.putInt("Bursts", chain.bursts);
			tag.putLongArray("Containers", chain.containers.stream().mapToLong(BlockPos::asLong).toArray());
			chainData.add(tag);
		});
		ListTag counters = new ListTag();
		players.forEach((id, counts) -> {
			CompoundTag tag = new CompoundTag();
			putId(tag, "Player", id);
			tag.putLong("Tick", counts.tick);
			tag.putInt("Simultaneous", counts.simultaneous);
			tag.putLongArray("Aerial", counts.aerial.stream().mapToLong(Long::longValue).toArray());
			counters.add(tag);
		});
		ListTag deferred = new ListTag();
		unclaimed.forEach((id, rewards) -> {
			CompoundTag tag = new CompoundTag();
			putId(tag, "Player", id);
			for (String reward : rewards) { tag.putBoolean(reward, true); }
			deferred.add(tag);
		});
		root.put("Chains", chainData);
		root.put("Ignitions", ignitions);
		root.put("Links", links);
		root.put("Counters", counters);
		root.put("Deferred", deferred);
		return root;
	}

	private static CompoundTag link(ListTag links, Map<Ignition, Integer> entries, Ignition ignition) {
		CompoundTag tag = new CompoundTag();
		tag.putInt("Id", entries.computeIfAbsent(ignition, ignored -> entries.size()));
		links.add(tag);
		return tag;
	}

	private static void putId(CompoundTag tag, String key, @Nullable UUID id) {
		if (id != null) { tag.putString(key, id.toString()); }
	}

	private static @Nullable UUID id(CompoundTag tag, String key) {
		if (!tag.contains(key)) return null;
		try {
			return UUID.fromString(tag.getStringOr(key, ""));
		} catch (IllegalArgumentException malformed) {
			return null;
		}
	}

	private static PyroProgress restore(CompoundTag root) {
		PyroProgress progress = new PyroProgress();
		var chains = restoreChains(root);
		var entries = restoreIgnitions(root, chains);
		progress.restoreLinks(root, entries);
		progress.restoreCounters(root);
		progress.restoreDeferred(root);
		return progress;
	}

	private static Map<Integer, Chain> restoreChains(CompoundTag root) {
		Map<Integer, Chain> chains = new HashMap<>();
		for (Tag element : root.getListOrEmpty("Chains")) {
			CompoundTag tag = (CompoundTag) element;
			Chain chain = new Chain();
			UUID ignition = id(tag, "Ignition");
			if (ignition != null) {
				chain.ignition = ignition;
			}
			chain.activations = tag.getIntOr("Activations", 0);
			chain.bursts = tag.getIntOr("Bursts", 0);
			for (long pos : tag.getLongArray("Containers").orElseGet(() -> new long[0])) { chain.containers.add(BlockPos.of(pos)); }
			chains.put(tag.getIntOr("Id", 0), chain);
		}
		return chains;
	}

	private static Map<Integer, Ignition> restoreIgnitions(CompoundTag root, Map<Integer, Chain> chains) {
		Map<Integer, Ignition> entries = new HashMap<>();
		for (Tag element : root.getListOrEmpty("Ignitions")) {
			CompoundTag tag = (CompoundTag) element;
			Chain chain = chains.get(tag.getIntOr("Chain", 0));
			if (chain == null) continue;
			Ignition ignition = new Ignition(tag.getLongOr("Started", 0L), id(tag, "Owner"), chain, tag.getIntOr("Length", 0));
			ignition.counted = tag.getBooleanOr("Counted", false);
			ignition.fromBlast = tag.getBooleanOr("Blast", false);
			ignition.routed = tag.getBooleanOr("Routed", false);
			ignition.cracker = tag.getBooleanOr("Cracker", false);
			ignition.branch = id(tag, "Branch");
			ignition.fork = tag.getBooleanOr("Fork", false);
			ignition.hopper = tag.getBooleanOr("Hopper", false);
			ignition.byIncense = tag.getBooleanOr("ByIncense", false);
			ignition.handNormal = tag.getBooleanOr("HandNormal", false);
			ignition.thrower = id(tag, "Thrower");
			ignition.projectile = id(tag, "Projectile");
			ignition.pending = tag.getIntOr("Pending", 0);
			ignition.lastLaunched = tag.getBooleanOr("Last", false);
			if (tag.contains("Site")) { ignition.site = new LaunchSite(tag.getCompoundOrEmpty("Site")); }
			entries.put(tag.getIntOr("Id", 0), ignition);
		}
		return entries;
	}

	private void restoreLinks(CompoundTag root, Map<Integer, Ignition> entries) {
		for (Tag element : root.getListOrEmpty("Links")) {
			CompoundTag tag = (CompoundTag) element;
			Ignition entry = entries.get(tag.getIntOr("Id", 0));
			if (entry == null) continue;
			UUID device = id(tag, "Device");
			if (device != null) { devices.put(device, entry); }
			if (tag.contains("Wire")) { wires.put(BlockPos.of(tag.getLongOr("Wire", 0L)), entry); }
		}
	}

	private void restoreCounters(CompoundTag root) {
		for (Tag element : root.getListOrEmpty("Counters")) {
			CompoundTag tag = (CompoundTag) element;
			UUID player = id(tag, "Player");
			if (player == null) continue;
			Counts counts = new Counts();
			counts.tick = tag.getLongOr("Tick", 0L);
			counts.simultaneous = tag.getIntOr("Simultaneous", 0);
			for (long tick : tag.getLongArray("Aerial").orElseGet(() -> new long[0])) { counts.aerial.addLast(tick); }
			players.put(player, counts);
		}
	}

	private void restoreDeferred(CompoundTag root) {
		for (Tag element : root.getListOrEmpty("Deferred")) {
			CompoundTag tag = (CompoundTag) element;
			UUID player = id(tag, "Player");
			if (player == null) continue;
			for (String key : DEFERRED_EVENTS) {
				if (tag.getBooleanOr(key, false)) { defer(player, key); }
			}
		}
	}
}
