package top.ctnstudio.yearecho.events;

import top.ctnstudio.yearecho.common.decoration.PaperEdit;
import top.ctnstudio.yearecho.server.firecracker.FuseExposure;
import top.ctnstudio.yearecho.server.firecracker.BlastFishing;
import top.ctnstudio.yearecho.world.entity.firework.PlacedSparkler;
import top.ctnstudio.yearecho.world.item.firework.LongFireworkTubeItem;
import top.ctnstudio.yearecho.common.advancement.FestivalAchievements;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import top.ctnstudio.yearecho.common.firework.WorkbenchRules;
import top.ctnstudio.yearecho.network.clientbound.WorkbenchRulesPayload;
import top.ctnstudio.yearecho.common.firework.ShowRocketFlight;
import top.ctnstudio.yearecho.server.firecracker.ChainIgnition;
import top.ctnstudio.yearecho.api.physics.BlastField;
import java.util.UUID;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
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
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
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
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ArrowLooseEvent;
import net.neoforged.neoforge.event.entity.living.LivingGetProjectileEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.ExplosionKnockbackEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.common.decoration.HomeDecoration;
import top.ctnstudio.yearecho.world.block.firecracker.FuseWireBlock;
import top.ctnstudio.yearecho.world.item.decoration.IncenseItem;
import top.ctnstudio.yearecho.world.item.decoration.PaperItem;
import top.ctnstudio.yearecho.world.entity.firecracker.BigRedFirecracker;
import top.ctnstudio.yearecho.world.entity.firecracker.FlyingBasinEntity;
import top.ctnstudio.yearecho.world.entity.firework.FireworkCarrierEntity;
import top.ctnstudio.yearecho.world.entity.projectile.firecracker.BowProjectile;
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
import top.ctnstudio.yearecho.server.firecracker.FirecrackerScheduler;
import top.ctnstudio.yearecho.server.firecracker.PotTransfer;
import top.ctnstudio.yearecho.server.firecracker.PyroProgress;
import top.ctnstudio.yearecho.server.physics.BasinContacts;
import top.ctnstudio.yearecho.server.physics.BasinProgress;
import top.ctnstudio.yearecho.server.physics.BlastPhysics;
import top.ctnstudio.yearecho.server.physics.EntityMotion;
import top.ctnstudio.yearecho.server.physics.PropTicks;
import top.ctnstudio.yearecho.util.firecracker.FuseIgnitionUtil;
import top.ctnstudio.yearecho.util.server.firecracker.FuseStackUtil;

@SuppressWarnings("deprecation")
@EventBusSubscriber(modid = YearEcho.MOD_ID)
public class FirecrackerWorldEvents {
	private static final float MIN_BOW_POWER = 0.15F;
	private static final float BOW_LAUNCH_MULTIPLIER = 2.6F;

	@SubscribeEvent
	public static void bowAmmo(LivingGetProjectileEvent event) {
		if (!(event.getEntity() instanceof Player player) || !(event.getProjectileWeaponItemStack().getItem() instanceof BowItem)) return;

		ItemStack offhand = player.getOffhandItem();
		if (FirecrackerItem.isThrowable(offhand) || offhand.getItem() instanceof SnapCrackerItem) {
			event.setProjectileItemStack(offhand);
		}
	}

	@SubscribeEvent
	public static void arrowLoose(ArrowLooseEvent event) {
		Player player = event.getEntity();
		ItemStack offhand = player.getOffhandItem();
		boolean isFirecracker = FirecrackerItem.isThrowable(offhand);
		boolean isSnapCracker = offhand.getItem() instanceof SnapCrackerItem;
		if (!isFirecracker && !isSnapCracker) {
			return;
		}

		event.setCanceled(true);
		float power = BowItem.getPowerForTime(event.getCharge());
		if (power < MIN_BOW_POWER) {
			return;
		}

		Level level = event.getLevel();
		if (!(level instanceof ServerLevel server)) {
			return;
		}

		ItemStack ammo = offhand.copyWithCount(1);
		boolean flameShot = isFirecracker && igniteArrow(server, player, ammo, event.getBow());
		boolean spawned = isFirecracker
				? launchArrow(server, player, ammo, power, new ThrownFirecracker(FirecrackerItem.projectileType(ammo), server))
				: launchArrow(server, player, ammo, power, new ThrownSnapCracker(YearEchoEntityTypes.FIRECRACKER_SNAP.get(), server));
		if (!spawned) return;
		settleShot(event, server, player, ammo, offhand, power, flameShot);
	}

	private static boolean igniteArrow(ServerLevel server, Player player, ItemStack ammo, ItemStack bow) {
		Holder<Enchantment> flame = server.registryAccess()
				.lookupOrThrow(Registries.ENCHANTMENT)
				.getOrThrow(Enchantments.FLAME);
		boolean flameShot = false;
		if (!ammo.has(YearEchoDataComponents.FUSE.get()) && FuseExposure.canLight(player, ammo)) {
			if (FirecrackerItem.isMatchCracker(ammo)) {
				ammo.set(YearEchoDataComponents.FUSE.get(),
						FuseExposure.ignite(server, ammo, player.getUUID(), FuseState.MATCH_CRACKER_DURATION));
			} else {
				if (EnchantmentHelper.getItemEnchantmentLevel(flame, bow) > 0) {
					flameShot = ammo.is(YearEchoItems.FIRECRACKER_NORMAL.get());
					ammo.set(YearEchoDataComponents.FUSE.get(), FuseExposure.ignite(server, ammo, player.getUUID(), FuseState.STANDARD_DURATION));
				}
			}
			if (ammo.has(YearEchoDataComponents.FUSE.get())) { YearEchoSounds.ignite(server, player); }
		}
		return flameShot;
	}

