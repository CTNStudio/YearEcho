package top.ctnstudio.yearecho.common.entity.firework;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.particles.ParticleTypes;
import top.ctnstudio.yearecho.registry.ModEntityTypes;
import top.ctnstudio.yearecho.registry.ModItems;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.damagesource.DamageSource;

public class RocketChairEntity extends FestivalGeoEntity {
	private static final EntityDataAccessor<Integer> FUEL = SynchedEntityData.defineId(RocketChairEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> HEAT = SynchedEntityData.defineId(RocketChairEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> POWER = SynchedEntityData.defineId(RocketChairEntity.class, EntityDataSerializers.BOOLEAN);
	private final RocketChairEngine<ItemStack> engine = new RocketChairEngine<>();

	public RocketChairEntity(EntityType<?> type, Level level) {
		super(type, level);
		engine.restore(100, 0, 0, false);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(FUEL, 100);
		builder.define(HEAT, 0);
		builder.define(POWER, false);
	}

	public int fuel() {
		return entityData.get(FUEL);
	}

	public int heat() {
		return entityData.get(HEAT);
	}

	public boolean powered() {
		return entityData.get(POWER);
	}

	private boolean bamboo() {
		return getType() == ModEntityTypes.BAMBOO_ROCKET_CHAIR.get();
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand, Vec3 hitPosition) {
		if (!(level() instanceof ServerLevel)) return InteractionResult.SUCCESS;

		ItemStack stack = player.getItemInHand(hand);
		if (stack.is(Items.GUNPOWDER) || stack.is(Items.BLAZE_POWDER) || stack.is(Items.FIREWORK_ROCKET)) {
			refuel(player, stack);
			return InteractionResult.SUCCESS;
		}
		if (stack.is(Items.FLINT_AND_STEEL) || player == getFirstPassenger()) {
			entityData.set(POWER, !powered());
			return InteractionResult.SUCCESS;
		}
		if (!isVehicle() && player.startRiding(this)) {
			entityData.set(POWER, true);
		}
		return InteractionResult.SUCCESS;
	}

	private void refuel(Player player, ItemStack stack) {
		if (stack.is(Items.FIREWORK_ROCKET)) {
			engine.rocket(1, stack.copyWithCount(1));
		} else {
			if (stack.is(Items.BLAZE_POWDER)) {
				engine.blazePowder();
			} else {
				engine.powder();
			}
		}
		if (!player.isCreative()) {
			stack.shrink(1);
		}
	}

	@Override
	protected void positionRider(Entity passenger, Entity.MoveFunction move) {
		move.accept(passenger, getX(), getY() + 0.56, getZ());
	}

	@Override
	protected void removePassenger(Entity passenger) {
		super.removePassenger(passenger);
		entityData.set(POWER, false);
	}

	@Override
	public void tick() {
		super.tick();
		if (!(level() instanceof ServerLevel server)) return;

		Entity pilot = getFirstPassenger();
		boolean wet = isInWater();
		engine.thermalTick(powered(), pilot == null, bamboo(), server.dimension() == Level.NETHER, wet, 1);
		boolean flying = powered() && !engine.locked() && engine.fuel() > 0 && !wet;
		engine.advance(flying, star -> server.sendParticles(ParticleTypes.FIREWORK, getX(), getY(), getZ(), 28, 0.4, 0.4, 0.4, 0.2));
		entityData.set(FUEL, (int) Math.ceil(engine.fuel()));
		entityData.set(HEAT, Math.round(engine.heat()));
		if (engine.locked() || engine.fuel() <= 0) {
			entityData.set(POWER, false);
		}
		fly(server, pilot, flying);
	}

	private void fly(ServerLevel server, Entity pilot, boolean flying) {
		if (engine.spin() > 0) {
			setYRot(getYRot() + 30);
			setDeltaMovement(Vec3.directionFromRotation(-15, getYRot()).scale(0.6));
			move(MoverType.SELF, getDeltaMovement());
			return;
		}
		if (flying) {
			if (pilot != null) {
				setYRot(pilot.getYRot());
			}
			Vec3 heading = pilot == null ? new Vec3(0, 1, 0) : pilot.getLookAngle();
			setDeltaMovement(heading.scale(engine.speed()));
			server.sendParticles(ParticleTypes.FIREWORK, getX(), getY(), getZ(), 3, 0.2, 0.04, 0.2, 0.02);
		} else {
			setDeltaMovement(getDeltaMovement().scale(0.91).add(0, -0.08, 0));
		}
		move(MoverType.SELF, getDeltaMovement());
	}

	@Override
	public boolean skipAttackInteraction(Entity attacker) {
		if (level() instanceof ServerLevel server && !isVehicle() && attacker instanceof Player player) {
			if (!player.isCreative()) {
				spawnAtLocation(server, bamboo() ? ModItems.BAMBOO_ROCKET_CHAIR.get() : ModItems.OAK_ROCKET_CHAIR.get());
			}
			discard();
		}
		return true;
	}

	@Override
	public boolean hurtServer(ServerLevel server, DamageSource source, float amount) {
		return false;
	}

	@Override
	protected void readAdditionalSaveData(ValueInput tag) {
		engine.restore(tag.getDoubleOr("Fuel", 0), tag.getFloatOr("Heat", 0), tag.getIntOr("Spin", 0), tag.getBooleanOr("Locked", false));
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput tag) {
		tag.putDouble("Fuel", engine.fuel());
		tag.putFloat("Heat", engine.heat());
		tag.putInt("Spin", engine.spin());
		tag.putBoolean("Locked", engine.locked());
	}
}
