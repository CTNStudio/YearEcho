package top.ctnstudio.yearecho.food;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class TeaFeeding {
	private TeaFeeding() {}

	// Delegate to the animal so anger, age, taming rolls and event vetoes still apply.
	static boolean offer(Animal animal, ServerPlayer player, InteractionHand hand, ItemStack tea) {
		ItemStack substitute = food(animal);
		if (substitute.isEmpty()) return false;
		player.setItemInHand(hand, substitute);
		try {
			animal.interact(player, hand);
			return substitute.isEmpty();
		} finally {
			player.setItemInHand(hand, tea);
		}
	}

	private static ItemStack food(Animal animal) {
		if (animal instanceof Wolf wolf && !wolf.isTame()) return new ItemStack(Items.BONE);
		if (animal instanceof Parrot) return new ItemStack(Items.WHEAT_SEEDS);
		if (animal instanceof AbstractHorse horse) {
			// 原版小麦仍会扣除，万花茶仅在驯服、成长或治疗能受益时替代。
			if (!horse.isTamed() && !horse.isBaby() && horse.getHealth() >= horse.getMaxHealth()
					&& horse.getTemper() >= horse.getMaxTemper()) return ItemStack.EMPTY;
			return new ItemStack(horse.isTamed() ? Items.GOLDEN_CARROT : Items.WHEAT);
		}
		for (var item : BuiltInRegistries.ITEM) {
			ItemStack sample = item.getDefaultInstance();
			if (!sample.isEmpty() && animal.isFood(sample)) return sample;
		}
		return ItemStack.EMPTY;
	}
}
