package top.ctnstudio.yearecho.world.entity.firework;

import top.ctnstudio.yearecho.util.server.firecracker.FuseInventory;
import top.ctnstudio.yearecho.common.advancement.FestivalAchievements;
import top.ctnstudio.yearecho.common.firework.CrackerProgram;
import top.ctnstudio.yearecho.server.firecracker.FirecrackerScheduler;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.ctnstudio.yearecho.common.firework.ShowItems;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import top.ctnstudio.yearecho.api.firecracker.IChainIgnitable;
import top.ctnstudio.yearecho.common.gameplay.firecracker.fuse.FuseState;
import top.ctnstudio.yearecho.common.resource.FireworkLocators;
import top.ctnstudio.yearecho.network.clientbound.FirecrackerBurstPayload.Style;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.registry.YearEchoEntityTypes;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.registry.YearEchoSounds;
import top.ctnstudio.yearecho.server.firecracker.FirecrackerExplosion;
import top.ctnstudio.yearecho.server.firecracker.FuseExposure;
import top.ctnstudio.yearecho.server.firecracker.PyroProgress;
import top.ctnstudio.yearecho.server.physics.PropTicks;
import top.ctnstudio.yearecho.util.entity.PropInteractionUtil;
import top.ctnstudio.yearecho.util.firecracker.FirecrackerWaterproof;
import top.ctnstudio.yearecho.util.firecracker.FuseIgnitionUtil;
import top.ctnstudio.yearecho.world.entity.physics.PhysicsPropEntity;
import top.ctnstudio.yearecho.world.item.decoration.IncenseItem;
import top.ctnstudio.yearecho.world.item.firecracker.FirecrackerChainItem;

public class FirecrackerChainEntity extends PhysicsPropEntity implements GeoEntity, IChainIgnitable {
	public static final int STRING_CRACKER_COUNT = FireworkLocators.BURSTS.size();
	public static final int STRING_POP_INTERVAL_TICKS = 2;
	public static final int SECTIONS = 6;
	public static final int PER_SECTION = STRING_CRACKER_COUNT / SECTIONS;
	private static final String ITEM_TAG = "Item";
	private static final String BURNING_TAG = "Burning";
	private static final String POPPED_COUNT_TAG = "PoppedCount";
	private static final String NEXT_POP_DELAY_TAG = "NextPopDelay";
	private static final String OWNER_TAG = "Owner";
	private static final long UNSET_CHAIN_TRIGGER_TICK = Long.MIN_VALUE;
	private static final String CHAIN_TRIGGER_TICK_TAG = "ChainTriggerTick";

