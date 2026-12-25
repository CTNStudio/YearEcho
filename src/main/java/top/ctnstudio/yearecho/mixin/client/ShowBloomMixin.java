package top.ctnstudio.yearecho.mixin.client;

import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import net.minecraft.world.level.Level;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.ctnstudio.yearecho.api.firework.FireworkProgram;
import top.ctnstudio.yearecho.client.effect.firecracker.FirecrackerEffects;
import top.ctnstudio.yearecho.client.firework.BloomEffects;
import top.ctnstudio.yearecho.common.firework.ShowItems;

@Mixin(FireworkRocketEntity.class)
public abstract class ShowBloomMixin {
	@Inject(method = "handleEntityEvent", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/projectile/FireworkRocketEntity;hasExplosion()Z"))
	private void yearEcho$burst(byte event, CallbackInfo callback) {
		FireworkRocketEntity rocket = (FireworkRocketEntity) (Object) this;
		if (!YearEchoDataComponents.TUBE_LAUNCH.has(rocket.getItem()) && FireworkProgram.decode(ShowItems.data(rocket.getItem())) == null) {
			FirecrackerEffects.rocketBurst(rocket.level(), rocket.position());
		}
	}

	@Redirect(method = "handleEntityEvent", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/Level;createFireworks(DDDDDDLnet/minecraft/nbt/CompoundTag;)V"))
	private void yearEcho$bloom(Level level, double x, double y, double z, double vx, double vy, double vz,
			CompoundTag fireworks) {
		FireworkRocketEntity rocket = (FireworkRocketEntity) (Object) this;
		var stack = rocket.getItem();
		if (YearEchoDataComponents.TUBE_LAUNCH.has(stack) || FireworkProgram.decode(ShowItems.data(stack)) != null) {
			BloomEffects.physical(rocket, stack);
			return;
		}
		level.createFireworks(x, y, z, vx, vy, vz, fireworks);
	}
}
