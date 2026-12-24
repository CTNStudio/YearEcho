package top.ctnstudio.yearecho.events;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.TriState;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ArrowLooseEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.ExplosionKnockbackEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.world.block.firecracker.BigRedCrackerBlock;
import top.ctnstudio.yearecho.world.block.firecracker.FirecrackerBlock;
import top.ctnstudio.yearecho.world.block.firecracker.FuseWireBlock;
import top.ctnstudio.yearecho.world.block.firework.FirecrackerChainBlock;
import top.ctnstudio.yearecho.world.block.firework.FireworkTubeBlock;
import top.ctnstudio.yearecho.world.block.firework.LargeFireworkTubeBlock;
import top.ctnstudio.yearecho.world.block.firework.TwoStageFirecrackerBlock;
import top.ctnstudio.yearecho.world.blockentity.firecracker.FirecrackerBlockEntity;
import top.ctnstudio.yearecho.world.blockentity.firecracker.FuseWireBlockEntity;
import top.ctnstudio.yearecho.world.blockentity.geo.GeoPropBlockEntity;
import top.ctnstudio.yearecho.common.decoration.HomeDecoration;
import top.ctnstudio.yearecho.world.item.decoration.IncenseItem;
import top.ctnstudio.yearecho.world.item.decoration.PaperItem;
import top.ctnstudio.yearecho.world.entity.firecracker.BigRedFirecracker;
import top.ctnstudio.yearecho.world.entity.firecracker.FlyingBasinEntity;
import top.ctnstudio.yearecho.world.entity.firework.FirecrackerChainEntity;
import top.ctnstudio.yearecho.world.entity.firework.FireworkCarrierEntity;
import top.ctnstudio.yearecho.world.entity.firework.FireworkTubeEntity;
import top.ctnstudio.yearecho.world.entity.firework.LargeFireworkTubeEntity;
import top.ctnstudio.yearecho.world.entity.firework.TwoStageFirecrackerEntity;
import top.ctnstudio.yearecho.world.entity.projectile.firecracker.ThrownFirecracker;
import top.ctnstudio.yearecho.world.entity.projectile.firecracker.ThrownSnapCracker;
import top.ctnstudio.yearecho.world.block.firework.ShowBlock;
import top.ctnstudio.yearecho.common.gameplay.festival.FestivalProgress;
import top.ctnstudio.yearecho.common.gameplay.firecracker.fuse.FuseState;
import top.ctnstudio.yearecho.common.gameplay.placement.PropPlacement;
import top.ctnstudio.yearecho.world.item.firecracker.FirecrackerItem;
import top.ctnstudio.yearecho.world.item.firecracker.FirecrackerPropItem;
import top.ctnstudio.yearecho.world.item.firecracker.SnapCrackerItem;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;
import top.ctnstudio.yearecho.registry.YearEchoCriteriaTriggers;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.registry.YearEchoEntityTypes;
import top.ctnstudio.yearecho.registry.YearEchoItemTags;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.registry.YearEchoSounds;
import top.ctnstudio.yearecho.server.firecracker.FirecrackerContainerIndex;
import top.ctnstudio.yearecho.server.firecracker.FirecrackerScheduler;
import top.ctnstudio.yearecho.server.firecracker.PotTransfer;
import top.ctnstudio.yearecho.server.firecracker.PyroProgress;
import top.ctnstudio.yearecho.server.physics.BasinContacts;
import top.ctnstudio.yearecho.server.physics.BasinProgress;
import top.ctnstudio.yearecho.server.physics.BlastPhysics;
import top.ctnstudio.yearecho.server.physics.EntityMotion;
import top.ctnstudio.yearecho.server.physics.PropTicks;
import top.ctnstudio.yearecho.server.physics.SnapCrackerTicks;
import top.ctnstudio.yearecho.util.firecracker.FirecrackerWaterproof;
import top.ctnstudio.yearecho.util.firecracker.FuseIgnitionUtil;
import top.ctnstudio.yearecho.util.server.firecracker.FuseStackUtil;

@SuppressWarnings("deprecation")
@EventBusSubscriber(modid = YearEcho.MOD_ID)
public class FirecrackerWorldEvents {
	private static final float MIN_BOW_POWER = 0.15F;
	private static final float BOW_LAUNCH_MULTIPLIER = 2.6F;

