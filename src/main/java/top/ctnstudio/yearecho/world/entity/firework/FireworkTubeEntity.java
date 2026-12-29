package top.ctnstudio.yearecho.world.entity.firework;

import top.ctnstudio.yearecho.server.firecracker.PyroProgress;
import net.minecraft.world.level.gameevent.GameEvent;
import top.ctnstudio.yearecho.api.firework.FireworkProgram;
import top.ctnstudio.yearecho.registry.YearEchoSounds;
import top.ctnstudio.yearecho.mixin.entity.FireworkRocketInvoker;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import top.ctnstudio.yearecho.registry.YearEchoEntityTypes;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import net.minecraft.server.level.ServerPlayer;
import top.ctnstudio.yearecho.common.advancement.FestivalAchievements;
import top.ctnstudio.yearecho.world.entity.festival.NianBeast;
import java.util.Comparator;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import top.ctnstudio.yearecho.util.entity.PropInteractionUtil;
import top.ctnstudio.yearecho.util.firecracker.FireworkFlightUtil;
import top.ctnstudio.yearecho.util.firecracker.FuseIgnitionUtil;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.function.BiConsumer;

public class FireworkTubeEntity extends FireworkCarrierEntity implements GeoEntity {
	private static BiConsumer<Entity, ItemStack> rocketBloom;
	public static final int DEFAULT_FUSE_TICKS = 16;
	public static final int MAX_FLIGHT_TICKS = 36;
	private static final double LAUNCH_SPEED = 0.72;
	private static final double ACCELERATION = 0.035;
	private static final double MAX_SPEED = 1.25;
	private static final double RENDER_DISTANCE_SQR = 16384.0;
	private static final String IGNITED_TAG = "Ignited";
	private static final String FUSE_TICKS_TAG = "FuseTicks";
	private static final String FLIGHT_TICKS_TAG = "FlightTicks";
	private static final String OWNER_TAG = "Owner";
	private static final EntityDataAccessor<Boolean> IGNITED = SynchedEntityData.defineId(
			FireworkTubeEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Integer> FUSE_TICKS = SynchedEntityData.defineId(
			FireworkTubeEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> FLIGHT_TICKS = SynchedEntityData.defineId(
			FireworkTubeEntity.class, EntityDataSerializers.INT);
	private final AnimatableInstanceCache animatableCache = GeckoLibUtil.createInstanceCache(this);
	@Nullable
	private UUID ownerUuid;

	public FireworkTubeEntity(EntityType<? extends FireworkTubeEntity> type, Level level) {
		super(type, level);
	}

	public boolean isLongTube() {
		return getType() == YearEchoEntityTypes.FIREWORK_TUBE_LONG.get();
	}

	public boolean isSkyMonkey() {
		return getType() == YearEchoEntityTypes.SKY_MONKEY.get();
	}

	public boolean isRocket() {
		return isSkyMonkey() || getType() == YearEchoEntityTypes.FIREWORK_ROCKET.get();
	}

	public boolean isIgnited() {
		return entityData.get(IGNITED);
	}

	public void setIgnited(boolean ignited) {
		entityData.set(IGNITED, ignited);
	}

	@Override
	protected void clearBurningFuse() {
		setIgnited(false);
		setFuseTicks(0);
		ownerUuid = null;
	}

	@Override
	public void ignite(@Nullable UUID owner) {
		if (isSpentTube()) return;
		freezePhysicsRotation();
		this.ownerUuid = owner;
		setIgnited(true);
		resetFuseExposure();
		PyroProgress.entityLit(this, owner);
		startFuse(DEFAULT_FUSE_TICKS);
		setFlightTicks(0);
		if (!isSalvo()) { claimBasin(); }
	}

	@Override
	public void armChainFuse(ServerLevel server, @Nullable UUID owner, long deadline) {
		if (isRemoved() || isSpentTube()) {
			return;
		}
		if (!isIgnited()) {
			ignite(owner);
		} else {
			if (owner != null && ownerUuid == null) {
				ownerUuid = owner;
			}
			if (getFuseTicks() == 1) {
				setFuseTicks(2);
			}
		}
		armChainDetonation(deadline);
	}

	public int getFuseTicks() {
		return entityData.get(FUSE_TICKS);
	}

	@Override
	public void setFuseTicks(int fuseTicks) {
		entityData.set(FUSE_TICKS, Math.max(0, fuseTicks));
	}

	@Override
	public int getFlightTicks() {
		return entityData.get(FLIGHT_TICKS);
	}

	public void setFlightTicks(int flightTicks) {
		entityData.set(FLIGHT_TICKS, Math.max(0, flightTicks));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(IGNITED, false);
		builder.define(FUSE_TICKS, 0);
		builder.define(FLIGHT_TICKS, 0);
	}

	@Override
	protected boolean sticksOnContact() {
		return isSkyMonkey() && (!isIgnited() || getFuseTicks() > 0);
	}

	@Override
	protected boolean shouldSimulatePhysics() {
		return !mounted() && (isSalvo() ? !isIgnited() : !isIgnited() || getFuseTicks() > 0);
	}

	@Override
	public boolean participatesInObbContact() {
		return shouldSimulatePhysics() && super.participatesInObbContact();
	}

	@Override
	public boolean isPickable() {
		return !isIgnited() && super.isPickable();
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		return distance < RENDER_DISTANCE_SQR;
	}

	@Override
	public ItemStack getPickResult() {
		return ShowItems.pick(recoveryStack());
	}

	@Override
	public @NotNull InteractionResult interact(@NotNull Player player, @NotNull InteractionHand hand, Vec3 hitPosition) {
		if (mounted() && player.getItemInHand(hand).isEmpty() && adjustRack(player, hand, recoveryStack())) return InteractionResult.SUCCESS;
		if (isIgnited()) {
			return InteractionResult.PASS;
		}
		InteractionResult waxing = tryInteractWaxing(player, hand);
		if (waxing.consumesAction()) {
			return waxing;
		}
		ItemStack stack = player.getItemInHand(hand);
		if (FuseIgnitionUtil.isIgniter(stack)) {
			if (isSpentTube()) return InteractionResult.PASS;
			if (level() instanceof ServerLevel server) {
				if (!igniteInOrder(player.getUUID())) return InteractionResult.PASS;
				FuseIgnitionUtil.consumeIgniter(player, hand, stack);
				YearEchoSounds.ignite(server, this);
			}
			return InteractionResult.SUCCESS;
		}
		if (PropInteractionUtil.hasPendingOffhandIgnition(player, hand)) {
			return InteractionResult.PASS;
		}
		return PropInteractionUtil.recover(this, player, hand, recoveryStack(),
				SoundEvents.BAMBOO_BREAK, 0.7F, 1.0F);
	}

	@Override
	public boolean hurtServer(ServerLevel damageLevel, @NotNull DamageSource source, float amount) {
		return false;
	}

	@Override
	public boolean skipAttackInteraction(@NotNull Entity attacker) {
		if (!(attacker instanceof Player player)) {
			return super.skipAttackInteraction(attacker);
		}
		if (!isIgnited() && !isAirborne()) {
			PropInteractionUtil.breakByPlayer(this, player, recoveryStack(),
					SoundEvents.BAMBOO_BREAK, 0.7F, 1.0F);
		}
		return true;
	}

	@Override
	protected void afterPhysicsTick() {
		super.afterPhysicsTick();
		if (isSalvo()) {
			tickSalvo();

			return;
		}
		if (isRemoved()) {
			return;
		}
		if (level() instanceof ServerLevel server) {
			if (FuseIgnitionUtil.isInLavaHazard(server, this)) {
				explode(server);
				return;
			}
			if (isChainDetonationDue(server)) {
				clearChainDetonation();
				detonateNow(server, ownerUuid);
				return;
			}
			if (isChainDetonationScheduled()) {
				return;
			}
			if (!isIgnited() && FuseIgnitionUtil.isTouchingFireHazard(server, this)) {
				ignite(ownerUuid);
				YearEchoSounds.ignite(server, this);
			}
		}
		if (!isIgnited()) {
			return;
		}

		int fuse = getFuseTicks();
		if (fuse > 0) {
			if (level() instanceof ServerLevel server) {
				int nextFuse = fuse - 1;
				setFuseTicks(nextFuse);
				if (nextFuse == 0) {
					launch(server);
				}
			}
			return;
		}

		tickFlight();
	}

	private void tickFlight() {
		if (level().isClientSide()) {
			spawnFlightTrail();
			return;
		}

		if (level() instanceof ServerLevel server) {
			var shot = rocketShot();
			Vec3 movement = getDeltaMovement();
			int deadline = MAX_FLIGHT_TICKS + flightDurationBonusTicks(10);
			if (shot == null) {
				movement = FireworkFlightUtil.accelerate(movement.normalize(), movement, ACCELERATION, MAX_SPEED);
			} else {
				deadline = shot.trigger() == FireworkProgram.Trigger.TIMER ? (shot.flight() + 1) * 10 : 120;
				movement = switch (shot.trigger()) {
					case APEX -> movement.add(0, -0.05, 0);
					case IMPACT -> movement.add(0, -0.04, 0);
					case TIMER -> movement;
				};
			}
			setDeltaMovement(movement);
			Vec3 start = position();
			boolean carrying = moveInFlight(server, movement);
			if (!carrying && (horizontalCollision || verticalCollision)) {
				Vec3 moved = position().subtract(start);
				setDeltaMovement(Math.abs(moved.x - movement.x) > 1E-5 ? -movement.x : movement.x,
						Math.abs(moved.y - movement.y) > 1E-5 ? -movement.y : movement.y,
						Math.abs(moved.z - movement.z) > 1E-5 ? -movement.z : movement.z);
				hurtMarked = true;
			}
			setFlightTicks(getFlightTicks() + 1);
			boolean triggered = hitsLiving(server, start) || shot != null && switch (shot.trigger()) {
				case APEX -> getDeltaMovement().y <= 0.0;
				case IMPACT -> !carrying && (horizontalCollision || verticalCollision);
				case TIMER -> false;
			};
			if (interruptLaunch(server) || triggered || getFlightTicks() >= deadline) {
				explode(server);
			}
		}
	}

	private void tickSalvo() {
		if (isRemoved() || isSpentTube()) return;
		if (level() instanceof ServerLevel server) {
			if (isChainDetonationDue(server) || FuseIgnitionUtil.isInLavaHazard(server, this)) {
				clearChainDetonation();
				if (!isIgnited()) { ignite(ownerUuid); }
				setFuseTicks(0);
			} else {
				if (!isIgnited() && FuseIgnitionUtil.isTouchingFireHazard(server, this)) {
					ignite(ownerUuid);
					YearEchoSounds.ignite(server, this);
				}
			}
			if (isIgnited() && !isChainDetonationScheduled()) {
				if (getFuseTicks() > 0) { setFuseTicks(getFuseTicks() - 1); }
				if (getFuseTicks() == 0) { advanceSalvo(server, ownerUuid); }
			}
		}
	}

	private boolean interruptLaunch(ServerLevel server) {
		if (!isSkyMonkey() || ownerUuid == null || !(server.getEntity(ownerUuid) instanceof ServerPlayer player)) return false;

		boolean hit = false;
		for (var beast : server.getEntitiesOfClass(NianBeast.class, getBoundingBox().inflate(3), NianBeast::takingOff)) {
			beast.interruptLaunch(player);
			hit = true;
		}
		return hit;
	}

	private boolean hitsLiving(ServerLevel server, Vec3 start) {
		if (!isSkyMonkey()) return false;
		Vec3 end = getBoundingBox().getCenter();
		Vec3 from = start.add(end.subtract(position()));
		return !server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().expandTowards(start.subtract(position())),
				target -> target.isAlive() && !target.isSpectator() && (getFlightTicks() > 2 || !target.getUUID().equals(ownerUuid))
						&& (target.getBoundingBox().intersects(getBoundingBox())
						|| target.getBoundingBox().inflate(getBbWidth() / 2).clip(from, end).isPresent())).isEmpty();
	}

	private void launch(ServerLevel server) {
		if (isSkyMonkey() && ownerUuid != null && server.getEntity(ownerUuid) instanceof ServerPlayer operator) {
			FestivalAchievements.award(operator, 21);
		}
		completeRackShot(server);
		recordLaunch(server, ownerUuid);
		sendLaunchVisual(server, position());
		detachGlue();
		releaseRack();
		var shot = rocketShot();
		Vec3 direction = flightDirection();
		if (isSkyMonkey() && ownerUuid != null && server.getEntity(ownerUuid) instanceof ServerPlayer player) {
			direction = server.getEntitiesOfClass(NianBeast.class, getBoundingBox().inflate(24),
					beast -> beast.takingOff() && player.hasLineOfSight(beast)).stream()
					.min(Comparator.comparingDouble(this::distanceToSqr))
					.map(beast -> beast.getBoundingBox().getCenter().subtract(position()).normalize())
					.orElse(direction);
		}
		setDeltaMovement(direction.scale(shot == null ? LAUNCH_SPEED : shot.speed() / 10.0));
		this.needsSync = true;
		this.hurtMarked = true;
		server.playSound(null, getX(), getY(), getZ(), YearEchoSounds.FIREWORK_LAUNCH.get(),
				SoundSource.AMBIENT, 1.0F, 1.0F);
	}

	public void detonateNow(ServerLevel server, @Nullable UUID owner) {
		if (owner != null) {
			this.ownerUuid = owner;
		}
		if (isSalvo()) {
			if (!isIgnited()) { ignite(owner); }
			setFuseTicks(0);
		} else { explode(server); }
	}

	private void explode(ServerLevel server) {
		var owner = ownerUuid == null ? null : server.getEntity(ownerUuid);
		server.broadcastEntityEvent(this, (byte)17);
		gameEvent(GameEvent.EXPLODE, owner);
		if (!inheritedExplosions().isEmpty()) {
			var damageSource = new FireworkRocketEntity(server, owner, getX(), getY(), getZ(), recoveryStack());
			((FireworkRocketInvoker) damageSource).yearEcho$damage(server);
		}
		PyroProgress.bloom(server, this, ownerUuid);
		discard();
	}

	/** 仅在客户端注册礼花渲染回调，避免服务端加载渲染类型。 */
	public static void setRocketBloom(BiConsumer<Entity, ItemStack> bloom) {
		rocketBloom = bloom;
	}

	@Override
	public void handleEntityEvent(byte event) {
		if (event == 17 && isRocket() && level().isClientSide()) {
			rocketBloom.accept(this, recoveryStack());
			return;
		}
		super.handleEntityEvent(event);
	}

	private void spawnFlightTrail() {
		Vec3 bottom = barrelPoint(-0.04);
		Vec3 axis = flightDirection();
		Vec3 exhaust = FireworkFlightUtil.exhaust(axis, 0.32);
		for (int i = 0; i < 2; i++) {
			addLocalParticle(ParticleTypes.FIREWORK, bottom, exhaust.add(exhaustSpread(0.025)));
		}
	}

	@Override
	protected void readAdditionalSaveData(ValueInput values) {
		super.readAdditionalSaveData(values);
		CompoundTag tag = values.read("festival_firework_entity", CompoundTag.CODEC).orElseGet(CompoundTag::new);
		setIgnited(tag.getBooleanOr(IGNITED_TAG, false));
		setFuseTicks(tag.getIntOr(FUSE_TICKS_TAG, 0));
		setFlightTicks(tag.getIntOr(FLIGHT_TICKS_TAG, 0));
		ownerUuid = tag.read(OWNER_TAG, UUIDUtil.CODEC).orElse(null);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput values) {
		super.addAdditionalSaveData(values);
		CompoundTag tag = new CompoundTag();
		tag.putBoolean(IGNITED_TAG, isIgnited());
		tag.putInt(FUSE_TICKS_TAG, getFuseTicks());
		tag.putInt(FLIGHT_TICKS_TAG, getFlightTicks());
		if (ownerUuid != null) {
			tag.store(OWNER_TAG, UUIDUtil.CODEC, ownerUuid);
		}
		values.store("festival_firework_entity", CompoundTag.CODEC, tag);
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		if (!isSkyMonkey()) return;

		var charge = RawAnimation.begin().thenPlay("animation.sky_rocket.charge");
		var launch = RawAnimation.begin().thenPlay("animation.sky_rocket.launch");
		controllers.add(new AnimationController<FireworkTubeEntity>("sky_rocket", 0, state -> {
			if (!isIgnited()) return PlayState.STOP;
			return state.setAndContinue(getFuseTicks() > 0 ? charge : launch);
		}));
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return animatableCache;
	}
}
