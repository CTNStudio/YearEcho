package top.ctnstudio.yearecho.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ctnstudio.yearecho.client.decoration.SparklerModel;

/** 保留原版掉落物浮动、旋转、阴影与名称，仅替换单根仙女棒的模型提交。 */
@Mixin(ItemEntityRenderer.class)
public abstract class SparklerDropMixin {
	@WrapOperation(method = "render(Lnet/minecraft/world/entity/item/ItemEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/ItemEntityRenderer;renderMultipleFromCount(Lnet/minecraft/client/renderer/entity/ItemRenderer;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/item/ItemStack;Lnet/minecraft/client/resources/model/BakedModel;ZLnet/minecraft/util/RandomSource;)V"))
	private void yearecho$drawSparkler(ItemRenderer renderer, PoseStack poses, MultiBufferSource buffers, int light,
			ItemStack stack, BakedModel model, boolean gui3d, RandomSource random, Operation<Void> original, ItemEntity drop) {
		if (!SparklerModel.drawDrop(drop, poses, buffers, light)) {
			original.call(renderer, poses, buffers, light, stack, model, gui3d, random);
		}
	}
}
