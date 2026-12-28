package top.ctnstudio.yearecho.world.entity.projectile.firecracker;

import top.ctnstudio.yearecho.common.firework.CrackerProgram;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import top.ctnstudio.yearecho.common.firework.ShowItems;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import top.ctnstudio.yearecho.api.firecracker.IChainIgnitable;
import top.ctnstudio.yearecho.api.physics.BlastField;
import top.ctnstudio.yearecho.common.gameplay.festival.FestivalProgress;
import top.ctnstudio.yearecho.common.gameplay.firecracker.fuse.FuseState;
import top.ctnstudio.yearecho.network.clientbound.FirecrackerBurstPayload.Style;
import top.ctnstudio.yearecho.registry.YearEchoCriteriaTriggers;
import top.ctnstudio.yearecho.registry.YearEchoEntityTypes;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.server.firecracker.FirecrackerExplosion;
import top.ctnstudio.yearecho.server.firecracker.FragileBlocks;
import top.ctnstudio.yearecho.server.firecracker.PotTransfer;
import top.ctnstudio.yearecho.server.firecracker.PyroProgress;
import top.ctnstudio.yearecho.util.firecracker.FuseIgnitionUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ThrownSnapCracker extends ThrowableItemProjectile implements BowProjectile, IChainIgnitable {
	private static final float BLAST_RADIUS = 2.5F;
	private static final long UNSET_CHAIN_DETONATE_TICK = Long.MIN_VALUE;
	private static final String CHAIN_DETONATE_TICK_TAG = "ChainDetonateTick";
	private @Nullable Vec3 launchPoint;
	private Vec3 stepVelocity = Vec3.ZERO;
	private long chainDetonateTick = UNSET_CHAIN_DETONATE_TICK;

	public ThrownSnapCracker(EntityType<? extends ThrownSnapCracker> type, Level level) {
		super(type, level);
	}

	public ThrownSnapCracker(Level level, LivingEntity shooter, ItemStack stack) {
		super(YearEchoEntityTypes.FIRECRACKER_SNAP.get(), shooter, level, stack);
	}

	public ThrownSnapCracker(Level level, double x, double y, double z, ItemStack stack) {
		super(YearEchoEntityTypes.FIRECRACKER_SNAP.get(), x, y, z, level, stack);
	}

	@Override
	public void onAddedToLevel() {
		super.onAddedToLevel();
		if (!level().isClientSide() && launchPoint == null) {
			launchPoint = position();
		}
	}

	@Override
	public void addAdditionalSaveData(ValueOutput values) {
		super.addAdditionalSaveData(values);
		var tag = new CompoundTag();
		if (launchPoint != null) {
			tag.putDouble("LaunchX", launchPoint.x);
			tag.putDouble("LaunchY", launchPoint.y);
			tag.putDouble("LaunchZ", launchPoint.z);
		}
		if (chainDetonateTick != UNSET_CHAIN_DETONATE_TICK) {
			tag.putLong(CHAIN_DETONATE_TICK_TAG, chainDetonateTick);
		}
		values.store("firecracker_snap", CompoundTag.CODEC, tag);
	}

	@Override
	public void readAdditionalSaveData(ValueInput values) {
		super.readAdditionalSaveData(values);
		var tag = values.read("firecracker_snap", CompoundTag.CODEC).orElseGet(CompoundTag::new);
		launchPoint = tag.getDouble("LaunchX").isPresent() && tag.getDouble("LaunchY").isPresent() && tag.getDouble("LaunchZ").isPresent()
				? new Vec3(tag.getDoubleOr("LaunchX", 0), tag.getDoubleOr("LaunchY", 0), tag.getDoubleOr("LaunchZ", 0)) : null;
		chainDetonateTick = tag.getLongOr(CHAIN_DETONATE_TICK_TAG, UNSET_CHAIN_DETONATE_TICK);
	}

	public void armChainDetonation(ServerLevel server, @Nullable UUID owner) {
		igniteForChainDetonation(server, owner);
	}

	@Override
	public void armChainFuse(ServerLevel server, @Nullable UUID owner, long targetTick) {
		if (chainDetonateTick == UNSET_CHAIN_DETONATE_TICK) {
			PyroProgress.entityLit(this, getOwner() == null ? owner : getOwner().getUUID());
		}
		if (getOwner() == null && owner != null) {
			setOwner(server.getEntity(owner));
		}
		if (chainDetonateTick == UNSET_CHAIN_DETONATE_TICK || targetTick < chainDetonateTick) {
			chainDetonateTick = targetTick;
		}
	}

	@Override
	public void tick() {
		if (!isRemoved() && level() instanceof ServerLevel server && chainDetonateTick != UNSET_CHAIN_DETONATE_TICK) {
			if (FuseState.now(server) >= chainDetonateTick) {
				chainDetonateTick = UNSET_CHAIN_DETONATE_TICK;
				detonate(server, position());
				discard();
			}
			return;
		}
		super.tick();
		if (!isRemoved()) {
			setDeltaMovement(getDeltaMovement().scale(isInWater() ? 0.8F : 0.99F));
			super.applyGravity();
		}
		if (!isRemoved() && level() instanceof ServerLevel server && FuseIgnitionUtil.isInLavaHazard(server, this)) {
			detonate(server, position());
			discard();
		}
	}

	@Override
	protected void applyGravity() {
		// 26.1 先处理初始气泡柱，再应用重力和阻力。命中检测用气泡柱修正后的速度。
		stepVelocity = getDeltaMovement();
		super.applyGravity();
	}

	/** 在原版射线检测前还原这一刻的移动向量。 */
	public void restoreStepVelocity() {
		setDeltaMovement(stepVelocity);
	}

	@Override
	public ItemStack getPickResult() {
		return ShowItems.pick(getItem().isEmpty() ? new ItemStack(YearEchoItems.FIRECRACKER_SNAP.get()) : getItem());
	}

	@Override
	protected @NotNull Item getDefaultItem() {
		return YearEchoItems.FIRECRACKER_SNAP.get();
	}

	@Override
	protected void onHit(@NotNull HitResult hit) {
		if (level() instanceof ServerLevel world && hit instanceof BlockHitResult block && block.getDirection() == Direction.UP
				&& PotTransfer.atMouth(world, block.getLocation(), getItem().copyWithCount(1), getOwner())) {
			discard();
			return;
		}
		boolean potHit = hit instanceof BlockHitResult block && level().getBlockState(block.getBlockPos()).is(Blocks.DECORATED_POT);
		if (hit instanceof EntityHitResult direct && direct.getEntity() instanceof LivingEntity
				&& launchPoint != null && launchPoint.distanceToSqr(hit.getLocation()) >= 625.0
				&& getOwner() instanceof ServerPlayer shooter) {
			FestivalProgress.trigger(shooter, "long_range_snap_hit");
		}
		super.onHit(hit);
		if (!(level() instanceof ServerLevel server) || isRemoved()) {
			return;
		}
		if (potHit && hit instanceof BlockHitResult block && !server.getBlockState(block.getBlockPos()).is(Blocks.DECORATED_POT)
				&& getOwner() instanceof ServerPlayer player) {
			YearEchoCriteriaTriggers.SHATTER_FRAGILE.get().trigger(player);
		}
		detonate(server, hit.getLocation());
		discard();
	}

	private void detonate(ServerLevel server, Vec3 impact) {
		Entity owner = getOwner();
		DamageSource damageSource = server.damageSources().explosion(this, owner);
		ServerExplosion explosion = new ServerExplosion(server, this, damageSource, null, impact, FirecrackerExplosion.SNAP_POWER, false, Explosion.BlockInteraction.KEEP);

		if (EventHooks.onExplosionStart(server, explosion)) {
			return;
		}

		PyroProgress.exploded(server, explosion, this, owner == null ? null : owner.getUUID());
		server.gameEvent(this, GameEvent.EXPLODE, impact);

		List<Entity> affected = server.getEntities(this, new AABB(impact, impact).inflate(BLAST_RADIUS),
				entity -> entity instanceof LivingEntity && entity.isAlive() && !entity.isSpectator()
						&& entity.distanceToSqr(impact) <= BLAST_RADIUS * BLAST_RADIUS);
		var fragile = new ArrayList<BlockPos>();
		FragileBlocks.collect(server, impact, FirecrackerExplosion.SNAP_POWER, owner, fragile);
		EventHooks.onExplosionDetonate(server, explosion, affected, fragile);
		boolean shattered = FragileBlocks.shatter(server, fragile, this);

		BlastField field = new BlastField(server, impact, FirecrackerExplosion.SNAP_POWER, 1.0F);
		for (Entity entity : affected) {
			if (entity instanceof LivingEntity living && living.isAlive() && !living.isSpectator()) {
				applyBlast(server, explosion, damageSource, field, impact, living);
			}
		}
		FirecrackerExplosion.sendEffect(server, impact, Style.SNAP, CrackerProgram.appearance(getItem(), 0));
		PyroProgress.afterDamage(server, explosion);
		FirecrackerExplosion.scareNearby(server, impact, owner == null ? null : owner.getUUID());
		if (owner instanceof ServerPlayer serverPlayer) {
			if (shattered) {
				YearEchoCriteriaTriggers.SHATTER_FRAGILE.get().trigger(serverPlayer);
			}
			YearEchoCriteriaTriggers.SNAP_POP.get().trigger(serverPlayer);
		}
	}

	private void applyBlast(ServerLevel server, Explosion explosion, DamageSource damageSource,
			BlastField field, Vec3 impact, LivingEntity living) {
		Vec3 push = living.position().subtract(impact);
		double distance = Math.max(push.length(), 0.25);
		double falloff = 1.0 - Math.min(distance / BLAST_RADIUS, 1.0);
		if (falloff <= 0.0) return;

		float damage = (float) (FirecrackerExplosion.DAMAGE_SNAP * falloff);
		if (damage > 0.0F && living.hurtServer(server, damageSource, damage)) {
			PyroProgress.harmed(server, explosion, living);
		}
		if (!living.isAlive()) return;

		// 原版实体命中点与目标重合时，沿摔炮飞行方向击退。
		Vec3 direction = push.lengthSqr() == 0.0 ? getDeltaMovement() : push;
		Vec3 impulse = direction.normalize().scale(FirecrackerExplosion.SNAP_KNOCKBACK * falloff);
		Vec3 focused = field.focus(living.getBoundingBox(), new Vec3(impulse.x,
				Math.max(impulse.y, FirecrackerExplosion.SNAP_LIFT * falloff), impulse.z));
		living.push(focused.x, focused.y, focused.z);
		living.hurtMarked = true;
	}
}
