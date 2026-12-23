package top.ctnstudio.yearecho.common.entity.firework;

import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import top.ctnstudio.yearecho.registry.ModEntityTypes;
import top.ctnstudio.yearecho.registry.ModItems;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.damagesource.DamageSource;

public class BigRedFirecracker extends FestivalGeoEntity {
	private static final int CAPACITY = 200;
	private static final double PITCH = 0.25;
	private UUID owner;
	private UUID head;
	private UUID next;
	private int count;
	private int delay;

	public BigRedFirecracker(EntityType<?> type, Level level) {
		super(type, level);
	}

	public void begin(Player player) {
		owner = player.getUUID();
		head = getUUID();
		count = 1;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
	}

	@Override
	public void tick() {
		super.tick();
		if (!(level() instanceof ServerLevel server)) return;

		if (delay > 0 && --delay == 0) {
			pop(server);
			return;
		}
		if (owner != null) {
			extend(server);
		}
	}

	private void extend(ServerLevel server) {
		Player player = server.getPlayerByUUID(owner);
		if (player == null || player.isShiftKeyDown() || distanceToSqr(player) > 36 || count >= CAPACITY) {
			owner = null;
			return;
		}
		Vec3 delta = player.position().add(0, 0.08, 0).subtract(position());
		if (delta.lengthSqr() < PITCH * PITCH) return;

		BigRedFirecracker section = new BigRedFirecracker(ModEntityTypes.BIG_RED_FIRECRACKER.get(), server);
		section.setPos(position().add(delta.normalize().scale(PITCH)));
		section.setYRot((float) Math.toDegrees(Math.atan2(-delta.x, delta.z)));
		section.owner = owner;
		section.head = head;
		section.count = count + 1;
		owner = null;
		if (server.noCollision(section) && server.addFreshEntity(section)) {
			next = section.getUUID();
		}
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand, Vec3 hitPosition) {
		if (!player.getItemInHand(hand).is(Items.FLINT_AND_STEEL) && !player.getItemInHand(hand).is(ModItems.LIGHTER.get())) {
			return InteractionResult.PASS;
		}
		if (level() instanceof ServerLevel server && unlitHead(server) instanceof BigRedFirecracker first) {
			first.delay = 20;
			first.owner = null;
			server.playSound(null, first.blockPosition(), SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1, 1);
		}
		return InteractionResult.SUCCESS;
	}

	private Entity unlitHead(ServerLevel server) {
		if (head == null) return null;

		Entity first = server.getEntity(head);
		return first instanceof BigRedFirecracker line && line.delay == 0 ? line : null;
	}

	private void pop(ServerLevel server) {
		server.sendParticles(ParticleTypes.FIREWORK, getX(), getY(), getZ(), 8, 0.12, 0.16, 0.12, 0.07);
		server.playSound(null, blockPosition(), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.BLOCKS, 0.7F, 1.5F);
		if (next != null && server.getEntity(next) instanceof BigRedFirecracker section) {
			section.delay = 2;
			section.owner = null;
		}
		discard();
	}

	@Override
	public boolean skipAttackInteraction(Entity attacker) {
		if (level() instanceof ServerLevel server && attacker instanceof Player player
				&& unlitHead(server) instanceof BigRedFirecracker first) {
			if (!player.isCreative()) {
				spawnAtLocation(server, ModItems.BIG_RED_FIRECRACKER.get());
			}
			BigRedFirecracker section = first;
			while (section != null) {
				section.discard();
				section = section.next != null && server.getEntity(section.next) instanceof BigRedFirecracker tail ? tail : null;
			}
		}
		return true;
	}

	@Override
	public boolean hurtServer(ServerLevel server, DamageSource source, float amount) {
		return false;
	}

	@Override
	protected void readAdditionalSaveData(ValueInput tag) {
		owner = tag.read("Owner", UUIDUtil.CODEC).orElse(null);
		head = tag.read("Head", UUIDUtil.CODEC).orElse(null);
		next = tag.read("Next", UUIDUtil.CODEC).orElse(null);
		count = tag.getIntOr("Count", 0);
		delay = tag.getIntOr("Delay", 0);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput tag) {
		if (owner != null) {
			tag.store("Owner", UUIDUtil.CODEC, owner);
		}
		if (head != null) {
			tag.store("Head", UUIDUtil.CODEC, head);
		}
		if (next != null) {
			tag.store("Next", UUIDUtil.CODEC, next);
		}
		tag.putInt("Count", count);
		tag.putInt("Delay", delay);
	}
}
