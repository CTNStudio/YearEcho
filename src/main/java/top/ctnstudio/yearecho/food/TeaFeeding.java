package top.ctnstudio.yearecho.food;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class TeaFeeding {
	private TeaFeeding() {}

	// 交给动物原有的交互处理驯服概率、年龄和繁殖冷却。
	static boolean offer(Animal animal, ServerPlayer player, InteractionHand hand, ItemStack tea) {
		ItemStack substitute = food(animal);
		if (substitute.isEmpty()) return heal(animal);
		player.setItemInHand(hand, substitute);
		try {
			animal.interact(player, hand, net.minecraft.world.phys.Vec3.ZERO);
			return substitute.isEmpty();
		} finally {
			player.setItemInHand(hand, tea);
		}
	}

	static boolean heal(LivingEntity target) {
		if (!(target instanceof Mob) || target.getHealth() >= target.getMaxHealth()) return false;
		if (!target.getType().getCategory().isFriendly() && !(target instanceof NeutralMob)) return false;
		float before = target.getHealth();
		target.heal(2);
		return target.getHealth() > before;
	}

	private static ItemStack food(Animal animal) {
		if (animal instanceof Wolf wolf && !wolf.isTame()) return new ItemStack(Items.BONE);
		if (animal instanceof Parrot) return new ItemStack(Items.WHEAT_SEEDS);
		if (animal instanceof AbstractHorse horse) {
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
