package top.ctnstudio.yearecho.mixin.container;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ctnstudio.yearecho.server.firecracker.PyroProgress;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.VanillaInventoryCodeHooks;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = VanillaInventoryCodeHooks.class, remap = false)
public abstract class HopperHandlerMixin {
	@Redirect(method = "insertStack", at = @At(value = "INVOKE",
			target = "Lnet/minecraftforge/items/IItemHandler;insertItem(ILnet/minecraft/world/item/ItemStack;Z)Lnet/minecraft/world/item/ItemStack;"))
	private static ItemStack yearEcho$trackInsert(IItemHandler handler, int slot, ItemStack stack, boolean simulate,
			BlockEntity source, Object destination, IItemHandler inventory, ItemStack input, int index) {
		ItemStack remainder = handler.insertItem(slot, stack, simulate);
		if (!simulate && source instanceof HopperBlockEntity && source.getLevel() instanceof ServerLevel level
				&& remainder.getCount() < stack.getCount()) {
			PyroProgress.containerRoute(level, stack.copyWithCount(stack.getCount() - remainder.getCount()));
		}
		return remainder;
	}
}
