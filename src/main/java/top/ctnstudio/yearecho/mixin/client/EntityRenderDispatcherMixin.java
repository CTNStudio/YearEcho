package top.ctnstudio.yearecho.mixin.client;

import top.ctnstudio.yearecho.client.render.ContactBoxRenderer;
import net.minecraft.client.renderer.debug.EntityHitboxDebugRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityHitboxDebugRenderer.class)
public abstract class EntityRenderDispatcherMixin {
	@Inject(method = "showHitboxes", at = @At("TAIL"))
	private void yearEcho$renderOrientedBox(Entity entity, float partialTick, boolean server, CallbackInfo ci) {
		if (!server) {
			ContactBoxRenderer.render(entity, partialTick);
		}
	}
}
