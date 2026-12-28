package top.ctnstudio.yearecho.food;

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
import net.minecraft.core.component.DataComponents;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import top.ctnstudio.yearecho.registry.YearEchoItems;

public final class MealEvents {
	private MealEvents() {}

	public static void allow(MobEffectEvent.Applicable event) {
		var effect = event.getEffectInstance().getEffect();
		var target = event.getEntity();
		if ((target.hasEffect(MealBuff.BAN) && effect.value().isBeneficial())
				|| (target.hasEffect(MealBuff.WARM) && (effect == MobEffects.WEAKNESS || effect == MobEffects.MOVEMENT_SLOWDOWN))) {
			event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
		}
	}

	public static void speed(LivingEntityUseItemEvent.Start event) {
		ItemStack stack = event.getItem();
		if (event.getEntity().hasEffect(MealBuff.CHILI) && stack.has(DataComponents.FOOD)) {
			event.setDuration(Math.max(1, event.getDuration() / 2));
		}
	}

	public static void fall(LivingFallEvent event) {
		if (!(event.getEntity() instanceof ServerPlayer player) || !player.hasEffect(MealBuff.WOOL)) return;
		event.setDamageMultiplier(0);
		if (event.getDistance() <= 3 || player.getAbilities().flying) return;
		var wool = new ItemStack(Items.WHITE_WOOL, 2 + player.getRandom().nextInt(3));
		player.level().addFreshEntity(new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), wool));
	}

	public static void damage(LivingIncomingDamageEvent event) {
		var victim = event.getEntity();
		var source = event.getSource();
		if ((source.is(DamageTypes.FREEZE) && victim.hasEffect(MealBuff.WARM))
				|| (source.is(DamageTypes.STARVE) && victim.hasEffect(MealBuff.FASTING))
				|| (source.is(DamageTypes.FALL) && victim.hasEffect(MealBuff.WOOL))) {
			event.setCanceled(true);
			return;
		}
		if (source.getEntity() instanceof ServerPlayer attacker && attacker != victim && !source.is(DamageTypes.THORNS) && attacker.hasEffect(MealBuff.SLOW)) {
			MealEffects.grant(victim, MobEffects.MOVEMENT_SLOWDOWN, 100);
		}
	}

	public static void mine(PlayerEvent.BreakSpeed event) {
		Player player = event.getEntity();
		if (!player.isUnderWater()) return;
		if (player.hasEffect(MealBuff.FISH)) {
			float multiplier = (float)player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.SUBMERGED_MINING_SPEED);
			if (multiplier > 0 && multiplier < 1) {
				event.setNewSpeed(event.getNewSpeed() / multiplier);
			}
		}
	}

	public static void tick(PlayerTickEvent.Post event) {
		if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive()) return;
		MealEffects.tickBun(player);
		var delay = player.getEffect(MealBuff.DELAY);
		if (delay != null && delay.getDuration() == 1 && MealEffects.grant(player, MealBuff.HEART, MealEffects.TIME)) {
			player.getPersistentData().putFloat("yearecho_meal_floor", player.getHealth());
			player.heal(MealEffects.EXTRA_HEALTH);
		}
		var tea = player.getEffect(MealBuff.TEA);
		if (tea != null && (tea.getDuration() - 1) % MealEffects.TEA_STEP == 0 && tea.getDuration() <= MealEffects.TEA_STEP * 3) {
			player.getFoodData().eat(1, 0);
		}
		if (player.hasEffect(MealBuff.FISH) || player.hasEffect(MealBuff.TIDE)) {
			player.setAirSupply(player.getMaxAirSupply());
		}
	}

	public static void feed(PlayerInteractEvent.EntityInteract event) {
		var stack = event.getItemStack();
		if (!stack.is(YearEchoItems.WANHUA_TEA.get()) || !(event.getTarget() instanceof LivingEntity target)
				|| !target.isAlive() || event.getEntity().isSpectator()) return;
		event.setCancellationResult(InteractionResult.SUCCESS);
		event.setCanceled(true);
		if (!(event.getEntity() instanceof ServerPlayer player)) return;
		if (target instanceof ServerPlayer guest) {
			if (guest.isSpectator()) return;
			guest.getFoodData().eat(2, 0.6F);
		} else {
			if (!feedMob(event, stack, target, player)) return;
		}
		if (!player.getAbilities().instabuild) {
			stack.shrink(1);
		}
	}

	private static boolean feedMob(PlayerInteractEvent.EntityInteract event, ItemStack stack, LivingEntity target, ServerPlayer player) {
		if (target instanceof Animal animal) {
			return TeaFeeding.offer(animal, player, event.getHand(), stack);
		}
		if (target.getHealth() >= target.getMaxHealth()) return false;
		target.heal(2);
		return true;
	}

	public static void tooltip(net.neoforged.neoforge.event.entity.player.ItemTooltipEvent event) {
		var meal = Meal.of(event.getItemStack().getItem());
		if (meal != null) {
			event.getToolTip().add(net.minecraft.network.chat.Component.translatable(
					"tooltip.yearecho.meal." + meal.name().toLowerCase(java.util.Locale.ROOT)).withStyle(net.minecraft.ChatFormatting.GRAY));
		}
	}
}
