package top.ctnstudio.yearecho.world.entity.projectile.firecracker;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

public interface BowProjectile {
	void setOwner(Entity owner);

	void setItem(ItemStack stack);

	void shootFromRotation(Entity shooter, float pitch, float yaw, float roll, float speed, float inaccuracy);
}
