package top.ctnstudio.yearecho.mixin.client;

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
		FirecrackerEffects.rocketBurst(level, rocket.position());
		var program = FireworkProgram.decode(ShowItems.data(rocket.getItem()));
		if (program == null || program.shot(0).usesVanillaBloom()) {
			original.call(level, x, y, z, vx, vy, vz, fireworks);
			return;
		}
		BloomEffects.start(rocket, rocket.getItem(), program.shot(0));
	}
}
