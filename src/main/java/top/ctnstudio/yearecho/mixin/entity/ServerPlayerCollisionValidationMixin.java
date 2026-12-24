package top.ctnstudio.yearecho.mixin.entity;

import com.google.common.collect.Iterables;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.ctnstudio.yearecho.server.physics.BasinContacts;
import top.ctnstudio.yearecho.util.collision.EntityMovementContacts;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerPlayerCollisionValidationMixin {
	@Redirect(method = "handleMovePlayer", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/server/level/ServerLevel;noCollision(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Z"))
	private boolean yearEcho$validateOldPlayerBox(
			ServerLevel level,
			Entity mover,
			AABB box) {
		if (!BasinContacts.hasProps(level)) {
			return level.noCollision(mover, box);
		}
		return EntityMovementContacts.isPlayerBoxClear(level, mover, box);
	}

	@Redirect(method = "isPlayerCollidingWithAnythingNew", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/LevelReader;getCollisions(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/lang/Iterable;"))
	private Iterable<VoxelShape> yearEcho$ordinaryCollisions(
			LevelReader level,
			Entity mover,
			AABB box) {
		if (!BasinContacts.hasProps(mover.level())) {
			return level.getCollisions(mover, box);
		}
		return Iterables.concat(EntityMovementContacts.ordinaryShapes(mover.level(), mover, box),
				level.getBlockCollisions(mover, box));
	}

	@Inject(method = "isPlayerCollidingWithAnythingNew", at = @At("RETURN"), cancellable = true)
	private void yearEcho$validatePropCollisions(
			LevelReader level,
			AABB oldBox,
			double x, double y, double z,
			CallbackInfoReturnable<Boolean> result) {
		ServerPlayer player = ((ServerGamePacketListenerImpl) (Object) this).getPlayer();
		if (!result.getReturnValueZ() && BasinContacts.hasProps(player.level())) {
			AABB newBox = player.getBoundingBox().move(x - player.getX(), y - player.getY(), z - player.getZ());
			if (EntityMovementContacts.hasNewPropCollision(player, newBox, oldBox)) {
				result.setReturnValue(true);
			}
		}
	}
}
