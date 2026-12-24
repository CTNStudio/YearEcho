package top.ctnstudio.yearecho.mixin.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.ctnstudio.yearecho.server.physics.EntityMotion;
import top.ctnstudio.yearecho.events.FirecrackerWorldEvents;

import java.util.function.Consumer;

@Mixin(Level.class)
public abstract class EntityTickMixin {
	@Inject(method = "guardEntityTick", at = @At("HEAD"))
	private void yearEcho$before(Consumer<Entity> tick, Entity entity, CallbackInfo callback) {
		if (entity.level() instanceof ServerLevel server) { EntityMotion.beforeEntityTick(server, entity); }
	}

	@Inject(method = "guardEntityTick", at = @At(value = "INVOKE",
			target = "Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V", shift = At.Shift.AFTER, remap = false))
	private void yearEcho$after(Consumer<Entity> tick, Entity entity, CallbackInfo callback) {
		if (entity.level() instanceof ServerLevel) {
			FirecrackerWorldEvents.itemTicked(entity);
		}
	}
}
