package top.ctnstudio.yearecho.food;

import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.InteractionResult;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.TickEvent;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.registry.YearEchoItems;

@EventBusSubscriber(modid = YearEcho.MOD_ID)
public final class MealEvents {
	private MealEvents() {}

	@SubscribeEvent
	public static void allow(MobEffectEvent.Applicable event) {
		var effect = event.getEffectInstance().getEffect();
		var target = event.getEntity();
		if ((target.hasEffect(MealBuff.BAN.get()) && effect.isBeneficial())
				|| (target.hasEffect(MealBuff.WARM.get()) && (effect == MobEffects.WEAKNESS || effect == MobEffects.MOVEMENT_SLOWDOWN))) {
			event.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
		}
	}

	@SubscribeEvent
	public static void speed(LivingEntityUseItemEvent.Start event) {
		ItemStack stack = event.getItem();
		if (event.getEntity().hasEffect(MealBuff.CHILI.get()) && stack.isEdible()) {
			event.setDuration(Math.max(1, event.getDuration() / 2));
		}
	}

	@SubscribeEvent
	public static void fall(LivingFallEvent event) {
		if (!(event.getEntity() instanceof ServerPlayer player) || !player.hasEffect(MealBuff.WOOL.get())) return;
		event.setDamageMultiplier(0);
		if (event.getDistance() <= 3 || player.getAbilities().flying) return;
		var wool = new ItemStack(Items.WHITE_WOOL, 2 + player.getRandom().nextInt(3));
		player.level().addFreshEntity(new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), wool));
	}

	@SubscribeEvent
	public static void damage(LivingAttackEvent event) {
		var victim = event.getEntity();
		var source = event.getSource();
		if ((source.is(DamageTypes.FREEZE) && victim.hasEffect(MealBuff.WARM.get()))
				|| (source.is(DamageTypes.STARVE) && victim.hasEffect(MealBuff.FASTING.get()))
				|| (source.is(DamageTypes.FALL) && victim.hasEffect(MealBuff.WOOL.get()))) {
			event.setCanceled(true);
			return;
		}
		if ((source.is(DamageTypes.PLAYER_ATTACK) || source.is(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE))
				&& source.getEntity() instanceof ServerPlayer attacker && attacker != victim && attacker.hasEffect(MealBuff.SLOW.get())) {
			MealEffects.grant(victim, MobEffects.MOVEMENT_SLOWDOWN, 100);
		}
	}

	@SubscribeEvent
	public static void mine(PlayerEvent.BreakSpeed event) {
		Player player = event.getEntity();
		if (!player.isUnderWater()) return;
		if (player.hasEffect(MealBuff.FISH.get())) {
			float multiplier = net.minecraft.world.item.enchantment.EnchantmentHelper.hasAquaAffinity(player) ? 1 : 0.2F;
			if (multiplier > 0 && multiplier < 1) {
				event.setNewSpeed(event.getNewSpeed() / multiplier);
			}
		}
	}

	@SubscribeEvent
	public static void tick(TickEvent.PlayerTickEvent event) {
		if (event.phase != TickEvent.Phase.END) return;
		if (!(event.player instanceof ServerPlayer player) || !player.isAlive()) return;
		MealEffects.tickBun(player);
		var delay = player.getEffect(MealBuff.DELAY.get());
		if (delay != null && delay.getDuration() == 1 && MealEffects.grant(player, MealBuff.HEART.get(), MealEffects.TIME)) {
			player.getPersistentData().putFloat("yearecho_meal_floor", player.getHealth());
			player.heal(MealEffects.EXTRA_HEALTH);
		}
		var tea = player.getEffect(MealBuff.TEA.get());
		if (tea != null && (tea.getDuration() - 1) % MealEffects.TEA_STEP == 0 && tea.getDuration() <= MealEffects.TEA_STEP * 3) {
			player.getFoodData().eat(1, 0);
		}
		if (player.hasEffect(MealBuff.FISH.get()) || player.hasEffect(MealBuff.TIDE.get())) {
			player.setAirSupply(player.getMaxAirSupply());
		}
	}

	@SubscribeEvent
	public static void feed(PlayerInteractEvent.EntityInteract event) {
		var stack = event.getItemStack();
		if (!stack.is(YearEchoItems.WANHUA_TEA.get()) || !(event.getTarget() instanceof LivingEntity target)
				|| !target.isAlive() || event.getEntity().isSpectator()) return;
		event.setCancellationResult(InteractionResult.SUCCESS);
		event.setCanceled(true);
		if (!(event.getEntity() instanceof ServerPlayer player)) return;
		if (feedTarget(target, player, event.getHand(), stack) && !player.getAbilities().instabuild) {
			stack.shrink(1);
		}
	}

	private static boolean feedTarget(LivingEntity target, ServerPlayer player, net.minecraft.world.InteractionHand hand, ItemStack stack) {
		if (target instanceof ServerPlayer guest) {
			if (guest.isSpectator()) return false;
			guest.getFoodData().eat(2, 0.6F);
			return true;
		}
		if (target instanceof Animal animal) return TeaFeeding.offer(animal, player, hand, stack);
		if (target.getHealth() >= target.getMaxHealth()) return false;
		target.heal(2);
		return true;
	}

	@SubscribeEvent
	public static void tooltip(net.minecraftforge.event.entity.player.ItemTooltipEvent event) {
		var meal = Meal.of(event.getItemStack().getItem());
		if (meal != null) {
			event.getToolTip().add(net.minecraft.network.chat.Component.translatable(
					"tooltip.yearecho.meal." + meal.name().toLowerCase(java.util.Locale.ROOT)).withStyle(net.minecraft.ChatFormatting.GRAY));
		}
	}
}
