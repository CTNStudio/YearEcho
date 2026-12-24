package top.ctnstudio.yearecho.network.clientbound;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public record RocketChairBloomPayload(Vec3 position, boolean large, ItemStack star) {}