	@SubscribeEvent
	public static void arrowLoose(ArrowLooseEvent event) {
		Player player = event.getEntity();
		ItemStack offhand = player.getOffhandItem();
		boolean isFirecracker = offhand.getItem() instanceof FirecrackerItem;
		boolean isSnapCracker = offhand.getItem() instanceof SnapCrackerItem;
		if (!isFirecracker && !isSnapCracker) {
			return;
		}

		float power = BowItem.getPowerForTime(event.getCharge());
		if (power < MIN_BOW_POWER) {
			return;
		}

		event.setCanceled(true);
		Level level = event.getLevel();
		if (!(level instanceof ServerLevel server)) {
			return;
		}

		ItemStack ammo = offhand.copyWithCount(1);
		Holder<Enchantment> flame = server.registryAccess()
				.lookupOrThrow(Registries.ENCHANTMENT)
				.getOrThrow(Enchantments.FLAME);
		boolean flameShot = false;
		if (isFirecracker && !ammo.has(YearEchoDataComponents.FUSE.get())) {
			if (FirecrackerItem.isMatchCracker(ammo)) {
				ammo.set(YearEchoDataComponents.FUSE.get(),
						FuseState.ignite(server, player.getUUID(), FuseState.MATCH_CRACKER_DURATION));
			} else if (EnchantmentHelper.getItemEnchantmentLevel(flame, event.getBow()) > 0) {
				flameShot = ammo.is(YearEchoItems.FIRECRACKER_NORMAL.get());
				ammo.set(YearEchoDataComponents.FUSE.get(), FuseState.ignite(server, player.getUUID()));
			}
			if (ammo.has(YearEchoDataComponents.FUSE.get())) { YearEchoSounds.ignite(server, player); }
		}

		boolean spawned;
		if (isFirecracker) {
			ThrownFirecracker thrown = new ThrownFirecracker(YearEchoEntityTypes.FIRECRACKER_NORMAL.get(), server);
			thrown.setOwner(player);
			thrown.setPos(player.getX(), player.getEyeY() - 0.1, player.getZ());
			thrown.setItem(ammo);
			thrown.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F,
					power * BOW_LAUNCH_MULTIPLIER, 0.5F);
			spawned = server.addFreshEntity(thrown);
			if (spawned) {
				thrown.checkFuse(server);
			}
		} else {
			ThrownSnapCracker snap = new ThrownSnapCracker(YearEchoEntityTypes.FIRECRACKER_SNAP.get(), server);
			snap.setOwner(player);
			snap.setPos(player.getX(), player.getEyeY() - 0.1, player.getZ());
			snap.setItem(ammo);
			snap.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F,
					power * BOW_LAUNCH_MULTIPLIER, 0.5F);
			spawned = server.addFreshEntity(snap);
		}

		if (spawned) {
			if (FuseStackUtil.explosiveFuse(ammo) != null && FuseStackUtil.explosiveFuse(offhand) == null) {
				PyroProgress.lit(server, player.getUUID());
			}
			FuseIgnitionUtil.consumeLaunched(player, offhand);
			EquipmentSlot bowSlot = player.getMainHandItem() == event.getBow()
					? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
			event.getBow().hurtAndBreak(1, player, bowSlot);
			server.playSound(null, player.getX(), player.getY(), player.getZ(),
					SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.0F,
					1.0F / (server.getRandom().nextFloat() * 0.4F + 1.2F) + power * 0.5F);
			if (player instanceof ServerPlayer serverPlayer) {
				YearEchoCriteriaTriggers.BOW_SHOT.get().trigger(serverPlayer);
				if (flameShot) FestivalProgress.trigger(serverPlayer, "flame_bow_auto_ignite");
			}
		}
	}

	public static void rightClickBlock(PlayerInteractEvent.RightClickBlock event) {
		if (!event.getEntity().isShiftKeyDown() && event.getItemStack().is(YearEchoItemTags.FIRECRACKERS)
				&& event.getLevel().getBlockState(event.getPos()).is(Blocks.DECORATED_POT)) {
			if (event.getItemStack().has(YearEchoDataComponents.FUSE.get())) {
				if (event.getLevel() instanceof ServerLevel server) {
					PotTransfer.placeLit(server, event.getPos(), event.getEntity(), event.getItemStack());
				}
				event.setCanceled(true);
				event.setCancellationResult(InteractionResult.SUCCESS);
			}
			return;
		}
		if (ShowBlock.interact(event.getLevel(), event.getPos(), event.getEntity(), event.getHand())) {
			event.setCanceled(true);
			event.setCancellationResult(InteractionResult.SUCCESS);
			return;
		}
		if (event.getItemStack().getItem() instanceof PaperItem paper) {
			Block support = event.getLevel().getBlockState(event.getPos()).getBlock();
			if (support instanceof DoorBlock || support instanceof TrapDoorBlock
					|| (paper.getBlock() == YearEchoBlocks.FU.get() || paper.getBlock() == YearEchoBlocks.CAISHEN_PRINT.get())
					&& HomeDecoration.chestFront(event.getLevel().getBlockState(event.getPos()), event.getHitVec().getDirection())) {
				event.setUseBlock(TriState.FALSE);
				return;
			}
		}
		if (IncenseItem.interact(event.getLevel(), event.getPos(), event.getEntity(), event.getHand())) {
			event.setCanceled(true);
			event.setCancellationResult(InteractionResult.SUCCESS);
			return;
		}
		Player player = event.getEntity();
		if (event.getItemStack().getItem() instanceof FirecrackerPropItem && !player.isShiftKeyDown()
				&& !player.getOffhandItem().is(Tags.Items.SLIME_BALLS)) {
			return;
		}
		InteractionResult result = PropPlacement.place(player, event.getHand(), event.getHitVec());
		if (result != InteractionResult.PASS) {
			event.setCanceled(true);
			event.setCancellationResult(result);
		}
	}

	public static void entityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
		Entity target = event.getTarget();
		EntityHitResult hit = new EntityHitResult(target, target.position().add(event.getLocalPos()));
		InteractionResult result = PropPlacement.place(event.getEntity(), event.getHand(), hit);
		if (result != InteractionResult.PASS) {
			event.setCanceled(true);
			event.setCancellationResult(result == InteractionResult.FAIL && event.getLevel().isClientSide()
					? InteractionResult.CONSUME
					: result);
		}
	}

	@SubscribeEvent
	public static void onExplosionDetonate(ExplosionEvent.Detonate event) {
		if (!(event.getLevel() instanceof ServerLevel server)) {
			return;
		}

		Explosion explosion = event.getExplosion();
		BasinProgress.beforeBlast(server, explosion);
		ServerPlayer launcher = BlastPhysics.apply(server, explosion, event.getAffectedEntities());
		PyroProgress.chain(server, explosion, launcher == null ? null : launcher.getUUID(),
				owner -> triggerExplosionChainReaction(server, event, explosion, explosion.center(), owner));
		BasinProgress.afterBlast(server, explosion);
	}

	private static void triggerExplosionChainReaction(ServerLevel server, ExplosionEvent.Detonate event,
	                                                  Explosion explosion, Vec3 center, @Nullable UUID ownerUuid) {
		double chainRadius = Math.max(2.0, explosion.radius());
		double chainRadiusSqr = chainRadius * chainRadius;
		Entity sourceEntity = explosion.getDirectSourceEntity();

		Set<BlockPos> candidateBlocks = new LinkedHashSet<>();
		List<BlockPos> candidateContainers = new ArrayList<>();
		collectChainBlocks(server, center, chainRadius, candidateBlocks, candidateContainers);
		List<Entity> candidateEntities = server.getEntities(sourceEntity,
				new AABB(center, center).inflate(chainRadius),
				entity -> entity.isAlive() && entity.position().distanceToSqr(center) <= chainRadiusSqr
						&& !(entity instanceof BigRedFirecracker) && isChainCandidateEntity(entity));
		for (var red : BigRedFirecracker.near(server, new AABB(center, center).inflate(chainRadius))) {
			if (red != sourceEntity && red.within(center, chainRadiusSqr)) {
				candidateEntities.add(red);
			}
		}


		if (!candidateBlocks.isEmpty()) {
			event.getAffectedBlocks().removeIf(candidateBlocks::contains);
		}
		for (BlockPos pos : candidateBlocks) {
			if (!server.hasChunkAt(pos)) {
				continue;
			}
			BlockState state = server.getBlockState(pos);
			if (isChainCandidateBlock(server, pos, state)) {
				igniteChainBlock(server, pos, state, ownerUuid);
			}
		}

		for (BlockPos pos : candidateContainers) {
			if (!server.hasChunkAt(pos)) {
				continue;
			}
			if (server.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity container
					&& FirecrackerContainerIndex.isSupported(container)) {
				FirecrackerContainerIndex.triggerByExplosion(server, container, ownerUuid);
			}
		}

		for (Entity entity : candidateEntities) {
			event.getAffectedEntities().remove(entity);
			if (entity.isAlive() && !entity.isRemoved() && isChainCandidateEntity(entity)) {
				igniteChainEntity(server, entity, ownerUuid, center);
			}
		}
	}

	private static void collectChainBlocks(ServerLevel server, Vec3 center, double radius,
			Set<BlockPos> blocks, List<BlockPos> containers) {
		BlockPos min = BlockPos.containing(center.subtract(radius, radius, radius));
		BlockPos max = BlockPos.containing(center.add(radius, radius, radius));
		for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
			if (pos.distToCenterSqr(center) > radius * radius || !server.hasChunkAt(pos)) continue;

			BlockState state = server.getBlockState(pos);
			if (isChainCandidateBlock(server, pos, state)) {
				blocks.add(pos.immutable());
				continue;
			}
			if (state.hasBlockEntity() && FirecrackerContainerIndex.isSupported(server.getBlockEntity(pos))) {
				containers.add(pos.immutable());
			}
		}
	}

	private static boolean isChainCandidateBlock(ServerLevel server, BlockPos pos, BlockState state) {
		Block block = state.getBlock();
		if (block instanceof FirecrackerBlock) {
			return true;
		}
		if (block instanceof FuseWireBlock) {
			return !state.getValue(FuseWireBlock.LIT)
					|| (server.getBlockEntity(pos) instanceof FuseWireBlockEntity wire && wire.isBlastIgnited());
		}
		return block instanceof FireworkTubeBlock
				|| block instanceof BigRedCrackerBlock
				|| block instanceof LargeFireworkTubeBlock
				|| block instanceof TwoStageFirecrackerBlock
				|| block instanceof FirecrackerChainBlock;
	}

	private static boolean isChainCandidateEntity(Entity entity) {
		BigRedFirecracker red = BigRedFirecracker.from(entity);
		if (red != null) {
			return true;
		}
		if (entity instanceof FireworkCarrierEntity carrier && carrier.isSpentTube()) return false;
		if (entity instanceof ThrownFirecracker || entity instanceof ThrownSnapCracker
				|| entity instanceof FireworkTubeEntity || entity instanceof LargeFireworkTubeEntity
				|| entity instanceof TwoStageFirecrackerEntity) {
			return true;
		}
		if (entity instanceof FirecrackerChainEntity simple) {
			return !simple.isBurning();
		}
		if (entity instanceof ItemEntity drop) {
			return FirecrackerContainerIndex.isExplosiveStack(drop.getItem());
		}
		return false;
	}

	private static void igniteChainBlock(ServerLevel server, BlockPos pos, BlockState state, @Nullable UUID owner) {
		if (state.getBlock() instanceof BigRedCrackerBlock) {
			BigRedCrackerBlock.ignite(server, pos, owner);
			return;
		}
		Block block = state.getBlock();
		switch (block) {
			case FirecrackerBlock firecracker -> {
				if (server.getBlockEntity(pos) instanceof FirecrackerBlockEntity blockEntity) {
					long now = FuseState.now(server);
					FuseState existing = blockEntity.itemFuse(server);
					if (existing == null) {
						FuseState next = FuseState.igniteFromBlast(now, owner, firecracker.fuseDuration());
						PyroProgress.fuseLit(server, next);
						blockEntity.startFuse(server, next);
					} else if (existing.deadline() <= now + FuseState.DEFAULT_BLAST_DURATION) {
						if (!existing.wasEnvironmentExposed()) {
							blockEntity.startFuse(server, existing.withEnvironmentExposed(true));
						}
					} else {
						blockEntity.startFuse(server,
								existing.withRemaining(now, FuseState.DEFAULT_BLAST_DURATION).withEnvironmentExposed(true));
					}
				}
				return;
			}
			case FuseWireBlock fuseWire -> {
				if (server.getBlockEntity(pos) instanceof FuseWireBlockEntity wire) {
					wire.igniteFromBlast(server, owner, fuseWire.tier().blastFuseTicks());
				}
				return;
			}
			case FirecrackerChainBlock simple -> {
				if (server.removeBlock(pos, false)) {
					FirecrackerChainEntity entity = new FirecrackerChainEntity(YearEchoEntityTypes.FIRECRACKER_CHAIN.get(), server);
					entity.setPos(Vec3.atBottomCenterOf(pos));
					entity.setOldPosAndRot();
					if (server.addFreshEntity(entity)) {
						entity.igniteForChain(server, owner);
					}
				}
				return;
			}
			default -> {
			}
		}
		GeoPropBlockEntity propBlock = server.getBlockEntity(pos) instanceof GeoPropBlockEntity geo ? geo : null;
		switch (block) {
			case FireworkTubeBlock ignored -> {
				FireworkTubeEntity firework = new FireworkTubeEntity(YearEchoEntityTypes.FIREWORK_TUBE_NORMAL.get(), server);
				firework.setIgnited(false);
				firework.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
				firework.setWaterproof(state.getValue(FirecrackerWaterproof.COATED));
				if (propBlock != null) {
					firework.setFireworks(propBlock.getFireworks());
				}
				if (firework.replaceBlockAndClaimBasin(server, pos, state)) {
					firework.igniteForChainDetonation(server, owner);
				}
			}
			case LargeFireworkTubeBlock ignored -> {
				LargeFireworkTubeEntity firework = new LargeFireworkTubeEntity(YearEchoEntityTypes.FIREWORK_TUBE_LARGE.get(), server);
				firework.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
				firework.setWaterproof(state.getValue(FirecrackerWaterproof.COATED));
				if (propBlock != null) {
					firework.setFireworks(propBlock.getFireworks());
				}
				if (firework.replaceBlockAndClaimBasin(server, pos, state)) {
					firework.igniteForChainDetonation(server, owner);
				}
			}
			case TwoStageFirecrackerBlock ignored -> {
				TwoStageFirecrackerEntity firecracker = new TwoStageFirecrackerEntity(
						YearEchoEntityTypes.FIRECRACKER_TWO_STAGE.get(), server);
				firecracker.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
				firecracker.setWaterproof(state.getValue(FirecrackerWaterproof.COATED));
				if (propBlock != null) {
					firecracker.setFireworks(propBlock.getFireworks());
				}
				if (firecracker.replaceBlockAndClaimBasin(server, pos, state)) {
					firecracker.igniteForChainDetonation(server, owner);
				}
			}
			default -> {
			}
		}
	}

	private static void igniteChainEntity(ServerLevel server, Entity entity, @Nullable UUID owner, Vec3 center) {
		BigRedFirecracker red = BigRedFirecracker.from(entity);
		if (red != null) {
			red.igniteNear(server, owner, center, BigRedFirecracker.INITIAL_DELAY);
			return;
		}
		if (entity instanceof ThrownFirecracker thrown) {
			ItemStack stack = thrown.getItem();
			ItemStack lit = FuseStackUtil.igniteForChain(server, stack, owner);
			if (lit != stack) {
				thrown.setItem(lit);
				thrown.checkFuse(server);
			}
		} else if (entity instanceof ThrownSnapCracker snap) {
			snap.armChainDetonation(server, owner);
		} else if (entity instanceof FirecrackerChainEntity simple) {
			simple.igniteForChain(server, owner);
		} else if (entity instanceof FireworkTubeEntity festival) {
			festival.igniteForChainDetonation(server, owner);
		} else if (entity instanceof LargeFireworkTubeEntity rideable) {
			rideable.igniteForChainDetonation(server, owner);
		} else if (entity instanceof TwoStageFirecrackerEntity twoStage) {
			twoStage.igniteForChainDetonation(server, owner);
		} else if (entity instanceof ItemEntity drop) {
			ItemStack stack = drop.getItem();
			ItemStack lit = FuseStackUtil.igniteForChain(server, stack, owner);
			if (lit != stack) {
				drop.setItem(lit);
			}
			FirecrackerScheduler.itemTicked(server, drop);
		}
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onExplosionKnockback(ExplosionKnockbackEvent event) {
		if (event.getLevel() instanceof ServerLevel && event.getAffectedEntity() instanceof FireworkCarrierEntity firework
				&& event.getExplosion().getDirectSourceEntity() instanceof PrimedTnt tnt && firework.hasTntImpulse(tnt)) {
			event.setKnockbackVelocity(Vec3.ZERO);
		}
	}

	@SubscribeEvent
	public static void chunkLoaded(ChunkEvent.Load event) {
		if (event.getLevel() instanceof ServerLevel level && event.getChunk() instanceof LevelChunk chunk) {
			FirecrackerScheduler.chunkLoaded(level, chunk.getPos());
		}
	}

	@SubscribeEvent
	public static void chunkUnloaded(ChunkEvent.Unload event) {
		if (event.getLevel() instanceof ServerLevel level) {
			FirecrackerScheduler.chunkUnloaded(level, event.getChunk().getPos());
		}
	}

	@SubscribeEvent
	public static void fireworkDamage(LivingDamageEvent.Post event) {
		NianEvents.fall(event);
		if (event.getEntity() instanceof ServerPlayer player && event.getEntity().level() instanceof ServerLevel level
				&& event.getHealthDamage() > 0 && (event.getSource().is(DamageTypeTags.IS_EXPLOSION)
				|| event.getSource().is(DamageTypes.FIREWORKS))) {
			PyroProgress.blastDamage(level, player);
		}
	}

	@SubscribeEvent
	public static void playerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) PyroProgress.claim(player);
	}

	@SubscribeEvent
	public static void itemJoined(EntityJoinLevelEvent event) {
		if (event.getLevel() instanceof ServerLevel level && event.getEntity() instanceof PrimedTnt tnt) {
			PyroProgress.tntJoined(level, tnt);
		}
		if (event.getLevel() instanceof ServerLevel level && event.getEntity() instanceof ItemEntity item) {
			FirecrackerScheduler.itemJoined(level, item);
		}
	}

	public static void itemTicked(EntityTickEvent.Post event) {
		EntityMotion.afterEntityTick(event.getEntity());
		if (event.getEntity() instanceof PrimedTnt tnt && tnt.level() instanceof ServerLevel server
				&& BasinContacts.hasProps(server)) {
			FlyingBasinEntity.updateTntBasins(server, tnt);
		}
		if (event.getEntity() instanceof ItemEntity item && item.level() instanceof ServerLevel level) {
			PotTransfer.dropped(level, item);
			FirecrackerScheduler.itemTicked(level, item);
		}
	}

	@SubscribeEvent
	public static void levelUnloaded(LevelEvent.Unload event) {
		if (event.getLevel() instanceof Level level) {
			BasinContacts.levelUnloaded(level);
		}
		if (event.getLevel() instanceof ServerLevel level) {
			PropTicks.levelUnloaded(level);
			FirecrackerScheduler.levelUnloaded(level);
			EntityMotion.levelUnloaded(level);
			SnapCrackerTicks.levelUnloaded(level);
		}
	}

	@SubscribeEvent
	public static void serverStopped(ServerStoppedEvent event) {
		FirecrackerScheduler.serverStopped(event.getServer());
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void serverTick(ServerTickEvent.Post event) {
		FirecrackerScheduler.serverTick(event.getServer());
	}

	@EventBusSubscriber(modid = YearEcho.MOD_ID, value = Dist.DEDICATED_SERVER)
	public static class DedicatedServer {
		@SubscribeEvent
		public static void entityTick(EntityTickEvent.Post event) {
			itemTicked(event);
		}
	}
}
