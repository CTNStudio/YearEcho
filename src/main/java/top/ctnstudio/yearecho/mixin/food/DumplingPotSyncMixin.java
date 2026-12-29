package top.ctnstudio.yearecho.mixin.food;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.ctnstudio.yearecho.common.gameplay.festival.PrivateItems;

/** 陶罐外观只需陶片。仅从追踪包去掉含私密数据的物品，读包时缺项会清空旧物。 */
@Mixin(DecoratedPotBlockEntity.class)
public abstract class DumplingPotSyncMixin {
	@Inject(method = "getUpdateTag", at = @At("RETURN"))
	private void yearecho$hidePrivateContents(CallbackInfoReturnable<CompoundTag> callback) {
		CompoundTag tag = callback.getReturnValue();
		Tag item = tag.get("item");
		if (item != null && PrivateItems.contains(item)) {
			tag.remove("item");
		}
	}
}