	private static final EntityDataAccessor<ItemStack> ITEM = SynchedEntityData.defineId(
			FirecrackerChainEntity.class, EntityDataSerializers.ITEM_STACK);
	private static final EntityDataAccessor<CompoundTag> JOINTS = SynchedEntityData.defineId(
			FirecrackerChainEntity.class, YearEchoDataComponents.SECTION_DATA);
	private static final EntityDataAccessor<Boolean> END_OCCUPIED = SynchedEntityData.defineId(
			FirecrackerChainEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> BURNING = SynchedEntityData.defineId(
			FirecrackerChainEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Long> NEXT_POP = SynchedEntityData.defineId(
			FirecrackerChainEntity.class, EntityDataSerializers.LONG);
	private static final EntityDataAccessor<Integer> POPPED_COUNT = SynchedEntityData.defineId(
			FirecrackerChainEntity.class, EntityDataSerializers.INT);

	private final AnimatableInstanceCache animatableCache = GeckoLibUtil.createInstanceCache(this);
	private final ChainBodyPhysics links = new ChainBodyPhysics();
	private int nextPopDelay;
	private boolean environmentExposed;
	private long chainTriggerTick = UNSET_CHAIN_TRIGGER_TICK;
	@Nullable
	private UUID burnOwner;
	private UUID slimePlacer;

	public FirecrackerChainEntity(EntityType<? extends FirecrackerChainEntity> type, Level level) {
		super(type, level);
		refreshContactBoundingBox();
	}

	public static void burnSingle(ServerLevel server, Player player, InteractionHand hand, ItemStack single) {
		player.getCooldowns().addCooldown(single, FirecrackerChainItem.remaining(single) * STRING_POP_INTERVAL_TICKS);
		continueSingle(server, player, hand, single, FuseState.now(server));
	}

	private static void continueSingle(ServerLevel server, Player player, InteractionHand hand, ItemStack single, long due) {
		if (!player.isAlive() || player.level() != server) {
			return;
		}
		if (FuseExposure.tickStack(server, single, player) && !single.has(YearEchoDataComponents.FUSE.get())) {
			player.getInventory().placeItemBackInInventory(single);
			player.getCooldowns().removeCooldown(player.getCooldowns().getCooldownGroup(single));
			return;
		}
		if (FuseState.now(server) >= due) {
			popHeld(server, single, single.get(YearEchoDataComponents.FUSE.get()), FuseExposure.handPoint(player, hand));
			if (single.isEmpty()) {
				return;
			}
			due += STRING_POP_INTERVAL_TICKS;
		}
		long next = due;
		FirecrackerScheduler.queue(server, () -> continueSingle(server, player, hand, single, next));
	}

	public static void startHeld(ServerLevel server, Player player, ItemStack stack) {
		if (!stack.is(YearEchoItems.FIRECRACKER_CHAIN.get())) {
			return;
		}
		if (player.getMainHandItem() != stack && player.getOffhandItem() != stack) {
			return;
		}
		FuseState fuse = stack.get(YearEchoDataComponents.FUSE.get());
		if (fuse == null) {
			return;
		}
		if (fuse.wasEnvironmentExposed()) {
			int full = FirecrackerChainItem.remaining(stack) * STRING_POP_INTERVAL_TICKS;
			long now = FuseState.now(server);
			var resumed = new FuseState(fuse.id(), full, Math.min(fuse.deadline(), now + full), fuse.owner());
			FuseInventory.write(stack, resumed.withEnvironmentExposed(true));
			return;
		}
		int duration = (FirecrackerChainItem.remaining(stack) - 1) * STRING_POP_INTERVAL_TICKS;
		stack.set(YearEchoDataComponents.FUSE.get(), new FuseState(fuse.id(), Math.max(1, duration),
				FuseState.now(server) + duration, fuse.owner()));
		popHeld(server, stack, fuse, grip(player, stack));
	}

	public static void trigger(ServerLevel server, Vec3 origin, UUID owner, int popped, ItemStack stack) {
		YearEchoSounds.igniteChain(server, origin);
		if (popped == 0) {
			PyroProgress.stringPop(server, null, owner);
		}
		Vec3 base = origin.add(0, -0.5, 0);
		for (int index = popped; index < FireworkLocators.BURSTS.size(); index++) {
			int delay = (index - popped) * FirecrackerChainEntity.STRING_POP_INTERVAL_TICKS;
			Vec3 pos = base.add(FireworkLocators.BURSTS.get(index));
			boolean finale = index == FireworkLocators.BURSTS.size() - 1;
			int appearance = CrackerProgram.appearance(stack, stack.is(YearEchoItems.FIRECRACKER_CHAIN.get()) ? index : 0);
			scheduleDelayed(server, delay, () -> FirecrackerExplosion.burstLight(server, pos, null, owner,
					finale ? Style.CHAIN_FINALE : Style.CHAIN_POP, appearance));
		}
	}

	private static void scheduleDelayed(ServerLevel server, int delayTicks, Runnable action) {
		if (delayTicks <= 0) {
			action.run();
			return;
		}
		FirecrackerScheduler.queue(server, () -> scheduleDelayed(server, delayTicks - 1, action));
	}

	public static boolean isPopping(ItemStack stack) {
		FuseState fuse = stack.get(YearEchoDataComponents.FUSE.get());
		if (fuse == null || fuse.isBlastIgnited()) {
			return false;
		}
		int initialPops = fuse.duration() / STRING_POP_INTERVAL_TICKS;
		return initialPops >= FirecrackerChainItem.remaining(stack) && initialPops <= STRING_CRACKER_COUNT;
	}

	public static boolean tickHeld(ServerLevel server, Player player, ItemStack stack, long now) {
		FuseState fuse = stack.get(YearEchoDataComponents.FUSE.get());
		if (fuse == null) {
			return false;
		}
		if (!isPopping(stack)) {
			startHeld(server, player, stack);
			return true;
		}
		int afterNext = FirecrackerChainItem.remaining(stack) - 1;
		if (now < fuse.deadline() - (long) afterNext * STRING_POP_INTERVAL_TICKS) {
			return false;
		}
		popHeld(server, stack, fuse, grip(player, stack));
		return true;
	}

	private static Vec3 grip(Player player, ItemStack stack) {
		if (player.getMainHandItem() == stack) {
			return FuseExposure.handPoint(player, InteractionHand.MAIN_HAND);
		}
		if (player.getOffhandItem() == stack) {
			return FuseExposure.handPoint(player, InteractionHand.OFF_HAND);
		}
		return player.getEyePosition();
	}

	private static void popHeld(ServerLevel server, ItemStack stack, FuseState fuse, Vec3 grip) {
		int index = FirecrackerChainItem.popped(stack);
		Vec3 point = grip.add(0, -1, 0).add(FireworkLocators.BURSTS.get(index));
		if (index == 0) {
			PyroProgress.settle(server, fuse, true, null, () -> PyroProgress.stringPop(server, null, fuse.owner()));
		}
		boolean finale = index + 1 == STRING_CRACKER_COUNT;
		// 手持时只发送声音和粒子效果。
		FirecrackerExplosion.sendEffect(server, point, finale ? Style.CHAIN_FINALE : Style.CHAIN_POP, CrackerProgram.appearance(stack, index));
		if (finale) {
			stack.setCount(0);
		} else {
			FirecrackerChainItem.setRemaining(stack, STRING_CRACKER_COUNT - index - 1);
		}
	}

	public void markSlimePlacement(UUID placer) {
		slimePlacer = placer;
	}

	public static FirecrackerChainEntity create(Level level, ItemStack stack) {
		EntityType<FirecrackerChainEntity> type = YearEchoEntityTypes.FIRECRACKER_CHAIN.get();
		FirecrackerChainEntity entity = new FirecrackerChainEntity(type, level);
		entity.setItem(stack);
		return entity;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(ITEM, ItemStack.EMPTY);
		builder.define(JOINTS, new CompoundTag());
		builder.define(END_OCCUPIED, false);
		builder.define(BURNING, false);
		builder.define(POPPED_COUNT, 0);
		builder.define(NEXT_POP, 0L);
	}

	public float remainingPopTicks(float partial) {
		return isBurning() ? Math.max(0, entityData.get(NEXT_POP) - level().getGameTime() - partial) : 0;
	}

	private void schedulePop(int delay) {
		nextPopDelay = delay;
		entityData.set(NEXT_POP, Math.max(level().getGameTime(), chainTriggerTick) + delay);
	}

	public void resume(ServerLevel server, FuseState fuse) {
		ignite(server, fuse.owner());
		int untilNext = fuse.remaining(FuseState.now(server))
				- (STRING_CRACKER_COUNT - 1 - getPoppedCount()) * STRING_POP_INTERVAL_TICKS;
		schedulePop(Math.clamp(untilNext, 1, STRING_POP_INTERVAL_TICKS));
	}

	public boolean isBurning() {
		return entityData.get(BURNING);
	}

	public boolean endOccupied() {
		return level() instanceof ServerLevel ? PropTicks.hasRopeChild(this, FirecrackerChainEntity.class)
				: entityData.get(END_OCCUPIED);
	}

	public int getPoppedCount() {
		return entityData.get(POPPED_COUNT);
	}

	public AABB localContactBounds() {
		return YearEchoEntityTypes.FIRECRACKER_CHAIN_BOUNDS;
	}

	public double modelHeight() {
		return localContactBounds().getYsize();
	}

	public Vec3 localTop() {
		return new Vec3(0.0, modelHeight(), 0.0);
	}

	private void setItem(ItemStack stack) {
		ItemStack item = stack.copyWithCount(1);
		item.remove(YearEchoDataComponents.FUSE.get());
		entityData.set(ITEM, item);
		entityData.set(POPPED_COUNT, FirecrackerChainItem.popped(item));
	}

	public ItemStack recoveryStack() {
		ItemStack item = entityData.get(ITEM);
		ItemStack result = item.isEmpty() ? new ItemStack(YearEchoItems.FIRECRACKER_CHAIN.get()) : item.copyWithCount(1);
		FirecrackerChainItem.setRemaining(result, STRING_CRACKER_COUNT - getPoppedCount());
		return result;
	}

	public void ignite(ServerLevel server, @Nullable UUID owner) {
		if (isRemoved() || isBurning() || !FuseExposure.canLight(this, entityData.get(ITEM))) {
			return;
		}

		ItemStack item = recoveryStack();
		int saved = FuseExposure.takeRemaining(item);
		if (saved > 0) {
			setItem(item);
		}
		environmentExposed = saved > 0 && FuseExposure.exposure(server, position(), getBoundingBox()) > 0;
		this.burnOwner = owner;
		YearEchoSounds.ignite(server, this);
		entityData.set(BURNING, true);
		PyroProgress.entityLit(this, burnOwner);
		schedulePop(saved == 0 ? STRING_POP_INTERVAL_TICKS : 1 + (saved - 1) % STRING_POP_INTERVAL_TICKS);
	}

	public void igniteFromWire(ServerLevel server, @Nullable UUID owner) {
		if (isRemoved() || isBurning() || !FuseExposure.canLight(this, entityData.get(ITEM))) {
			return;
		}
		ignite(server, owner);
		schedulePop(1);
	}

	public void igniteForChain(ServerLevel server, @Nullable UUID owner) {
		igniteForChainDetonation(server, owner);
	}

	@Override
	public void armChainFuse(ServerLevel server, @Nullable UUID owner, long targetTick) {
		if (isRemoved() || isBurning() || !FuseExposure.canLight(this, entityData.get(ITEM))) {
			return;
		}
		if (owner != null) {
			burnOwner = owner;
		}
		environmentExposed = false;
		entityData.set(BURNING, true);
		PyroProgress.entityLit(this, burnOwner);
		if (chainTriggerTick == UNSET_CHAIN_TRIGGER_TICK || targetTick < chainTriggerTick) {
			chainTriggerTick = targetTick;
		}
		schedulePop(STRING_POP_INTERVAL_TICKS);
	}

	public void detonateNow(ServerLevel server, @Nullable UUID owner) {
		if (isRemoved()) {
			return;
		}
		ignite(server, owner);
	}

	@Override
	public boolean usesRopeSolver() {
		return true;
	}

	@Override
	public void sleepPhysics() {
		super.sleepPhysics();
		links.rest();
		entityData.set(JOINTS, links.encode());
	}

	public ChainBodyPhysics links() {
		return links;
	}

	public ChainBodyPhysics.Pose pose(float partial) {
		return links.pose(getPosition(partial), getPhysicsRotation(partial), partial);
	}

	public Vec3 burstPosition(int index) {
		return pose(1).locator(ChainBodyPhysics.TAIL - index / PER_SECTION, FireworkLocators.BURSTS.get(index));
	}

	public Vec3 sparkPosition() {
		int popped = getPoppedCount();
		return popped == 0 ? pose(1).locator(ChainBodyPhysics.TAIL, FireworkLocators.CHAIN_SPARK)
				: burstPosition(Math.min(popped, STRING_CRACKER_COUNT - 1));
	}

	@Override
	public Vec3 ropeAnchorPoint(Entity anchor) {
		return anchor instanceof FirecrackerChainEntity parent ? parent.pose(1).end(SECTIONS) : super.ropeAnchorPoint(anchor);
	}

	@Override
	protected void afterPhysicsTick() {
		if (isRemoved()) return;
		if (!(level() instanceof ServerLevel server)) {
			links.receive(entityData.get(JOINTS));
			refreshContactBoundingBox();
			return;
		}
		if (!isPhysicsSleeping()) {
			entityData.set(JOINTS, links.encode());
		}
		entityData.set(END_OCCUPIED, endOccupied());
		if (!isBurning() && FuseIgnitionUtil.isInLavaHazard(server, this)) {
			detonateNow(server, burnOwner);
			return;
		}
		if (chainTriggerTick != UNSET_CHAIN_TRIGGER_TICK) {
			if (FuseState.now(server) < chainTriggerTick) {
				return;
			}
			chainTriggerTick = UNSET_CHAIN_TRIGGER_TICK;
		}
		if (!isBurning() && FuseIgnitionUtil.isTouchingFireHazard(server, this)) {
			ignite(server, burnOwner);
		}
		if (!isBurning() || extinguishOnExposure(server)) {
			return;
		}

		if (nextPopDelay > 0 && --nextPopDelay > 0) {
			return;
		}
		int popped = getPoppedCount();
		if (popped >= STRING_CRACKER_COUNT) {
			discard();
			return;
		}
		popSection(server, popped);
	}

	private boolean extinguishOnExposure(ServerLevel server) {
		if (FirecrackerWaterproof.isWaterproof(entityData.get(ITEM))) return false;

		float chance = FuseExposure.exposure(server, position(), getBoundingBox());
		boolean wasExposed = environmentExposed;
		environmentExposed = chance > 0;
		if (!environmentExposed || wasExposed || !FuseExposure.roll(server, chance, position())) {
			return false;
		}

		ItemStack paused = recoveryStack();
		int laterPops = STRING_CRACKER_COUNT - getPoppedCount() - 1;
		FuseExposure.saveRemaining(paused, laterPops * STRING_POP_INTERVAL_TICKS + Math.max(1, nextPopDelay));
		setItem(paused);
		entityData.set(BURNING, false);
		return true;
	}

	private void popSection(ServerLevel server, int popped) {
		Vec3 popPos = burstPosition(popped);
		int section = ChainBodyPhysics.TAIL - popped / PER_SECTION;
		Vec3 recoil = pose(1).box(section, 0).center().subtract(popPos).normalize().scale(0.05);
		wakePhysics();
		if (section == 0) {
			setDeltaMovement(getDeltaMovement().add(recoil));
		} else {
			links.impulse(section, recoil);
		}
		boolean finale = popped == STRING_CRACKER_COUNT - 1;
		entityData.set(POPPED_COUNT, popped + 1);
		if (popped == 0) {
			PyroProgress.stringPop(server, this, burnOwner);
			if (isGlued()) { PyroProgress.award(server, slimePlacer, "slime_glue_wall_ceiling"); }
		}
		FirecrackerExplosion.burstLight(server, popPos, this, burnOwner, finale ? Style.CHAIN_FINALE : Style.CHAIN_POP);
		if (finale) {
			passFire(server);
			discard();
		} else {
			schedulePop(STRING_POP_INTERVAL_TICKS);
		}
	}

	@Override
	public boolean hurtServer(ServerLevel server, DamageSource source, float amount) {
		return false;
	}

	private void passFire(ServerLevel server) {
		PyroProgress.completedString(server, this, burnOwner);
		if (resolveRopeAnchor(server) instanceof FirecrackerChainEntity parent) {
			relay(server, parent);
		}
		if (PropTicks.ropeChild(this, FirecrackerChainEntity.class) instanceof FirecrackerChainEntity child) {
			relay(server, child);
		}
	}

	private void relay(ServerLevel server, FirecrackerChainEntity next) {
		if (next.isBurning() || next.isRemoved()) return;
		PyroProgress.relayString(server, this, burnOwner, () -> next.ignite(server, burnOwner));
		next.chainTriggerTick = FuseState.now(server) + 1;
	}

	@Override
	public boolean skipAttackInteraction(@NotNull Entity attacker) {
		if (!(attacker instanceof Player player)) {
			return super.skipAttackInteraction(attacker);
		}
		if (!isAirborne() && !isBurning()) {
			PropInteractionUtil.breakByPlayer(this, player, recoveryStack(), SoundEvents.BAMBOO_BREAK, 0.7F, 1.0F);
		}
		return true;
	}

	@Override
	public ItemStack getPickResult() {
		return ShowItems.pick(recoveryStack());
	}

	@Override
	public @NotNull InteractionResult interact(@NotNull Player player, @NotNull InteractionHand hand, Vec3 hitPosition) {
		if (isRemoved() || player.isSpectator() || isBurning()) {
			return InteractionResult.PASS;
		}
		ItemStack stack = player.getItemInHand(hand);
		ItemStack item = recoveryStack();
		InteractionResult waxing = PropInteractionUtil.tryWaxOrUnwax(this, player, hand,
				FirecrackerWaterproof.hasCoating(item), coated -> setItem(coated
						? FirecrackerWaterproof.applyCoating(item) : FirecrackerWaterproof.removeCoating(item)));
		if (waxing.consumesAction()) {
			return waxing;
		}
		if (FuseIgnitionUtil.isIgniter(stack) && FuseExposure.canLight(this, item)) {
			if (level() instanceof ServerLevel server) {
				if (IncenseItem.isLit(stack)) { IncenseItem.litCracker(player); }
				FuseIgnitionUtil.consumeIgniter(player, hand, stack);
				ignite(server, player.getUUID());
				if (isBurning() && IncenseItem.isLit(stack)) {
					PyroProgress.incenseLit(server, this);
				}
			}
			return InteractionResult.SUCCESS;
		}
		if (PropInteractionUtil.hasPendingOffhandIgnition(player, hand)) {
			return InteractionResult.PASS;
		}
		return PropInteractionUtil.recover(this, player, hand, item, SoundEvents.BAMBOO_BREAK, 0.7F, 1.0F);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput values) {
		super.readAdditionalSaveData(values);
		CompoundTag tag = values.read("simple_firework_entity", CompoundTag.CODEC).orElseGet(CompoundTag::new);
		values.read(ITEM_TAG, ItemStack.CODEC).ifPresent(this::setItem);
		entityData.set(BURNING, tag.getBooleanOr(BURNING_TAG, false));
		environmentExposed = tag.getBooleanOr("EnvironmentExposed", false);
		entityData.set(POPPED_COUNT, Math.max(0, Math.min(STRING_CRACKER_COUNT, tag.getIntOr(POPPED_COUNT_TAG, 0))));
		burnOwner = tag.read(OWNER_TAG, UUIDUtil.CODEC).orElse(null);
		slimePlacer = tag.read("SlimePlacer", UUIDUtil.CODEC).orElse(null);
		links.receive(tag);
		entityData.set(JOINTS, links.encode());
		refreshContactBoundingBox();
		chainTriggerTick = tag.contains(CHAIN_TRIGGER_TICK_TAG)
				? tag.getLongOr(CHAIN_TRIGGER_TICK_TAG, 0L) : UNSET_CHAIN_TRIGGER_TICK;
		schedulePop(tag.getIntOr(NEXT_POP_DELAY_TAG, 0));
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput values) {
		super.addAdditionalSaveData(values);
		CompoundTag tag = new CompoundTag();
		values.store(ITEM_TAG, ItemStack.CODEC, recoveryStack());
		tag.merge(links.encode());
		tag.putBoolean(BURNING_TAG, isBurning());
		tag.putBoolean("EnvironmentExposed", environmentExposed);
		tag.putInt(POPPED_COUNT_TAG, getPoppedCount());
		tag.putInt(NEXT_POP_DELAY_TAG, nextPopDelay);
		if (chainTriggerTick != UNSET_CHAIN_TRIGGER_TICK) {
			tag.putLong(CHAIN_TRIGGER_TICK_TAG, chainTriggerTick);
		}
		if (burnOwner != null) {
			tag.store(OWNER_TAG, UUIDUtil.CODEC, burnOwner);
		}
		if (slimePlacer != null) {
			tag.store("SlimePlacer", UUIDUtil.CODEC, slimePlacer);
		}
		values.store("simple_firework_entity", CompoundTag.CODEC, tag);
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return animatableCache;
	}
}
