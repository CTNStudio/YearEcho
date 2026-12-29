package top.ctnstudio.yearecho.world.entity.firework;

import net.minecraft.util.Mth;
import top.ctnstudio.yearecho.world.item.firework.LongFireworkTubeItem;
import top.ctnstudio.yearecho.common.resource.FireworkLocators;
import net.minecraft.world.item.Items;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.minecraft.world.level.gameevent.DynamicGameEventListener;
import org.joml.Quaternionf;
import net.minecraft.server.level.ServerPlayer;
import top.ctnstudio.yearecho.common.advancement.FestivalAchievements;
import top.ctnstudio.yearecho.common.firework.ShowItems;
import top.ctnstudio.yearecho.api.firework.FireworkProgram;
import top.ctnstudio.yearecho.registry.YearEchoCriteriaTriggers;
import top.ctnstudio.yearecho.network.clientbound.FirecrackerBurstPayload;
import top.ctnstudio.yearecho.api.firecracker.IChainIgnitable;
import top.ctnstudio.yearecho.world.entity.firecracker.FlyingBasinEntity;
import top.ctnstudio.yearecho.world.entity.physics.PhysicsPropEntity;
import top.ctnstudio.yearecho.common.gameplay.firecracker.fuse.FuseState;
import top.ctnstudio.yearecho.server.physics.BasinContacts;
import top.ctnstudio.yearecho.network.clientbound.FireworkBurstPayload;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.server.firecracker.FuseExposure;
import top.ctnstudio.yearecho.util.collision.EntityContactBoxes;
import top.ctnstudio.yearecho.common.collision.OrientedBox;
import top.ctnstudio.yearecho.util.entity.PropInteractionUtil;
import top.ctnstudio.yearecho.util.firecracker.FireworkFlightUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public abstract class FireworkCarrierEntity extends PhysicsPropEntity implements IChainIgnitable {
	private static final EntityDataAccessor<Boolean> RACKED = SynchedEntityData.defineId(FireworkCarrierEntity.class, EntityDataSerializers.BOOLEAN);
	private BlockPos rack;
	private int rackSlot;
	private long rackOrder;
	private boolean rackPowered;
	private boolean restoreRackPose;
	private boolean sequential;
	private @Nullable DynamicGameEventListener<RackActivation> rackListener;
	private String initiator = "";
	private long lastShot = Long.MIN_VALUE;
	private @Nullable UUID launchOrderId;
	private List<Vec3> launchPorts = List.of();
	private static final EntityDataAccessor<ItemStack> LOAD = SynchedEntityData.defineId(FireworkCarrierEntity.class, EntityDataSerializers.ITEM_STACK);
	private static final EntityDataAccessor<Integer> FUSE_TOTAL_TICKS = SynchedEntityData.defineId(FireworkCarrierEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> FIRED = SynchedEntityData.defineId(FireworkCarrierEntity.class, EntityDataSerializers.INT);
	private FireworkProgram program;
	private int waitTicks;

	private static final double MOUTH_CONTACT_DEPTH = 0.04;
	private static final String FUSE_EXPOSED_TAG = "FuseEnvironmentExposed";
	private static final String FIREWORKS_TAG = "InheritedFireworks";
	private static final long UNSET_CHAIN_DETONATE_TICK = Long.MIN_VALUE;
	private static final String CHAIN_DETONATE_TICK_TAG = "ChainDetonateTick";
	private static final EntityDataAccessor<Boolean> WATERPROOF =
			SynchedEntityData.defineId(FireworkCarrierEntity.class, EntityDataSerializers.BOOLEAN);
	private boolean fuseEnvironmentExposed;
	private long chainDetonateTick = UNSET_CHAIN_DETONATE_TICK;
	private @Nullable Fireworks inheritedFireworks;
	private @Nullable FlyingBasinEntity supportedBasin;
	private int customTntSourceId;
	private long customTntImpulseTick = Long.MIN_VALUE;

	protected FireworkCarrierEntity(EntityType<? extends FireworkCarrierEntity> type, Level level) {
		super(type, level);
	}

	public boolean onRack(BlockPos pos) {
		return pos.equals(rack);
	}

	public boolean mounted() {
		return entityData.get(RACKED);
	}

	/** Fit the tubes between the rack holes, including the bands and room to aim. */
	public float rackScale() {
		if (!mounted()) return 1.0F;
		return switch (salvoCapacity()) {
			case 8 -> 0.28F;
			case 4 -> 0.4F;
			case 6 -> 1.0F / 3.0F;
			default -> 1.0F;
		};
	}

	public boolean isSalvo() {
		return salvoCapacity() > 0;
	}

	private int salvoCapacity() {
		if (this instanceof LargeFireworkTubeEntity) return 8;
		if (this instanceof FireworkTubeEntity tube && !tube.isRocket()) return tube.isLongTube() ? 6 : 4;
		return 0;
	}

	public boolean isSpentTube() {
		int capacity = salvoCapacity();
		return capacity > 0 && entityData.get(FIRED) >= capacity;
	}

	public void loadProgram(ItemStack stack) {
		entityData.set(LOAD, stack.copyWithCount(1));
		entityData.set(FIRED, ShowItems.progress(stack));
		program = FireworkProgram.decode(ShowItems.data(stack));
		inheritedFireworks = ShowItems.inherited(stack);
	}

	protected @Nullable FireworkProgram.Shot rocketShot() {
		return program == null ? null : program.shot(0);
	}

	@Override
	public void updateDynamicGameEventListener(BiConsumer<DynamicGameEventListener<?>, ServerLevel> consumer) {
		super.updateDynamicGameEventListener(consumer);
		if (rack == null || !(level() instanceof ServerLevel server)) return;
		if (rackListener == null) {
			rackListener = new DynamicGameEventListener<>(new RackActivation(this, rack));
		}
		consumer.accept(rackListener, server);
	}

	boolean awaitingPower(BlockPos pos) {
		return onRack(pos) && !rackPowered && !isIgnited() && !isSpentTube() && isAlive();
	}

	protected void releaseRack() {
		if (rackListener != null && level() instanceof ServerLevel server) {
			rackListener.remove(server);
		}
		rackListener = null;
		sequential = false;
		initiator = "";
		rackPowered = false;
		restoreRackPose = false;
		rack = null;
		entityData.set(RACKED, false);
		wakePhysics();
	}

	protected void startFuse(int fallback) {
		beginCountdown(this instanceof FireworkTubeEntity tube && tube.isSkyMonkey() ? 10 : initialFuseTicks(fallback));
	}

	private void beginCountdown(int ticks) {
		entityData.set(FUSE_TOTAL_TICKS, Math.max(1, ticks));
		ItemStack load = entityData.get(LOAD);
		if (load.has(YearEchoDataComponents.FUSE_REMAINING.get())) {
			ItemStack shell = load.copy();
			ticks = Math.min(ticks, FuseExposure.takeRemaining(shell));
			entityData.set(LOAD, shell);
			fuseEnvironmentExposed = level() instanceof ServerLevel server
					&& FuseExposure.exposure(server, position(), getBoundingBox()) > 0;
		}
		setFuseTicks(ticks);
	}

	private int initialFuseTicks(int fallback) {
		ItemStack loaded = entityData.get(LOAD);
		FuseState fuse = loaded.get(YearEchoDataComponents.FUSE.get());
		if (fuse == null || !(loaded.getItem() instanceof LongFireworkTubeItem) || !(level() instanceof ServerLevel server)) {
			if (this instanceof FireworkTubeEntity tube) {
				if (tube.isRocket()) return 10;
				if (tube.isLongTube()) return 16;
			}
			return program == null ? fallback : program.fuse();
		}
		// 放置后由实体负责计时。回收筒身时不能再带上仍在燃烧的物品引信。
		ItemStack shell = loaded.copy();
		shell.remove(YearEchoDataComponents.FUSE.get());
		entityData.set(LOAD, shell);
		int remaining = fuse.remaining(FuseState.now(server));
		if (entityData.get(FIRED) == 0) {
			return remaining;
		}
		waitTicks = Math.max(1, remaining);
		return 0;
	}

	public int rackSlot() {
		return rackSlot;
	}

	public long rackOrder() {
		return rackOrder;
	}

	public void install(BlockPos pos, int slot, long order, Player player) {
		Vec3 base = FireworkRack.base(level(), pos, slot);
		if (base == null || mounted() || player.level() != level()) return;
		rackSlot = slot;
		rackOrder = order;
		rackPowered = level().hasNeighborSignal(pos);
		alignRack(pos, base, new Vec3(0, 1, 0));
	}

	protected boolean igniteInOrder(UUID owner) {
		if (isRemoved()) return false;
		if (!isWaterproof() && FuseExposure.submerged(this)) {
			return false;
		}
		if (rack == null || !(level() instanceof ServerLevel server)) {
			ignite(owner);
			return isIgnited();
		} else {
			return FireworkRack.start(server, rack, owner);
		}
	}

	void startSequence(@Nullable UUID owner) {
		initiator = owner == null ? "" : owner.toString();
		sequential = true;
		ignite(owner);
	}

	protected void completeRackShot(ServerLevel server) {
		if (rack == null || !sequential) return;
		sequential = false;
		FireworkRack.advance(server, rack, this, FireworkRack.owner(initiator));
	}

	protected void recordLaunch(ServerLevel server, @Nullable UUID owner) {
		if (owner == null || !(server.getEntity(owner) instanceof ServerPlayer player)) return;
		if (isWaterproof() && server.isRainingAt(blockPosition())) {
			FestivalAchievements.award(player, 13);
		}
		WorkbenchCredit.award(player, entityData.get(LOAD));
	}

	public void mount(BlockPos pos, Vec3 direction) {
		Vec3 base = FireworkRack.base(level(), pos, rackSlot);
		if (base == null) {
			if (onRack(pos) && level().hasChunkAt(pos)) {
				releaseRack();
			}
			return;
		}
		alignRack(pos, base, direction);
	}

	private void alignRack(BlockPos pos, Vec3 base, Vec3 direction) {
		restoreRackPose = false;
		rack = pos.immutable();
		entityData.set(RACKED, true);
		setDeltaMovement(Vec3.ZERO);
		setAirborne(false);
		Vec3 normal = direction.lengthSqr() < 1.0E-6 ? new Vec3(0, 1, 0) : direction.normalize();
		setPhysicsRotation(new Quaternionf().rotationTo(0, 1, 0, (float)normal.x, (float)normal.y, (float)normal.z));
		double pivot = EntityContactBoxes.pivotY(this);
		setPos(base.add(0, 1.0 / 16 - pivot, 0).add(normal.scale(pivot)));
	}

	protected boolean adjustRack(Player player, InteractionHand hand, ItemStack load) {
		if (isRemoved()) return true;
		if (!mounted() || isIgnited() || !player.getItemInHand(hand).isEmpty()) return false;
		if (hand != InteractionHand.MAIN_HAND) return true;
		if (rack != null && level() instanceof ServerLevel && player.mayBuild() && !player.isSpectator()) {
			Vec3 base = FireworkRack.base(level(), rack, rackSlot);
			if (base == null) {
				if (level().hasChunkAt(rack)) {
					releaseRack();
				}
				return true;
			}
			if (player.isShiftKeyDown()) {
				alignRack(rack, base, player.getEyePosition().subtract(base.add(0, 1.0 / 16, 0)));
			} else {
				if (!player.getAbilities().instabuild && !player.getInventory().add(load)) { player.drop(load, false); }
				discard();
			}
		}
		return true;
	}

	private String tubeModel() {
		int capacity = salvoCapacity();
		return capacity == 8 ? "firework_tube_large"
				: capacity == 6 ? "firework_tube_long" : "firework_tube_normal";
	}

	public Vec3 mouthPosition() {
		return barrelPoint(FireworkLocators.mouthHeight(tubeModel()));
	}

	public Vec3 launchPosition(float partialTick) {
		if (!getUUID().equals(launchOrderId)) {
			launchPorts = FireworkLocators.launchOrder(tubeModel(), getUUID());
			launchOrderId = getUUID();
		}
		Vec3 local = FireworkLocators.launch(launchPorts, entityData.get(FIRED));
		return EntityContactBoxes.localToWorldPosition(this, local, partialTick);
	}

	protected void advanceSalvo(ServerLevel server, UUID owner) {
		if (waitTicks > 0 && --waitTicks > 0) {
			return;
		}
		int capacity = salvoCapacity();
		int fired = entityData.get(FIRED);
		if (fired >= capacity) {
			return;
		}
		Entity source = owner == null ? null : server.getEntity(owner);
		if (!ShowItems.launch(server, source, launchPosition(1.0F), flightDirection(), inheritedFireworks, program, fired,
				null, this, fired + 1 == capacity)) {
			waitTicks = salvoInterval();
			return;
		}
		recordLaunch(server, owner);
		if (capacity == 6 && !mounted() && !isGlued() && onGround()) {
			setDeltaMovement(getDeltaMovement().subtract(flightDirection().scale(0.08)));
			wakePhysics();
		}
		entityData.set(FIRED, ++fired);
		if (fired == capacity) {
			completeRackShot(server);
			if (capacity == 8 && source instanceof ServerPlayer player) {
				YearEchoCriteriaTriggers.SKY_RIDER.get().trigger(player);
			}
			waitTicks = 0;
			clearChainDetonation();
			clearBurningFuse();
		} else {
			waitTicks = salvoInterval();
		}
	}

	private int salvoInterval() {
		if (salvoCapacity() == 6) return FireworkProgram.DEFAULT_INTERVAL;
		return program == null ? FireworkProgram.DEFAULT_INTERVAL : program.interval();
	}

	private static Vec3 mouthCenter(OrientedBox carrier) {
		return carrier.center().add(carrier.axisY().scale(carrier.halfExtents().y));
	}

	private static OrientedBox mouthZone(OrientedBox carrier) {
		Vec3 half = carrier.halfExtents();
		Vec3 center = mouthCenter(carrier).add(carrier.axisY().scale((BasinCapture.CONTACT_MARGIN - MOUTH_CONTACT_DEPTH) * 0.5));
		return new OrientedBox(center,
				new Vec3(half.x - 0.05, (BasinCapture.CONTACT_MARGIN + MOUTH_CONTACT_DEPTH) * 0.5, half.z - 0.05),
				carrier.axisX(), carrier.axisY(), carrier.axisZ());
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(WATERPROOF, false);
		builder.define(RACKED, false);
		builder.define(LOAD, ItemStack.EMPTY);
		builder.define(FUSE_TOTAL_TICKS, 1);
		builder.define(FIRED, 0);
	}

	public abstract void ignite(@Nullable UUID owner);

	public abstract void setFuseTicks(int ticks);

	public void igniteFromWire(@Nullable UUID owner) {
		if (isRemoved()) return;
		if (isIgnited() || isSpentTube()) {
			return;
		}
		ignite(owner);
		// 保留最后一刻倒计时，触发正常的起飞或发射流程。
		beginCountdown(1);
	}

	public abstract boolean isIgnited();

	public abstract int getFuseTicks();

	public int getFuseTotalTicks() {
		return entityData.get(FUSE_TOTAL_TICKS);
	}

	public boolean shouldHideFuse() {
		return isSpentTube() || isIgnited() && getFuseTicks() <= 0;
	}

	public float fuseRemainingRatio(float partialTick) {
		if (shouldHideFuse()) {
			return 0;
		}
		return isIgnited() ? Mth.clamp((getFuseTicks() - partialTick) / getFuseTotalTicks(), 0, 1) : 1;
	}

	public boolean isPyroActive() {
		return isIgnited() && !shouldHideFuse();
	}

	public float remainingFuseTicks(float partialTick) {
		return isPyroActive() ? Math.max(0, getFuseTicks() - partialTick) : 0;
	}

	public long lastShotTime() {
		return lastShot;
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
		super.onSyncedDataUpdated(key);
		if (key == RACKED) {
			refreshContactBoundingBox();
		}
		if (key == FIRED && level().isClientSide() && tickCount > 0 && entityData.get(FIRED) > 0) {
			lastShot = level().getGameTime();
		}
	}

	public abstract int getFlightTicks();

	public boolean isWaterproof() {
		return entityData.get(WATERPROOF);
	}

	public void setWaterproof(boolean waterproof) {
		entityData.set(WATERPROOF, waterproof);
	}

	protected InteractionResult tryInteractWaxing(Player player, InteractionHand hand) {
		if (isIgnited()) {
			return InteractionResult.PASS;
		}
		return PropInteractionUtil.tryWaxOrUnwax(this, player, hand, isWaterproof(), this::setWaterproof);
	}

	public @Nullable Fireworks getFireworks() {
		return inheritedFireworks;
	}

	public void setFireworks(@Nullable Fireworks fireworks) {
		this.inheritedFireworks = fireworks;
		ItemStack stack = baseStack();
		if (fireworks == null) { stack.remove(DataComponents.FIREWORKS); } else { stack.set(DataComponents.FIREWORKS, fireworks); }
		entityData.set(LOAD, stack);
	}

	public List<FireworkExplosion> inheritedExplosions() {
		return inheritedFireworks == null ? List.of() : inheritedFireworks.explosions();
	}

	protected int flightDurationBonusTicks(int ticksPerExtraLevel) {
		if (inheritedFireworks == null || inheritedFireworks.flightDuration() <= 1) {
			return 0;
		}
		return (inheritedFireworks.flightDuration() - 1) * ticksPerExtraLevel;
	}

	private ItemStack baseStack() {
		ItemStack stored = entityData.get(LOAD);
		if (!stored.isEmpty()) return stored.copyWithCount(1);
		if (this instanceof FireworkTubeEntity firework) {
			if (firework.isSkyMonkey()) return new ItemStack(YearEchoItems.SKY_MONKEY.get());
			if (firework.isRocket()) return new ItemStack(Items.FIREWORK_ROCKET);
			return new ItemStack(firework.isLongTube() ? YearEchoItems.FIREWORK_TUBE_LONG.get() : YearEchoItems.FIREWORK_TUBE_NORMAL.get());
		}
		return new ItemStack(this instanceof LargeFireworkTubeEntity ? YearEchoItems.FIREWORK_TUBE_LARGE.get() : YearEchoItems.FIRECRACKER_TWO_STAGE.get());
	}

	public ItemStack recoveryStack() {
		ItemStack stack = baseStack();
		ShowItems.progress(stack, entityData.get(FIRED));
		if (isWaterproof()) { stack.set(YearEchoDataComponents.HONEYCOMB_WATERPROOF.get(), true); } else { stack.remove(YearEchoDataComponents.HONEYCOMB_WATERPROOF.get()); }
		return stack;
	}

	protected abstract void clearBurningFuse();

	protected void resetFuseExposure() {
		fuseEnvironmentExposed = false;
	}

	protected void armChainDetonation(long targetTick) {
		if (!isChainDetonationScheduled() || targetTick < chainDetonateTick) {
			chainDetonateTick = targetTick;
		}
		fuseEnvironmentExposed = true;
	}

	protected boolean isChainDetonationScheduled() {
		return chainDetonateTick != UNSET_CHAIN_DETONATE_TICK;
	}

	protected boolean isChainDetonationDue(ServerLevel server) {
		return isChainDetonationScheduled() && FuseState.now(server) >= chainDetonateTick;
	}

	protected void clearChainDetonation() {
		chainDetonateTick = UNSET_CHAIN_DETONATE_TICK;
	}

	public boolean splashFuse(ServerLevel server, float chance) {
		if (!isIgnited() || getFuseTicks() <= 0 || isWaterproof() || !FuseExposure.roll(server, chance, position())) {
			return false;
		}
		ItemStack paused = baseStack();
		FuseExposure.saveRemaining(paused, getFuseTicks());
		entityData.set(LOAD, paused);
		fuseEnvironmentExposed = true;
		clearBurningFuse();
		clearChainDetonation();
		return true;
	}

	@Override
	public void tick() {
		if (isSalvo() && !getPassengers().isEmpty() && level() instanceof ServerLevel) { ejectPassengers(); }
		updateRack();

		if (level() instanceof ServerLevel) {
			for (Entity passenger : getPassengers()) {
				if (passenger instanceof FlyingBasinEntity basin) {
					basin.stopRiding();
					if (basin.getVehicle() == null) {
						attachBasin(basin);
					}
				}
			}
		}
		super.tick();
	}

	private void updateRack() {
		if (rack != null && level() instanceof ServerLevel server && server.hasChunkAt(rack)) {
			Vec3 base = FireworkRack.base(server, rack, rackSlot);
			if (base == null) {
				releaseRack();
			} else {
				if (restoreRackPose) {
					// A save can contain the old spacing. Preserve the aim but re-seat the foot.
					alignRack(rack, base, flightDirection());
				}
				boolean powered = server.hasNeighborSignal(rack);
				if (powered && !rackPowered && !isSpentTube() && !isIgnited()) {
					FireworkRack.start(server, rack, null);
				}
				rackPowered = powered;
			}
		}
	}

	@Override
	protected void afterPhysicsTick() {
		if (level() instanceof ServerLevel server
				&& !isRemoved()
				&& isIgnited()
				&& getFuseTicks() > 0
				&& !isWaterproof()
				&& !isChainDetonationScheduled()) {
			float chance = FuseExposure.exposure(server, position(), getBoundingBox());
			if (chance > 0.0F && !fuseEnvironmentExposed) {
				fuseEnvironmentExposed = true;
				splashFuse(server, chance);
			} else {
				if (chance == 0.0F) {
					resetFuseExposure();
				}
			}
		}
	}

	public void markTntImpulse(PrimedTnt source) {
		customTntSourceId = source.getId();
		customTntImpulseTick = level().getGameTime();
	}

	public boolean hasTntImpulse(PrimedTnt source) {
		return customTntSourceId == source.getId() && customTntImpulseTick == level().getGameTime();
	}

	@Override
	protected void readAdditionalSaveData(ValueInput values) {
		super.readAdditionalSaveData(values);
		CompoundTag tag = values.read("firework_carrier_entity", CompoundTag.CODEC).orElseGet(CompoundTag::new);
		program = FireworkProgram.decode(tag.getStringOr("ShowProgram", ""));
		int fired = Math.min(salvoCapacity(), Math.max(0, tag.getIntOr("ShowFired", 0)));
		waitTicks = Math.min(40, Math.max(0, tag.getIntOr("ShowWait", 0)));
		rack = tag.contains("ShowRack") ? BlockPos.of(tag.getLongOr("ShowRack", 0L)) : null;
		rackSlot = tag.getIntOr("RackSlot", 0);
		rackOrder = tag.getLongOr("RackOrder", 0L);
		rackPowered = tag.getBooleanOr("RackPower", false);
		sequential = tag.getBooleanOr("RackSequential", false);

		initiator = tag.getStringOr("RackInitiator", "");
		entityData.set(RACKED, rack != null);
		restoreRackPose = rack != null;
		setWaterproof(tag.getBooleanOr("HoneycombWaterproof", false));
		entityData.set(FUSE_TOTAL_TICKS, Math.max(1, tag.getIntOr("FuseTotalTicks", 1)));
		fuseEnvironmentExposed = tag.getBooleanOr(FUSE_EXPOSED_TAG, false);
		chainDetonateTick = tag.contains(CHAIN_DETONATE_TICK_TAG)
				? tag.getLongOr(CHAIN_DETONATE_TICK_TAG, 0L) : UNSET_CHAIN_DETONATE_TICK;
		inheritedFireworks = tag.contains(FIREWORKS_TAG)
				? Fireworks.CODEC.parse(NbtOps.INSTANCE, tag.get(FIREWORKS_TAG)).result().orElse(null)
				: null;
		ItemStack stored = values.read("ShowLoad", ItemStack.CODEC).orElse(ItemStack.EMPTY);
		if (!stored.isEmpty() && stored.is(baseStack().getItem())) {
			loadProgram(stored);
		} else {
			ItemStack legacy = baseStack();
			if (program != null) { ShowItems.write(legacy, program.encode()); }
			ShowItems.progress(legacy, fired);
			entityData.set(LOAD, legacy);
			entityData.set(FIRED, fired);
			if (inheritedFireworks != null) { setFireworks(inheritedFireworks); }
		}
		boolean ignited = tag.getBooleanOr("Ignited", false);
		if (!tag.contains("ShowWait") && ignited && tag.getIntOr("FuseTicks", 0) == 0 && entityData.get(FIRED) > 0 && !isSpentTube()) {
			waitTicks = salvoInterval();
		}
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput values) {
		super.addAdditionalSaveData(values);
		CompoundTag tag = new CompoundTag();
		if (isWaterproof()) {
			tag.putBoolean("HoneycombWaterproof", true);
		}
		values.store("ShowLoad", ItemStack.CODEC, recoveryStack());
		if (waitTicks > 0) { tag.putInt("ShowWait", waitTicks); }
		if (rack != null) { tag.putInt("RackSlot", rackSlot);
			tag.putLong("RackOrder", rackOrder);
			tag.putBoolean("RackPower", rackPowered);
			tag.putBoolean("RackSequential", sequential);

			tag.putString("RackInitiator", initiator);
			tag.putLong("ShowRack", rack.asLong()); }
		tag.putInt("FuseTotalTicks", getFuseTotalTicks());
		tag.putBoolean(FUSE_EXPOSED_TAG, fuseEnvironmentExposed);
		if (isChainDetonationScheduled()) {
			tag.putLong(CHAIN_DETONATE_TICK_TAG, chainDetonateTick);
		}
		values.store("firework_carrier_entity", CompoundTag.CODEC, tag);
	}

	protected Vec3 flightDirection() {
		return FireworkFlightUtil.direction(EntityContactBoxes.rotation(this, 1.0F));
	}

	protected Vec3 barrelPoint(double height) {
		return EntityContactBoxes.localToWorldPosition(this, new Vec3(0.0, height, 0.0), 1.0F);
	}

	protected void addLocalParticle(ParticleOptions particle, Vec3 origin, Vec3 velocity) {
		level().addParticle(particle, origin.x, origin.y, origin.z, velocity.x, velocity.y, velocity.z);
	}

	protected Vec3 exhaustSpread(double amount) {
		return EntityContactBoxes.localToWorldVector(this,
				new Vec3(random.nextGaussian() * amount, 0.0, random.nextGaussian() * amount), 1.0F);
	}

	protected void sendLaunchVisual(ServerLevel server, Vec3 position) {
		PacketDistributor.sendToPlayersTrackingChunk(server, ChunkPos.containing(BlockPos.containing(position)),
				new FirecrackerBurstPayload(position, FirecrackerBurstPayload.Style.LAUNCH));
	}

	protected void sendBurstVisual(ServerLevel server, Vec3 position, boolean large) {
		PacketDistributor.sendToPlayersTrackingChunk(server, ChunkPos.containing(BlockPos.containing(position)),
				new FireworkBurstPayload(position, large, inheritedExplosions()));
	}

	protected void claimBasin() {
		if (isSalvo()) {
			return;
		}
		if (!(level() instanceof ServerLevel server) || !isAddedToLevel() || isRemoved() || carriedBasin() != null) {
			return;
		}

		OrientedBox top = mouthZone(EntityContactBoxes.at(this));
		BasinCapture.catchBasin(this, server, top, top);
	}

	@Override
	public void move(@NotNull MoverType type, @NotNull Vec3 movement) {
		super.move(type, movement);
		if (level() instanceof ServerLevel) {
			FlyingBasinEntity basin = carriedBasin();
			if (basin != null) {
				updateBasinSupport(basin);
			}
		}
	}

	protected boolean moveInFlight(ServerLevel server, Vec3 movement) {
		Vec3 oldPosition = position();
		OrientedBox oldTop = mouthZone(EntityContactBoxes.at(this));
		move(MoverType.SELF, movement);
		OrientedBox newTop = mouthZone(EntityContactBoxes.at(this));
		Vec3 axis = oldTop.axisY();
		if (movement.dot(axis) <= 0.0
				|| newTop.center().subtract(oldTop.center()).dot(axis) < 0.0
				|| carriedBasin() != null
				|| level() != server
				|| BasinContacts.movedDiscontinuously(this, oldPosition)) {
			return false;
		}

		boolean caught = BasinCapture.catchBasin(this, server, oldTop, newTop);
		if (!caught) {
			Vec3 endPosition = position();
			BasinContacts.queueCarrierCatch(server, () -> {
				if (isAlive() && level() == server && carriedBasin() == null && position().equals(endPosition)) {
					BasinCapture.catchBasin(this, server, oldTop, newTop);
				}
			});
		}
		if (caught && (horizontalCollision || verticalCollision)) {
			Vec3 remainder = movement.subtract(position().subtract(oldPosition));
			AABB remainingPath = getBoundingBox().expandTowards(remainder);
			if (server.getBlockCollisions(this, remainingPath).iterator().hasNext()
					|| !server.noCollision(this, getBoundingBox().move(remainder))) {
				return false;
			}
			setDeltaMovement(movement);
		}
		return caught;
	}

	boolean attachBasin(FlyingBasinEntity basin) {
		if (isSalvo()) return false;
		if (!isAlive() || carriedBasin() != null || !basin.isAlive() || basin.isPassenger() || basin.level() != level()) {
			return false;
		}
		basin.setTopSupport(this);
		supportedBasin = basin;
		basin.setDeltaMovement(Vec3.ZERO);
		basin.setAngularVelocity(0.0F, 0.0F, 0.0F);
		basin.setAirborne(false);
		if (!updateBasinSupport(basin)) {
			return false;
		}
		return hasValidBasin(basin);
	}

	private boolean hasValidBasin(FlyingBasinEntity basin) {
		return isAlive()
				&& isAddedToLevel()
				&& basin.isAlive()
				&& basin.isAddedToLevel()
				&& basin.level() == level()
				&& basin.hasTopSupport(this);
	}

	public @Nullable FlyingBasinEntity carriedBasin() {
		return supportedBasin != null && hasValidBasin(supportedBasin) ? supportedBasin : null;
	}

	@Override
	protected boolean supportsPropTop() {
		return !isSalvo() && isAlive();
	}

	@Override
	protected boolean canAddPassenger(@NotNull Entity passenger) {
		return !isSalvo() && !(passenger instanceof FlyingBasinEntity) && super.canAddPassenger(passenger);
	}

	private boolean updateBasinSupport(FlyingBasinEntity basin) {
		if (basin.followTopSupport(this)) {
			return true;
		}
		basin.setTopSupport(null);
		supportedBasin = null;
		return false;
	}

	@Override
	public void remove(@NotNull RemovalReason reason) {
		FlyingBasinEntity basin = carriedBasin();
		if (level() instanceof ServerLevel && basin != null && reason.shouldDestroy()) {
			basin.setTopSupport(null);
			basin.onFireworkReleased(getDeltaMovement());
		}
		super.remove(reason);
	}

	@Override
	protected void removePassenger(@NotNull Entity passenger) {
		super.removePassenger(passenger);
		RemovalReason reason = getRemovalReason();
		if (level() instanceof ServerLevel && passenger instanceof FlyingBasinEntity basin && !basin.isRemoved()
				&& reason != null && reason.shouldDestroy()) {
			basin.onFireworkReleased(getDeltaMovement());
		}
	}
}
