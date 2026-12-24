package top.ctnstudio.yearecho.mixin.entity;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import top.ctnstudio.yearecho.server.physics.BasinContacts;
import top.ctnstudio.yearecho.util.collision.EntityMovementContacts;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerPlayerCollisionValidationMixin {
	@WrapOperation(method = "handleMovePlayer", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/server/level/ServerLevel;noCollision(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Z"))
	private boolean yearEcho$validateOldPlayerBox(
			ServerLevel level,
			Entity mover,
			AABB box,
			Operation<Boolean> original) {
		if (!BasinContacts.hasProps(level)) {
			return original.call(level, mover, box);
		}
		return EntityMovementContacts.isPlayerBoxClear(level, mover, box);
	}

	@Inject(method = "isEntityCollidingWithAnythingNew", at = @At("RETURN"), cancellable = true)
	private void yearEcho$validatePropCollisions(
			LevelReader level,
			Entity moving,
			AABB oldBox,
			double x, double y, double z,
			CallbackInfoReturnable<Boolean> result) {
		ServerPlayer player = ((ServerGamePacketListenerImpl) (Object) this).getPlayer();
		if (moving == player && !result.getReturnValueZ() && BasinContacts.hasProps(player.level())) {
			AABB newBox = player.getBoundingBox().move(x - player.getX(), y - player.getY(), z - player.getZ());
			if (EntityMovementContacts.hasNewPropCollision(player, newBox, oldBox)) {
				result.setReturnValue(true);
			}
		}
	}
}
