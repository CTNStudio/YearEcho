package top.ctnstudio.yearecho.food;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.ctnstudio.yearecho.registry.YearEchoItems;

public final class MealEffects {
	private static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> VEGETABLES = net.minecraft.tags.ItemTags.create(new net.minecraft.resources.ResourceLocation("forge", "vegetables"));
	public static final int FAST = 16;
	static final int TIME = 600;
	static final int SHARE_RADIUS = 8;
	static final int TEA_STEP = 100;
	static final int DELAY = 60;
	static final int EXTRA_HEALTH = 6;
	private static final Map<ServerPlayer, Bite> BITES = new WeakHashMap<>();
	private static final Set<ServerPlayer> EXTRA = Collections.newSetFromMap(new WeakHashMap<>());

	private MealEffects() {}

	public static void consume(ServerPlayer player, Meal meal, int before) {
		if (meal == null || !player.isAlive()) return;
		var food = player.getFoodData();
		switch (meal) {
			case SPRING_ROLL -> grant(player, MealBuff.SPRING.get(), TIME);
			case RICE_CAKE -> player.heal(4);
			case DUMPLING -> {
				if (grant(player, MealBuff.WARM.get(), TIME)) {
					player.removeEffect(MobEffects.WEAKNESS);
					player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
				}
			}
			case TANGYUAN -> stack(player, MealBuff.FORTUNE.get(), 8);
			case PULUO -> {
				for (var effect : List.copyOf(player.getActiveEffects())) {
					if (effect.getEffect().isBeneficial()) {
						player.removeEffect(effect.getEffect());
					}
				}
				grant(player, MealBuff.WINDOW.get(), TIME);
			}
			case PITIER_MANGDA -> {
				if (player.hasEffect(MealBuff.WINDOW.get())) {
					grant(player, MealBuff.BAN.get(), TIME);
				}
			}
			case GEXI -> grant(player, MealBuff.WOOL.get(), TIME);
			case LANMAN -> stack(player, MealBuff.PIERCE.get(), 2);
			case QUQU_ER -> {
				if (!player.hasEffect(MealBuff.HEART.get()) && !player.hasEffect(MealBuff.DELAY.get())) {
					grant(player, MealBuff.DELAY.get(), DELAY);
				}
			}
			case YOUXIANG -> grant(player, MobEffects.REGENERATION, TIME);
			case SANZI -> {
				for (Player guest : player.level().players()) {
					if (guest != player && guest.isAlive() && !guest.isSpectator()
							&& guest.distanceToSqr(player) <= SHARE_RADIUS * SHARE_RADIUS) {
								guest.getFoodData().eat(2, 0);
							}
				}
			}
			case BABAO_TEA -> grant(player, MealBuff.TEA.get(), 3 * TEA_STEP + 1);
			case XUEGUAN_SOUP -> grant(player, MealBuff.BLOOD.get(), TIME);
			case CHILI_BONE -> grant(player, MealBuff.CHILI.get(), TIME);
			case GUIFENG_SOUP -> grant(player, MealBuff.GOLD.get(), -1);
			case MIANCAI_BA -> grant(player, MealBuff.SLOW.get(), TIME);
			case CHONG_TEA -> {
				food.setFoodLevel(0);
				food.setSaturation(0);
				grant(player, MealBuff.FASTING.get(), TIME);
			}
			case MASHED_FISH -> grant(player, MealBuff.FISH.get(), -1);
			case SOUR_FISH -> grant(player, MealBuff.TIDE.get(), TIME);
			case MAN_MEAT -> {
				if (before > 0) {
					grant(player, MealBuff.POWER.get(), TIME);
				}
			}
			case AIJIGE_BO -> extra(player);
			default -> { }
		}
	}

	static boolean grant(LivingEntity player, MobEffect type, int ticks) {
		return player.addEffect(new MobEffectInstance(type, ticks, 0, false, false, true));
	}

	static int layers(LivingEntity player, MobEffect type) {
		var current = player.getEffect(type);
		return current == null ? 0 : current.getAmplifier() + 1;
	}

	private static void stack(ServerPlayer player, MobEffect type, int maximum) {
		int amp = Math.min(maximum - 1, layers(player, type));
		player.addEffect(new MobEffectInstance(type, TIME, amp, false, false, true));
	}

	private record Bite(ItemStack stack, int end) {}

	public static void startBun(ServerPlayer player, ItemStack stack) {
		if (!player.isSpectator()) {
			BITES.putIfAbsent(player, new Bite(stack, player.tickCount + (player.hasEffect(MealBuff.CHILI.get()) ? FAST / 2 : FAST)));
		}
	}

	static void tickBun(ServerPlayer player) {
		Bite bite = BITES.get(player);
		if (bite == null || player.tickCount < bite.end()) return;
		BITES.remove(player);
		if (!player.isAlive() || player.isSpectator() || !bite.stack().is(YearEchoItems.STICKY_BEAN_BUN.get())) return;
		if (player.containerMenu.getCarried() == bite.stack()) {
			var one = player.getAbilities().instabuild ? bite.stack().copyWithCount(1) : bite.stack().split(1);
			one.finishUsingItem(player.level(), player);
			player.containerMenu.broadcastChanges();
			return;
		}
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			if (player.getInventory().getItem(i) == bite.stack()) {
				finish(player, i);
				break;
			}
		}
	}

	private static void extra(ServerPlayer player) {
		if (!EXTRA.add(player)) return;
		try {
			List<Integer> slots = new ArrayList<>();
			for (int i = 0; i < 36; i++) {
				ItemStack stack = player.getInventory().getItem(i);
				if (!stack.isEmpty() && stack.isEdible() && !stack.is(YearEchoItems.AIJIGE_BO.get())) {
					slots.add(i);
				}
			}
			if (!slots.isEmpty()) {
				finish(player, slots.get(player.getRandom().nextInt(slots.size())));
			}
		} finally {
			EXTRA.remove(player);
		}
	}

	private static void finish(ServerPlayer player, int slot) {
		var inventory = player.getInventory();
		var stack = inventory.getItem(slot);
		if (stack.isEmpty()) return;
		boolean creative = player.getAbilities().instabuild;
		ItemStack one = creative ? stack.copyWithCount(1) : inventory.removeItem(slot, 1);
		ItemStack rest = one.finishUsingItem(player.level(), player);
		if (!creative && !rest.isEmpty() && !inventory.add(rest)) {
			player.drop(rest, false);
		}
		inventory.setChanged();
	}

	/** 原版营养结算后，蔬菜只兑现一次咬春。 */
	public static void afterFood(ServerPlayer player, ItemStack stack) {
		if (!player.hasEffect(MealBuff.SPRING.get())
				|| stack.is(YearEchoItems.SPRING_ROLL.get())) return;
		if (stack.is(VEGETABLES)
				|| stack.is(net.minecraft.world.item.Items.CARROT) || stack.is(net.minecraft.world.item.Items.POTATO) || stack.is(net.minecraft.world.item.Items.BEETROOT)
				|| stack.is(net.minecraft.world.item.Items.BAKED_POTATO) || stack.is(YearEchoItems.LABA_GARLIC.get())) {
			if (player.removeEffect(MealBuff.SPRING.get())) {
				player.getFoodData().eat(2, 0);
			}
		}
	}
}
