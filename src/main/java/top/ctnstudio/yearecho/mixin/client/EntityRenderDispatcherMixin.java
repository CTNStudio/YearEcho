package top.ctnstudio.yearecho.mixin.client;

import top.ctnstudio.yearecho.client.render.ContactBoxRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {
	@Inject(method = "renderHitbox", at = @At("TAIL"))
	private static void yearEcho$renderOrientedBox(
			PoseStack poseStack, VertexConsumer buffer, Entity entity,
			float partialTick, CallbackInfo ci) {
		ContactBoxRenderer.render(poseStack, buffer, entity, partialTick);
	}
}
