package top.ctnstudio.yearecho.food;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.registry.YearEchoItems;

@EventBusSubscriber(modid = YearEcho.MOD_ID)
public final class MealEvents {
	private MealEvents() {}

	@SubscribeEvent
	public static void allow(MobEffectEvent.Applicable event) {
		var effect = event.getEffectInstance().getEffect();
		var target = event.getEntity();
		if ((target.hasEffect(MealBuff.BAN) && effect.value().isBeneficial())
				|| (target.hasEffect(MealBuff.WARM) && (effect == MobEffects.WEAKNESS || effect == MobEffects.SLOWNESS))) {
			event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
		}
	}

	@SubscribeEvent
	public static void speed(LivingEntityUseItemEvent.Start event) {
		ItemStack stack = event.getItem();
		if (event.getEntity().hasEffect(MealBuff.CHILI) && stack.has(DataComponents.FOOD)) {
			event.setDuration(Math.max(1, event.getDuration() / 2));
		}
	}

	@SubscribeEvent
	public static void fall(LivingFallEvent event) {
		if (!(event.getEntity() instanceof ServerPlayer player) || !player.hasEffect(MealBuff.WOOL)) return;
		event.setDamageMultiplier(0);
		if (event.getDistance() <= 3 || player.getAbilities().flying) return;
		var wool = new ItemStack(Items.WHITE_WOOL, 2 + player.getRandom().nextInt(3));
		player.level().addFreshEntity(new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), wool));
	}

	@SubscribeEvent
	public static void damage(LivingIncomingDamageEvent event) {
		var victim = event.getEntity();
		var source = event.getSource();
		if ((source.is(DamageTypes.FREEZE) && victim.hasEffect(MealBuff.WARM))
				|| (source.is(DamageTypes.STARVE) && victim.hasEffect(MealBuff.FASTING))
				|| (source.is(DamageTypes.FALL) && victim.hasEffect(MealBuff.WOOL))) {
			event.setCanceled(true);
			return;
		}
		if ((source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.ARROW))
				&& source.getEntity() instanceof ServerPlayer attacker && attacker != victim && attacker.hasEffect(MealBuff.SLOW)) {
			MealEffects.grant(victim, MobEffects.SLOWNESS, 100);
		}
	}

	@SubscribeEvent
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

	@SubscribeEvent
	public static void tick(PlayerTickEvent.Post event) {
		if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive()) return;
		MealEffects.tickBun(player);
		if (player.hasEffect(MealBuff.WARM)) {
			player.setTicksFrozen(0);
		}
		var delay = player.getEffect(MealBuff.DELAY);
		if (delay != null && delay.getDuration() == 1 && MealEffects.grant(player, MealBuff.HEART, MealEffects.TIME)) {
			player.getPersistentData().putFloat("yearecho_meal_floor", player.getHealth());
			player.heal(MealEffects.EXTRA_HEALTH);
		}
		var tea = player.getEffect(MealBuff.TEA);
		if (tea != null && (tea.getDuration() - 1) % MealEffects.TEA_STEP == 0 && tea.getDuration() <= MealEffects.TEA_STEP * 3) {
			player.getFoodData().eat(1, 0);
		}
		var tide = player.getEffect(MealBuff.TIDE);
		if (tide != null && !player.hasEffect(MobEffects.CONDUIT_POWER)) {
			MealEffects.grant(player, MobEffects.CONDUIT_POWER, tide.getDuration());
		}
		if (player.hasEffect(MealBuff.FISH) || tide != null) {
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
		if (!feedTarget(player, target, event.getHand(), stack)) return;
		if (!player.getAbilities().instabuild) {
			stack.shrink(1);
			player.getInventory().placeItemBackInInventory(new ItemStack(YearEchoItems.PORCELAIN_BOWL.get()));
		}
	}

	private static boolean feedTarget(ServerPlayer player, LivingEntity target, net.minecraft.world.InteractionHand hand, ItemStack stack) {
		if (target instanceof ServerPlayer guest) {
			if (guest.isSpectator()) return false;
			guest.getFoodData().eat(2, 0.6F);
			MealServing.tea(guest);
			return true;
		}
		if (target instanceof Animal animal) return TeaFeeding.offer(animal, player, hand, stack);
		return TeaFeeding.heal(target);
	}

	@SubscribeEvent
	public static void tooltip(net.neoforged.neoforge.event.entity.player.ItemTooltipEvent event) {
		var meal = Meal.of(event.getItemStack().getItem());
		if (meal != null) {
			event.getToolTip().add(net.minecraft.network.chat.Component.translatable(
					"tooltip.yearecho.meal." + meal.name().toLowerCase(java.util.Locale.ROOT)).withStyle(net.minecraft.ChatFormatting.GRAY));
		}
	}
}
