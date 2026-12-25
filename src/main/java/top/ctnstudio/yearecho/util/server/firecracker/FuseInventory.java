package top.ctnstudio.yearecho.util.server.firecracker;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import top.ctnstudio.yearecho.common.gameplay.firecracker.fuse.FuseState;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.server.firecracker.FuseExposure;
import top.ctnstudio.yearecho.world.item.firecracker.FirecrackerChainItem;

public class FuseInventory {
	public static boolean has(ItemStack stack) {
		return YearEchoDataComponents.FUSE.has(stack);
	}

	public static @Nullable FuseState read(ItemStack stack) {
		return YearEchoDataComponents.FUSE.get(stack);
	}

	public static void write(ItemStack stack, FuseState fuse) {
		YearEchoDataComponents.FUSE.set(stack, fuse);
	}

	public static void clear(ItemStack stack) {
		YearEchoDataComponents.FUSE.remove(stack);
	}

	public static boolean tickExposure(ServerLevel level, ServerPlayer player, int slot, ItemStack stack) {
		Inventory inventory = player.getInventory();
		InteractionHand hand = slot == inventory.selected ? InteractionHand.MAIN_HAND
				: slot == Inventory.SLOT_OFFHAND ? InteractionHand.OFF_HAND : null;
		if (hand == null || player.isSpectator()) {
			return FuseExposure.clearEnvironmentExposure(stack);
		}

		Vec3 point = FuseExposure.handPoint(player, hand);
		return FuseExposure.tickStack(level, stack, point, new AABB(point, point));
	}

	public static boolean isChainSlot(ServerPlayer player, ItemStack stack) {
		return stack.getItem() instanceof FirecrackerChainItem && stack != player.containerMenu.getCarried();
	}
}
