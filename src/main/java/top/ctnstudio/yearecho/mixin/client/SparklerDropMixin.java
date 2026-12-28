package top.ctnstudio.yearecho.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.ctnstudio.yearecho.client.decoration.SparklerModel;
import top.ctnstudio.yearecho.world.item.firecracker.SparklerItem;

@Mixin(ItemEntityRenderer.class)
public abstract class SparklerDropMixin extends EntityRenderer<ItemEntity> {
	protected SparklerDropMixin(EntityRendererProvider.Context context) {
		super(context);
	}

	@Inject(method = "render(Lnet/minecraft/world/entity/item/ItemEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
			at = @At("HEAD"), cancellable = true)
	private void yearEcho$renderRod(ItemEntity drop, float yaw, float partial, PoseStack poses,
			MultiBufferSource buffers, int light, CallbackInfo callback) {
		var stack = drop.getItem();
		if (!(stack.getItem() instanceof SparklerItem)) return;
		if (!SparklerItem.isLit(stack) && !YearEchoDataComponents.SPARKLER_REMAINING.has(stack)) return;

		SparklerModel.drawDrop(drop, partial, poses, buffers, light);
		super.render(drop, yaw, partial, poses, buffers, light);
		callback.cancel();
	}
}
