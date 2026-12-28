package top.ctnstudio.yearecho.world.item.festival;

import net.minecraft.network.chat.Component;
import top.ctnstudio.yearecho.food.Meal;
import top.ctnstudio.yearecho.food.MealEffects;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import top.ctnstudio.yearecho.common.gameplay.festival.FestivalProgress;
import top.ctnstudio.yearecho.registry.YearEchoItems;

public class ReunionFoodItem extends FestivalFoodItem {
	public ReunionFoodItem(Properties properties, @Nullable Item container) {
		super(container, properties);
	}

	@Override
	public UseAnim getUseAnimation(ItemStack stack) {
		return this == YearEchoItems.GINGER_COLA.get() ? UseAnim.DRINK : super.getUseAnimation(stack);
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
		int before = user instanceof Player eater ? eater.getFoodData().getFoodLevel() : 0;
		ItemStack remaining = super.finishUsingItem(stack, level, user);
		if (user instanceof ServerPlayer player) {
			MealEffects.consume(player, Meal.of(this), before);
			if (this == YearEchoItems.DUMPLING.get()) {
				giveFortune(player);
				FestivalProgress.trigger(player, "dumpling_luck");
			} else {
				if (this == YearEchoItems.TANGYUAN.get() || this == YearEchoItems.YUANXIAO.get()) {
					FestivalProgress.trigger(player, "eat_yuanxiao");
				}
			}
		}
		return remaining;
	}

	private static void giveFortune(ServerPlayer player) {
		Item prize;
		MobEffectInstance blessing;
		switch (player.getRandom().nextInt(3)) {
			case 0 -> {
				prize = YearEchoItems.COPPER_COIN.get();
				blessing = new MobEffectInstance(MobEffects.LUCK, 1200);
			}
			case 1 -> {
				prize = YearEchoItems.CANDY.get();
				blessing = new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600);
			}
			default -> {
				prize = YearEchoItems.RED_DATE.get();
				blessing = new MobEffectInstance(MobEffects.REGENERATION, 200);
			}
		}
		player.addEffect(blessing);
		player.displayClientMessage(Component.translatable("message.yearecho.dumpling.fortune",
				prize.getDefaultInstance().getHoverName(), Component.translatable(blessing.getDescriptionId())), true);
	}

	@Override
	public int getUseDuration(ItemStack stack) {
		return this == YearEchoItems.DUMPLING.get() || this == YearEchoItems.STICKY_BEAN_BUN.get()
				? MealEffects.FAST : super.getUseDuration(stack);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		if (this != YearEchoItems.STICKY_BEAN_BUN.get()) return super.use(level, player, hand);
		if (player instanceof ServerPlayer diner) {
			MealEffects.startBun(diner, player.getItemInHand(hand));
		}
		return InteractionResultHolder.success(player.getItemInHand(hand));
	}
}
