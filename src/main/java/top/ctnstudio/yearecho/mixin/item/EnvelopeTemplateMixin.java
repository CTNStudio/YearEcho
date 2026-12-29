package top.ctnstudio.yearecho.mixin.item;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import top.ctnstudio.yearecho.world.item.festival.EnvelopeMigration;

@Mixin(ItemStackTemplate.class)
public abstract class EnvelopeTemplateMixin {
	// 容器内模板可以直接发送，不能等模板创建实物后再迁移。
	@ModifyVariable(method = "<init>(Lnet/minecraft/core/Holder;ILnet/minecraft/core/component/DataComponentPatch;)V",
			at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private static DataComponentPatch yearEcho$migrateItemStackTemplate(DataComponentPatch patch, Holder<Item> item) {
		return EnvelopeMigration.migrate(item, patch);
	}
}
