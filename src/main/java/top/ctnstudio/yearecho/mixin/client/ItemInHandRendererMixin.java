package top.ctnstudio.yearecho.mixin.client;

import top.ctnstudio.yearecho.client.decoration.FirstPersonParticleManager;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import top.ctnstudio.yearecho.world.item.firecracker.FirecrackerItem;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.ctnstudio.yearecho.client.decoration.SparklerHand;

@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
	@Inject(method = "renderItem", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
	private void yearEcho$fuse(LivingEntity actor, ItemStack stack, ItemDisplayContext display,
	                           PoseStack poses, SubmitNodeCollector buffers, int light, CallbackInfo callback,
							@Local ItemStackRenderState model) {
		if (display.firstPerson() && actor instanceof LocalPlayer player && !stack.isEmpty()
				&& stack.has(YearEchoDataComponents.FUSE.get()) && FirecrackerItem.isThrowable(stack)) {
			SparklerHand.renderFuse(player, stack, model, display.leftHand(), poses);
		}
	}

	@Inject(method = "renderHandsWithItems", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher;renderAllFeatures()V"))
	private void yearEcho$handParticles(float partial, PoseStack poses, SubmitNodeCollector buffers,
			LocalPlayer player, int light, CallbackInfo callback) {
		FirstPersonParticleManager.renderHandParticles(buffers, partial);
	}
}
