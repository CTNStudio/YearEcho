package top.ctnstudio.yearecho.world.entity.projectile.firecracker;

import top.ctnstudio.yearecho.common.advancement.FestivalAchievements;
import top.ctnstudio.yearecho.server.firecracker.PyroProgress;
import top.ctnstudio.yearecho.world.item.decoration.IncenseItem;
import top.ctnstudio.yearecho.util.firecracker.FirecrackerAdhesion;
import top.ctnstudio.yearecho.server.firecracker.PotTransfer;
import top.ctnstudio.yearecho.registry.YearEchoSounds;
import top.ctnstudio.yearecho.util.collision.EntityContactBoxes;
import top.ctnstudio.yearecho.common.collision.OrientedBox;
import top.ctnstudio.yearecho.registry.YearEchoEntityTypes;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import top.ctnstudio.yearecho.world.entity.physics.PhysicsPropEntity;
import top.ctnstudio.yearecho.common.gameplay.firecracker.fuse.FuseState;
import top.ctnstudio.yearecho.world.item.firecracker.FirecrackerItem;
import top.ctnstudio.yearecho.network.clientbound.FirecrackerBurstPayload.Style;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.server.firecracker.FirecrackerExplosion;
import top.ctnstudio.yearecho.server.firecracker.FirecrackerScheduler;
import top.ctnstudio.yearecho.server.firecracker.FuseExposure;
import top.ctnstudio.yearecho.util.entity.PropInteractionUtil;
import top.ctnstudio.yearecho.util.firecracker.FirecrackerTrajectoryUtil;
import top.ctnstudio.yearecho.util.firecracker.FirecrackerWaterproof;
import top.ctnstudio.yearecho.util.firecracker.FuseIgnitionUtil;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.ctnstudio.yearecho.common.firework.ShowItems;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class ThrownFirecracker extends PhysicsPropEntity implements BowProjectile, GeoEntity {
	private static final String ITEM_TAG = "Item";
	private static final String OWNER_TAG = "Owner";
	private static final EntityDataAccessor<Integer> LAUNCHER = SynchedEntityData.defineId(
			ThrownFirecracker.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<ItemStack> DATA_ITEM_STACK = SynchedEntityData.defineId(
			ThrownFirecracker.class, EntityDataSerializers.ITEM_STACK);
	private final AnimatableInstanceCache animatableCache = GeckoLibUtil.createInstanceCache(this);
	@Nullable
	private UUID ownerUuid;
	private UUID placedBy;
	private boolean bowShot;
	private long landedAt = Long.MIN_VALUE;
	private boolean queued;

	public ThrownFirecracker(EntityType<? extends ThrownFirecracker> type, Level level) {
		super(type, level);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(LAUNCHER, -1);
		builder.define(DATA_ITEM_STACK, new ItemStack(YearEchoItems.FIRECRACKER_NORMAL.get()));
	}

	public ItemStack getItem() {
		ItemStack stack = entityData.get(DATA_ITEM_STACK);
		return stack.isEmpty() ? new ItemStack(YearEchoItems.FIRECRACKER_NORMAL.get()) : stack;
	}

	public void setItem(ItemStack stack) {
		var fuse = stack.get(YearEchoDataComponents.FUSE.get());
		if (fuse != null && !isLit() && isAddedToLevel() && level() instanceof ServerLevel server
				&& stack.is(YearEchoItems.FIRECRACKER_NORMAL.get()) && fuse.duration() > 1
				&& fuse.remaining(FuseState.now(server)) == fuse.duration()) {
			FirecrackerExplosion.sendEffect(server, getBoundingBox().getCenter(), Style.PRIME);
		}
		entityData.set(DATA_ITEM_STACK, stack.isEmpty() ? new ItemStack(YearEchoItems.FIRECRACKER_NORMAL.get()) : stack.copyWithCount(1));
	}

	@Override
	protected @NotNull Component getTypeName() {
		return getItem().getHoverName();
	}

	public boolean isLit() {
		return getItem().has(YearEchoDataComponents.FUSE.get());
	}

	public boolean shouldHideFuse() {
		var fuse = getItem().get(YearEchoDataComponents.FUSE.get());
		return fuse != null && fuse.isDue(level().getGameTime());
	}

	public float remainingFuseTicks(float partialTick) {
		var fuse = getItem().get(YearEchoDataComponents.FUSE.get());
		return fuse == null ? 0 : Math.max(0, fuse.deadline() - level().getGameTime() - partialTick);
	}

	public float fuseRemainingRatio(float partialTick) {
		var fuse = getItem().get(YearEchoDataComponents.FUSE.get());
		return fuse == null ? 1 : Mth.clamp((fuse.deadline() - level().getGameTime() - partialTick) / fuse.duration(), 0, 1);
	}

	public boolean isLarge() {
		return getType() == YearEchoEntityTypes.FIRECRACKER_LARGE.get();
	}

	public boolean isMatchCracker() {
		return FirecrackerItem.isMatchCracker(getItem());
	}

	public int fuseDuration() {
		return isMatchCracker() ? FuseState.MATCH_CRACKER_DURATION : FuseState.STANDARD_DURATION;
	}

	public void burst(ServerLevel server, Vec3 pos, @Nullable UUID owner) {
		if (isLarge()) {
			FirecrackerExplosion.burstLargeCracker(server, pos, this, owner);
		} else {
			if (isMatchCracker()) {
				FirecrackerExplosion.burstLight(server, pos, this, owner, Style.MATCH);
			} else {
				FuseState fuse = getItem().get(YearEchoDataComponents.FUSE.get());
				FirecrackerExplosion.burst(server, pos, this, owner, FirecrackerExplosion.ordinaryStyle(fuse));
			}
		}
	}

	@Nullable
	public Entity getOwner() {
		if (ownerUuid != null && level() instanceof ServerLevel server) {
			return server.getEntity(ownerUuid);
		}
		return null;
	}

	public void shotFromBow() {
		bowShot = true;
	}

	public void awardBurst(ServerLevel level) {
		if (ownerUuid == null) return;
		var player = level.getServer().getPlayerList().getPlayer(ownerUuid);
		if (ropeAnchorId() != null && level.getEntity(ropeAnchorId()) instanceof net.minecraft.world.entity.LivingEntity) {
			FestivalAchievements.award(player, 11);
		}
		if (FirecrackerWaterproof.hasCoating(getItem()) && level.isRainingAt(blockPosition())) {
			FestivalAchievements.award(player, 13);
		}
		if (bowShot) {
			FestivalAchievements.award(player, 5);
		}
		long now = level.getGameTime();
		if (isMatchCracker() && landedAt != Long.MIN_VALUE && now >= landedAt && now - landedAt <= 4) {
			FestivalAchievements.award(player, 2);
		}
	}

	public @Nullable UUID placer() {
		return placedBy;
	}

	public void setOwner(@Nullable Entity owner) {
		if (owner instanceof Player && placedBy == null) {
			placedBy = owner.getUUID();
		}
		ownerUuid = owner != null ? owner.getUUID() : null;
	}

	@Override
	public boolean ignoresLaunchContact(Entity other) {
		return entityData.get(LAUNCHER) == other.getId();
	}

	private boolean overlapsLauncher(Entity launcher) {
		return launcher != null && launcher.isAlive() && launcher.level() == level()
				&& getBoundingBox().intersects(launcher.getBoundingBox())
				&& EntityContactBoxes.at(this).intersects(OrientedBox.fromAabb(launcher.getBoundingBox()));
	}

	private void updateLaunchContact() {
		int id = entityData.get(LAUNCHER);
		if (id != -1 && !overlapsLauncher(level().getEntity(id))) { entityData.set(LAUNCHER, -1); }
	}

	public void shootFromRotation(Entity shooter, float xRot, float yRot, float roll, float velocity, float inaccuracy) {
		entityData.set(LAUNCHER, overlapsLauncher(shooter) ? shooter.getId() : -1);
		float dirX = -Mth.sin(yRot * Mth.DEG_TO_RAD) * Mth.cos(xRot * Mth.DEG_TO_RAD);
		float dirY = -Mth.sin((xRot + roll) * Mth.DEG_TO_RAD);
		float dirZ = Mth.cos(yRot * Mth.DEG_TO_RAD) * Mth.cos(xRot * Mth.DEG_TO_RAD);
		Vec3 direction = new Vec3(dirX, dirY, dirZ).normalize();
		if (inaccuracy > 0.0F) {
			direction = direction.add(
					random.triangle(0.0, 0.0172275 * inaccuracy),
					random.triangle(0.0, 0.0172275 * inaccuracy),
					random.triangle(0.0, 0.0172275 * inaccuracy));
		}
		Vec3 shooterMovement = shooter.getKnownMovement();
		Vec3 launch = direction.scale(velocity)
				.add(shooterMovement.x, shooter.onGround() ? 0.0 : shooterMovement.y, shooterMovement.z);
		setDeltaMovement(launch);
		setOnGround(false);
		this.needsSync = true;
		this.hurtMarked = true;
		setAirborne(true);
		setAngularVelocity(
				(random.nextFloat() - 0.5F) * 28.0F,
				(random.nextFloat() - 0.5F) * 24.0F,
				(random.nextFloat() - 0.5F) * 28.0F);
	}

	@Override
	protected boolean onGroundContact(AABB bounds) {
		if (!isAirborne() || !(level() instanceof ServerLevel server)) return false;
		if (landedAt == Long.MIN_VALUE) {
			landedAt = server.getGameTime();
		}
		var foot = new Vec3(bounds.getCenter().x, bounds.minY, bounds.getCenter().z);
		if (!PotTransfer.atMouth(server, foot, getItem(), getOwner())) return false;
		discard();
		return true;
	}

	@Override
	protected boolean sticksOnContact() {
		return FirecrackerAdhesion.isSticky(getItem());
	}

	@Override
	protected double getPhysicsGravity() {
		return 0.03;
	}

	@Override
	protected double getAirDrag() {
		return isInWater() ? 0.8 : 0.99;
	}

	@Override
	protected double getBounceRestitution() {
		return FirecrackerTrajectoryUtil.NORMAL_RESTITUTION;
	}

	@Override
	public void tick() {
		if (!level().isClientSide()) { updateLaunchContact(); }
		super.tick();
	}

	@Override
	protected void afterPhysicsTick() {
		if (!level().isClientSide()) { updateLaunchContact(); }
		if (!isRemoved() && level() instanceof ServerLevel server) {
			if (FuseIgnitionUtil.isInLavaHazard(server, this)) {
				FuseState fuse = getItem().get(YearEchoDataComponents.FUSE.get());
				UUID blastOwner = fuse != null ? fuse.owner() : ownerUuid;
				Vec3 position = position();
				discard();
				burst(server, position, blastOwner);
				return;
			}
			if (!isLit() && FuseExposure.canLight(this, getItem()) && FuseIgnitionUtil.isTouchingFireHazard(server, this)) {
				ItemStack lit = getItem().copyWithCount(1);
				lit.set(YearEchoDataComponents.FUSE.get(), FuseExposure.ignite(server, lit, ownerUuid, fuseDuration()));
				setItem(lit);
				YearEchoSounds.ignite(server, this);
				PyroProgress.lit(server, ownerUuid);
			}
			if (ropeAnchorId() != null && server.getEntity(ropeAnchorId()) instanceof net.minecraft.server.level.ServerPlayer wearer
					&& wearer.isInWater() && isLit()) {
				detachGlue();
				FestivalAchievements.award(wearer, 12);
			}
			FuseExposure.tickThrown(server, this);
			checkFuse(server);
		}
	}

	@Override
	public ItemStack getPickResult() {
		return ShowItems.pick(getItem());
	}

	public void checkFuse(ServerLevel server) {
		FuseState fuse = getItem().get(YearEchoDataComponents.FUSE.get());
		if (fuse != null && !queued && fuse.isDue(FuseState.now(server))) {
			queued = true;
			UUID id = fuse.id();
			FirecrackerScheduler.queue(server, () -> settle(server, id));
		}
	}

	private void settle(ServerLevel server, UUID id) {
		queued = false;
		FuseState fuse = getItem().get(YearEchoDataComponents.FUSE.get());
		if (isRemoved() || level() != server || fuse == null || !id.equals(fuse.id())
				|| !fuse.isDue(FuseState.now(server))) {
			return;
		}

		Vec3 position = position();
		discard();
		burst(server, position, fuse.owner());
	}

	@Override
	public @NotNull InteractionResult interact(Player player, @NotNull InteractionHand hand, Vec3 hitPosition) {
		ItemStack held = player.getItemInHand(hand);
		if (!isLit() && (held.is(Items.HONEYCOMB) || FirecrackerWaterproof.isUnwaxTool(held))) {
			return PropInteractionUtil.tryWaxOrUnwax(this, player, hand, FirecrackerWaterproof.hasCoating(getItem()),
					coated -> setItem(coated
							? FirecrackerWaterproof.applyCoating(getItem()) : FirecrackerWaterproof.removeCoating(getItem())));
		}
		if (!isLit() && isMatchCracker() && !player.isShiftKeyDown() && FuseExposure.canLight(this, getItem())) {
			if (level() instanceof ServerLevel server) {
				ItemStack lit = getItem().copyWithCount(1);
				lit.set(YearEchoDataComponents.FUSE.get(), FuseExposure.ignite(server, lit, player.getUUID(), FuseState.MATCH_CRACKER_DURATION));
				setItem(lit);
				PyroProgress.handLit(server, lit, false);
				ownerUuid = player.getUUID();
				YearEchoSounds.ignite(server, this);
				PyroProgress.lit(server, ownerUuid);
				checkFuse(server);
			}
			return InteractionResult.SUCCESS;
		}

		if (!isLit() && FuseIgnitionUtil.isIgniter(held) && FuseExposure.canLight(this, getItem())) {
			if (level() instanceof ServerLevel server) {
				ItemStack lit = getItem().copyWithCount(1);
				lit.set(YearEchoDataComponents.FUSE.get(), FuseExposure.ignite(server, lit, player.getUUID(), fuseDuration()));
				setItem(lit);
				PyroProgress.handLit(server, lit, false);
				ownerUuid = player.getUUID();
				if (IncenseItem.isLit(held)) { IncenseItem.litCracker(player, lit); }
				FuseIgnitionUtil.consumeIgniter(player, hand, held);
				YearEchoSounds.ignite(server, this);
				PyroProgress.lit(server, ownerUuid);
				checkFuse(server);
			}
			return InteractionResult.SUCCESS;
		}

		if (!isLit() && PropInteractionUtil.hasPendingOffhandIgnition(player, hand)) {
			return InteractionResult.PASS;
		}
		return PropInteractionUtil.recover(this, player, hand, getItem().copyWithCount(1),
				SoundEvents.BAMBOO_BREAK, 0.6F, 1.1F);
	}

	@Override
	public boolean ignoreExplosion(@NotNull Explosion explosion) {
		return true;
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
		if (!isAirborne()) {
			ItemStack item = getItem().copyWithCount(1);
			PropInteractionUtil.breakByPlayer(this, player, item,
					SoundEvents.BAMBOO_BREAK, 0.6F, 1.1F);
		}
		return true;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput values) {
		super.addAdditionalSaveData(values);
		CompoundTag tag = new CompoundTag();
		tag.putBoolean("BowShot", bowShot);
		if (placedBy != null) {
			tag.store("PlacedBy", UUIDUtil.CODEC, placedBy);
		}
		tag.putLong("LandedAt", landedAt);
		ItemStack stack = getItem();
		if (!stack.isEmpty()) {
			values.store(ITEM_TAG, ItemStack.CODEC, stack);
		}
		if (ownerUuid != null) {
			tag.store(OWNER_TAG, UUIDUtil.CODEC, ownerUuid);
		}
		values.store("thrown_firecracker", CompoundTag.CODEC, tag);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput values) {
		super.readAdditionalSaveData(values);
		CompoundTag tag = values.read("thrown_firecracker", CompoundTag.CODEC).orElseGet(CompoundTag::new);
		values.read(ITEM_TAG, ItemStack.CODEC).ifPresent(this::setItem);
		placedBy = tag.read("PlacedBy", UUIDUtil.CODEC).orElse(null);
		bowShot = tag.getBooleanOr("BowShot", false);
		landedAt = tag.getLongOr("LandedAt", Long.MIN_VALUE);
		ownerUuid = tag.read(OWNER_TAG, UUIDUtil.CODEC).orElse(null);
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return animatableCache;
	}
}
