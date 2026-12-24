package top.ctnstudio.yearecho.mixin.client;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.ctnstudio.yearecho.events.client.FirecrackerClientEvents;

import java.util.function.Consumer;

@Mixin(Level.class)
public abstract class ClientEntityTickMixin {
	@Inject(method = "guardEntityTick", at = @At(value = "INVOKE",
			target = "Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V", shift = At.Shift.AFTER, remap = false))
	private void yearEcho$afterClientTick(Consumer<Entity> tick, Entity entity, CallbackInfo callback) {
		if (entity.level().isClientSide) { FirecrackerClientEvents.entityTick(entity); }
	}
}
