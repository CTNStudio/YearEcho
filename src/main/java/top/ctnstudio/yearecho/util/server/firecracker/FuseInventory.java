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
		return stack.has(YearEchoDataComponents.FUSE.get());
	}

	public static @Nullable FuseState read(ItemStack stack) {
		return stack.get(YearEchoDataComponents.FUSE.get());
	}

	public static void write(ItemStack stack, FuseState fuse) {
		stack.set(YearEchoDataComponents.FUSE.get(), fuse);
	}

	public static void clear(ItemStack stack) {
		stack.remove(YearEchoDataComponents.FUSE.get());
	}

	public static boolean tickExposure(ServerLevel level, ServerPlayer player, int slot, ItemStack stack) {
		Inventory inventory = player.getInventory();
		InteractionHand hand = slot == inventory.getSelectedSlot() ? InteractionHand.MAIN_HAND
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
