package top.ctnstudio.yearecho.events;

import top.ctnstudio.yearecho.common.firework.CrackerProgram;
import top.ctnstudio.yearecho.network.clientbound.FirecrackerBurstPayload;
import top.ctnstudio.yearecho.server.firecracker.FirecrackerExplosion;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.world.entity.festival.NianBeast;
import top.ctnstudio.yearecho.common.gameplay.festival.NianEncounter;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.registry.YearEchoSounds;

@EventBusSubscriber(modid = YearEcho.MOD_ID)
public final class NianEvents {
	private NianEvents() {}

	@SubscribeEvent
	public static void meal(LivingEntityUseItemEvent.Finish event) {
		if (event.getEntity() instanceof ServerPlayer player && event.getItem().is(YearEchoItems.DUMPLING.get())) {
			NianEncounter.ateDumpling(player);
		}
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void consume(LivingEntityUseItemEvent.Start event) {
		if (!(event.getEntity() instanceof ServerPlayer player)) return;
		if (event.getItem() == player.getMainHandItem() && locked(player)) {
			event.setCanceled(true);
		} else {
			if (edible(event.getItem()) && nearby(player).stream().anyMatch(NianBeast::cooking)) {
				event.setDuration(Math.max(1, event.getDuration() / 2));
			}
		}
	}

	@SubscribeEvent
	public static void steal(LivingEntityUseItemEvent.Tick event) {
		if (!(event.getEntity() instanceof ServerPlayer player) || event.getDuration() > 2 || !edible(event.getItem())) return;
		List<NianBeast> nearby = nearby(player);
		if (nearby.stream().anyMatch(NianBeast::cooking) || nearby.stream().noneMatch(beast -> beast.steal(player))) return;
		ItemStack stack = player.getUseItem();
		boolean bottle = stack.is(Items.POTION);
		player.stopUsingItem();
		// The vanilla tick decrements this value after the hook and finishes at zero.
		event.setDuration(2);
		if (!player.isCreative()) {
			stack.shrink(1);
			if (bottle) { player.getInventory().placeItemBackInInventory(new ItemStack(Items.GLASS_BOTTLE)); }
		}
	}

	private static boolean edible(ItemStack stack) {
		return stack.getUseAnimation() == UseAnim.EAT || stack.getUseAnimation() == UseAnim.DRINK;
	}

	private static List<NianBeast> nearby(ServerPlayer player) {
		return player.level().getEntitiesOfClass(NianBeast.class, player.getBoundingBox().inflate(10), NianBeast::wild);
	}

	private static boolean locked(ServerPlayer player) {
		return !player.isCreative() && !player.isSpectator() && !player.level().getEntitiesOfClass(NianBeast.class,
				player.getBoundingBox().inflate(18), NianBeast::bombing).isEmpty();
	}

	static boolean blocked(PlayerInteractEvent event) {
		return event.getHand() == InteractionHand.MAIN_HAND && event.getEntity() instanceof ServerPlayer player && locked(player);
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void leftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
		if (blocked(event)) { event.setCanceled(true); }
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void attack(AttackEntityEvent event) {
		if (event.getEntity() instanceof ServerPlayer player && locked(player)) { event.setCanceled(true); }
	}

	@SubscribeEvent
	public static void impact(ProjectileImpactEvent event) {
		if (!(event.getProjectile() instanceof Snowball ball) || !(ball.level() instanceof ServerLevel level)) return;
		Vec3 point = event.getRayTraceResult().getLocation();
		if (ball.getOwner() instanceof NianBeast beast) {
			if (ball.getItem().is(YearEchoItems.FIRECRACKER_NORMAL.get())) {
				beast.impact(level, point);
				event.setCanceled(true);
				ball.discard();
			} else {
				if (event.getRayTraceResult() instanceof EntityHitResult hit && hit.getEntity() instanceof ServerPlayer) {
					beast.playSound(SoundEvents.FOX_AMBIENT, 1, 1.6F);
				}
			}
		} else {
			if (ball.getItem().is(YearEchoItems.SKY_MONKEY.get()) && ball.getOwner() instanceof ServerPlayer player) {
				int appearance = CrackerProgram.appearance(ball.getItem(), 0);
				if (appearance != 0) {
					FirecrackerExplosion.sendEffect(level, point, FirecrackerBurstPayload.Style.SNAP, appearance);
				}
				level.sendParticles(ParticleTypes.FIREWORK, point.x, point.y, point.z, 18, 0.4, 0.4, 0.4, 0.12);
				for (NianBeast beast : level.getEntitiesOfClass(NianBeast.class, new AABB(point, point).inflate(3))) {
					beast.interruptLaunch(player);
				}
				ball.playSound(YearEchoSounds.FIREWORK_BURST.get(), 1, 1.3F);
				event.setCanceled(true);
				ball.discard();
			}
		}
	}

	public static void fall(LivingDamageEvent event) {
		if (event.getAmount() <= 0 || !event.getSource().is(DamageTypeTags.IS_FALL)) return;
		var victim = event.getEntity();
		for (NianBeast beast : victim.level().getEntitiesOfClass(NianBeast.class, victim.getBoundingBox().inflate(48))) {
			beast.landed(victim);
		}
	}
}
