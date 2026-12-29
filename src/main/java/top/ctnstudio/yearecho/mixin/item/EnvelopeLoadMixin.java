package top.ctnstudio.yearecho.mixin.item;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import top.ctnstudio.yearecho.world.item.festival.EnvelopeMigration;

@Mixin(ItemStack.class)
public abstract class EnvelopeLoadMixin {
	// 26 版不再回调 Item.verifyComponentsAfterLoad，必须在首次同步前迁移旧红包。
	@ModifyVariable(method = "<init>(Lnet/minecraft/core/Holder;ILnet/minecraft/core/component/DataComponentPatch;)V",
			at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private static DataComponentPatch yearEcho$migrateItemStack(DataComponentPatch patch, Holder<Item> item) {
		return EnvelopeMigration.migrate(item, patch);
	}
}
