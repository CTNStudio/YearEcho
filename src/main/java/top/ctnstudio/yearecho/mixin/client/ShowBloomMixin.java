package top.ctnstudio.yearecho.mixin.client;

import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import net.minecraft.world.level.Level;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.item.component.FireworkExplosion;

import java.util.List;
import top.ctnstudio.yearecho.api.firework.FireworkProgram;
import top.ctnstudio.yearecho.client.effect.firecracker.FirecrackerEffects;
import top.ctnstudio.yearecho.client.firework.BloomEffects;
import top.ctnstudio.yearecho.common.firework.ShowItems;

@Mixin(FireworkRocketEntity.class)
public abstract class ShowBloomMixin {
	@WrapOperation(method = "handleEntityEvent", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/Level;createFireworks(DDDDDDLjava/util/List;)V"))
	private void yearEcho$bloom(Level level, double x, double y, double z, double vx, double vy, double vz,
			List<FireworkExplosion> fireworks, Operation<Void> original) {
		FireworkRocketEntity rocket = (FireworkRocketEntity) (Object) this;
		var stack = rocket.getItem();
		if (stack.has(YearEchoDataComponents.TUBE_LAUNCH.get()) || FireworkProgram.decode(ShowItems.data(stack)) != null) {
			BloomEffects.physical(rocket, stack);
			return;
		}
		FirecrackerEffects.rocketBurst(level, rocket.position());
		original.call(level, x, y, z, vx, vy, vz, fireworks);
	}
}
