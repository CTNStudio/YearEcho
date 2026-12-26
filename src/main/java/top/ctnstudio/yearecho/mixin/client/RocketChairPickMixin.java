package top.ctnstudio.yearecho.mixin.client;

import org.spongepowered.asm.mixin.injection.Redirect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import top.ctnstudio.yearecho.client.firework.RocketChairClient;
import top.ctnstudio.yearecho.util.collision.BasinRayBounds;
import top.ctnstudio.yearecho.world.entity.firework.RocketChairEntity;

@Mixin(GameRenderer.class)
public abstract class RocketChairPickMixin {
	@Unique
	private static RocketChairEntity yearEcho$chair(Entity entity) {
		var client = Minecraft.getInstance();
		return entity == client.player && client.options.getCameraType().isFirstPerson()
				&& entity.getVehicle() instanceof RocketChairEntity chair ? chair : null;
	}

	@Unique
	private static Vec3 yearEcho$direction(RocketChairEntity chair, float partial) {
		var rotation = RocketChairClient.cockpitRotation(Minecraft.getInstance().player, chair, partial);
		return new Vec3(rotation.transform(new Vector3f(0, 0, -1)));
	}

	@Redirect(method = "pick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/Entity;pick(DFZ)Lnet/minecraft/world/phys/HitResult;"))
	private HitResult yearEcho$block(Entity entity, double range, float partial, boolean fluids) {
		var chair = yearEcho$chair(entity);
		if (chair == null) {
			return entity.pick(range, partial, fluids);
		}
		var eye = chair.eyeAnchor(partial);
		var end = eye.add(yearEcho$direction(chair, partial).scale(range));
		return entity.level().clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE,
				fluids ? ClipContext.Fluid.ANY : ClipContext.Fluid.NONE, entity));
	}

	@Redirect(method = "pick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/Entity;getEyePosition(F)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 yearEcho$eye(Entity entity, float partial) {
		var chair = yearEcho$chair(entity);
		return chair == null ? entity.getEyePosition(partial) : chair.eyeAnchor(partial);
	}

	@Redirect(method = "pick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/Entity;getViewVector(F)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 yearEcho$look(Entity entity, float originalPartial, float partial) {
		var chair = yearEcho$chair(entity);
		return chair == null ? entity.getViewVector(originalPartial) : yearEcho$direction(chair, partial);
	}

	@Redirect(method = "pick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/Entity;getBoundingBox()Lnet/minecraft/world/phys/AABB;"))
	private AABB yearEcho$pickBounds(Entity entity, float partial) {
		var chair = yearEcho$chair(entity);
		var bounds = entity.getBoundingBox();
		if (chair != null) {
			var eye = chair.eyeAnchor(partial);
			bounds = bounds.minmax(new AABB(eye, eye));
		}
		return BasinRayBounds.pickBounds(Minecraft.getInstance().player, bounds);
	}
}