	private static <T extends Entity & BowProjectile> boolean launchArrow(ServerLevel server, Player player,
			ItemStack ammo, float power, T projectile) {
		projectile.setOwner(player);
		if (projectile instanceof ThrownSnapCracker snap) {
			snap.shotFromBow();
		}
		if (projectile instanceof ThrownFirecracker thrown) {
			thrown.shotFromBow();
		}
		projectile.setPos(player.getX(), player.getEyeY() - 0.1, player.getZ());
		projectile.setItem(ammo);
		projectile.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, power * BOW_LAUNCH_MULTIPLIER, 0.5F);
		if (!server.addFreshEntity(projectile)) return false;
		if (projectile instanceof ThrownFirecracker thrown) { thrown.checkFuse(server); }
		return true;
	}

	private static void settleShot(ArrowLooseEvent event, ServerLevel server, Player player, ItemStack ammo,
			ItemStack offhand, float power, boolean flameShot) {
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
			if (flameShot) { FestivalProgress.trigger(serverPlayer, "flame_bow_auto_ignite"); }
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
		if (PlacedSparkler.use(event.getLevel(), event.getEntity(), event.getHand(), event.getPos(), event.getHitVec().getDirection())
				|| ShowBlock.interact(event.getLevel(), event.getPos(), event.getEntity(), event.getHand())) {
			event.setCanceled(true);
			event.setCancellationResult(InteractionResult.SUCCESS);
			return;
		}
		if (event.getItemStack().is(YearEchoItems.PAPER_CUT.get())
				&& event.getLevel().getBlockState(event.getPos()).getBlock() instanceof DoorBlock) {
			event.setUseBlock(TriState.FALSE);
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
		if (LongFireworkTubeItem.lightPair(event.getLevel(), event.getEntity(), event.getPos())
				|| IncenseItem.interact(event.getLevel(), event.getPos(), event.getEntity(), event.getHand())) {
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

	/** 26.1 的 neighborChanged 不再传来源坐标，直接使用火源通知的相邻面。 */
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onIgnitionSourceChanged(BlockEvent.NeighborNotifyEvent event) {
		var source = event.getState();
		if (!(source.is(Blocks.FIRE) || source.is(Blocks.SOUL_FIRE) || source.is(Blocks.LAVA))
				|| !(event.getLevel() instanceof ServerLevel server)) return;
		for (Direction side : event.getNotifiedSides()) {
			var pos = event.getPos().relative(side);
			if (!server.hasChunkAt(pos)) continue;
			var state = server.getBlockState(pos);
			if (state.getBlock() instanceof FuseWireBlock && !state.getValue(FuseWireBlock.LIT)) {
				FuseWireBlock.ignite(server, pos, side.getAxis().isHorizontal() ? side.getOpposite() : null, null);
			}
		}
	}

	/** 只替换刚出膛的编程烟花和礼花筒弹药，普通火箭仍使用原声。 */
	@SubscribeEvent
	public static void launchSound(PlayLevelSoundEvent.AtPosition event) {
		if (!(event.getLevel() instanceof ServerLevel server) || event.getSound() == null
				|| event.getSound().value() != SoundEvents.FIREWORK_ROCKET_LAUNCH) return;

		if (ShowRocketFlight.takeLaunch(server, event.getPosition())) {
			event.setSound(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(YearEchoSounds.FIREWORK_LAUNCH.get()));
		}
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void programmedRocketHit(ProjectileImpactEvent event) {
		if (!(event.getProjectile() instanceof FireworkRocketEntity rocket)
				|| !(event.getRayTraceResult() instanceof BlockHitResult hit) || !ShowRocketFlight.ignoresBlock(rocket)) return;

		// Non-impact shots skip the block callback but keep Projectile.onHit's landing vibration.
		event.setCanceled(true);
		var level = rocket.level();
		var pos = hit.getBlockPos();
		level.gameEvent(GameEvent.PROJECTILE_LAND, pos, GameEvent.Context.of(rocket, level.getBlockState(pos)));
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
				owner -> ChainIgnition.detonate(server, explosion.center(), explosion.radius(),
						explosion.getDirectSourceEntity(), owner, event.getAffectedBlocks(), event.getAffectedEntities(), true));
		BasinProgress.afterBlast(server, explosion);
	}

	public static void applyBigRedBlast(ServerLevel server, BigRedFirecracker source, BlastField field,
			double radius, @Nullable UUID owner) {
		ChainIgnition.applyBigRedBlast(server, source, field, radius, owner);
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
	public static void leaveDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
		PaperEdit.invalidate(event.getEntity());
	}

	@SubscribeEvent
	public static void leaveServer(PlayerEvent.PlayerLoggedOutEvent event) {
		PaperEdit.invalidate(event.getEntity());
	}

	@SubscribeEvent
	public static void playerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			PyroProgress.claim(player);
			FestivalAchievements.login(player);
		}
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
		PlacedSparkler.tick(event.getEntity());
		BlastFishing.tick(event.getEntity());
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

	@SubscribeEvent
	public static void syncWorkbench(OnDatapackSyncEvent event) {
		var players = event.getPlayerList();
		var rules = WorkbenchRules.current(players.getServer().getResourceManager());
		var payload = new WorkbenchRulesPayload(rules.encode());
		for (var target : players.getPlayers()) {
			if (event.getPlayer() == null || event.getPlayer() == target) {
				PacketDistributor.sendToPlayer(target, payload);
			}
		}
	}
}
