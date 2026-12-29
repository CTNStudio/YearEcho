package top.ctnstudio.yearecho.mixin.entity;

import top.ctnstudio.yearecho.server.firecracker.PyroProgress;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import top.ctnstudio.yearecho.common.firework.ShowRocketFlight;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.ctnstudio.yearecho.api.firework.FireworkProgram;
import top.ctnstudio.yearecho.common.firework.ShowItems;

@Mixin(FireworkRocketEntity.class)
public abstract class ShowRocketMixin {
	@Shadow private int life;
	@Shadow private int lifetime;
	@Shadow private boolean isAttachedToEntity() { throw new AssertionError(); }
	@Unique private FireworkProgram yearEcho$program;
	@Unique private ItemStack yearEcho$programItem;
	@Unique private boolean yearEcho$bloomRecorded;

	@Inject(method = "explode", at = @At("TAIL"))
	private void yearEcho$recordBloom(CallbackInfo callback) {
		FireworkRocketEntity rocket = (FireworkRocketEntity)(Object)this;
		if (!yearEcho$bloomRecorded && rocket.level() instanceof ServerLevel level) {
			yearEcho$bloomRecorded = true;
			var owner = rocket.getOwner();
			PyroProgress.bloom(level, rocket, owner == null ? null : owner.getUUID());
		}
	}

	@Inject(method = "tick", at = @At("HEAD"))
	private void yearEcho$flight(CallbackInfo callback) {
		FireworkRocketEntity rocket = (FireworkRocketEntity)(Object)this;
		ItemStack item = rocket.getItem();
		if (item != yearEcho$programItem) {
			yearEcho$programItem = item;
			yearEcho$program = FireworkProgram.decode(ShowItems.data(item));
		}
		boolean attached = isAttachedToEntity();
		ShowRocketFlight.begin(rocket, yearEcho$program, life, attached);
		if (yearEcho$program == null || attached) return;

		lifetime = ShowRocketFlight.advance(rocket, yearEcho$program, life, lifetime);
	}

	@WrapWithCondition(method = {"onHitBlock", "onHitEntity"}, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/projectile/FireworkRocketEntity;explode(Lnet/minecraft/server/level/ServerLevel;)V"))
	private boolean yearEcho$trigger(FireworkRocketEntity rocket, ServerLevel level) {
		return yearEcho$program == null || isAttachedToEntity()
				|| yearEcho$program.shot(0).trigger() == FireworkProgram.Trigger.IMPACT;
	}

	// 附着者与周围实体分别计算伤害，在两个原版受击入口各缩放一次。
	@ModifyArg(method = "dealExplosionDamage", index = 2, require = 2, allow = 2, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;hurtServer(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
	private float yearEcho$scaleDamage(float damage) {
		var stack = ((FireworkRocketEntity) (Object) this).getItem();
		if (stack.is(YearEchoItems.SKY_MONKEY.get())) return damage * 0.25F;
		int cue = ShowItems.soundCue(stack);
		return cue >= 13 && cue <= 18 ? damage * 0.5F : damage;
	}
}
