package top.ctnstudio.yearecho.client.effect.firecracker;

import top.ctnstudio.yearecho.common.firework.CrackerProgram;
import org.mesdag.particlestorm.particle.ParticleEmitter;
import org.mesdag.particlestorm.particle.MolangParticleEngine;
import net.minecraft.resources.ResourceLocation;
import top.ctnstudio.yearecho.registry.YearEchoSounds;
import top.ctnstudio.yearecho.client.effect.FuseSound;
import top.ctnstudio.yearecho.client.effect.firework.FireworkEffects;
import top.ctnstudio.yearecho.client.effect.IgnitionSparks;
import net.minecraft.core.BlockPos;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import top.ctnstudio.yearecho.client.effect.FestivalParticles;
import top.ctnstudio.yearecho.world.item.firecracker.FirecrackerChainItem;
import top.ctnstudio.yearecho.client.decoration.SparklerModel;
import top.ctnstudio.yearecho.client.effect.SparklerSparks;
import top.ctnstudio.yearecho.world.item.firecracker.SparklerItem;
import top.ctnstudio.yearecho.common.resource.ModParticleEffects;
import top.ctnstudio.yearecho.network.clientbound.FirecrackerBurstPayload.Style;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
public class FirecrackerEffects {

	public static void burst(Level level, Vec3 pos) {
		burst(level, pos, Style.STANDARD);
	}

	public static void burst(Level level, Vec3 pos, Style style) {
		burst(level, pos, style, 0);
	}

	public static void burst(Level level, Vec3 pos, Style style, int appearance) {
		if (!level.isClientSide()) {
			return;
		}
		Style resolved = style == null ? Style.STANDARD : style;
		if (resolved.isPriming()) {
			var fragments = resolved == Style.PRIME ? ModParticleEffects.FIRECRACKER_SNAP_FRAGMENTS : ModParticleEffects.FIRECRACKER_BURST;
			FestivalParticles.emit(level, pos, fragments);
			return;
		}
		emitDebris(level, pos, resolved, appearance);
		switch (resolved) {
			case MATCH -> burstMatch(level, pos);
			case SNAP -> burstSnap(level, pos);
			case STRING_POP, STRING_FINALE, CHAIN_POP, CHAIN_FINALE -> burstString(level, pos, resolved);
			case TUBE_LAUNCH ->
					FestivalParticles.emit(level, pos, ModParticleEffects.FIREWORK_LAUNCH_SPARK);
			case LAUNCH -> FireworkEffects.launchSmoke(level, pos);
			case STANDARD, WATER, INSTANT, LARGE, FIREWORK -> {
				boolean large = resolved == Style.LARGE;
				boolean water = level.getFluidState(BlockPos.containing(pos)).is(FluidTags.WATER);
				playBurstSound(level, pos, resolved, large, water);
				if (water) {
					burstWater(level, pos, large);
				} else {
					burstStandard(level, pos, resolved == Style.INSTANT, large);
				}
			}
		}
	}

	private static void emitDebris(Level level, Vec3 pos, Style resolved, int appearance) {
		if (resolved != Style.LAUNCH && resolved != Style.TUBE_LAUNCH) {
			int scraps = switch (resolved) {
				case STANDARD, WATER, INSTANT, LARGE, FIREWORK -> 20;
				case MATCH -> 6;
				case STRING_POP, CHAIN_POP -> 10;
				case STRING_FINALE, CHAIN_FINALE -> 24;
				default -> 0;
			};
			int tint = CrackerProgram.paper(appearance);
			PaperDebris.burst(level, pos, tint >= 0 && scraps == 0 ? 6 : scraps, resolved.blast(), tint);
			enhance(level, pos, appearance);
		}
	}

	private static void playBurstSound(Level level, Vec3 pos, Style resolved, boolean large, boolean water) {
		if (resolved == Style.FIREWORK) {
			level.playLocalSound(pos.x, pos.y, pos.z, YearEchoSounds.FIREWORK_BURST.get(),
					SoundSource.AMBIENT, 1.0F, water ? 0.8F : 1, true);
		} else {
			var sound = large ? YearEchoSounds.FIRECRACKER_LARGE_BLAST : YearEchoSounds.FIRECRACKER_POP;
			float pitch = water ? 0.9F : 1.0F;
			level.playLocalSound(pos.x, pos.y, pos.z, sound.get(), SoundSource.BLOCKS,
					1.0F, pitch, false);
		}
	}

	public static void rocketBurst(Level level, Vec3 pos) {
		flash(level, pos);
		PaperDebris.rocketBurst(level, pos);
	}

	private static void emit(Level level, Vec3 pos, ResourceLocation effect, boolean large) {
		ParticleEmitter emitter = new ParticleEmitter(level, pos, effect);
		if (large) {
			emitter.getVars().setValue("variable.yearecho_large", instance -> 1.0F);
		}
		MolangParticleEngine.INSTANCE.addEmitter(emitter);
	}

	private static void burstStandard(Level level, Vec3 pos, boolean instant, boolean large) {
		emit(level, pos.add(0, 0.08, 0), ModParticleEffects.COMMON_FLASH, large);
		var fragments = instant ? ModParticleEffects.FIRECRACKER_SNAP_FRAGMENTS : ModParticleEffects.FIRECRACKER_BURST;
		emit(level, pos, fragments, large);
		emit(level, pos, ModParticleEffects.FIRECRACKER_SPARK, large);
		scatter(level, pos, ParticleTypes.SMOKE, large ? 12 : 7, large ? 0.22 : 0.14, large ? 0.08 : 0.05, 0.04);
	}

	private static void burstWater(Level level, Vec3 pos, boolean large) {
		emit(level, pos.add(0, 0.1, 0), ModParticleEffects.COMMON_FLASH, large);
		emit(level, pos, ModParticleEffects.WATER_FIRECRACKER_BURST, large);
		level.playLocalSound(pos.x, pos.y, pos.z, SoundEvents.GENERIC_SPLASH,
				SoundSource.BLOCKS, large ? 1.45F : 1.1F, large ? 1.0F : 1.15F, false);
		double spread = large ? 0.52 : 0.35;
		scatter(level, pos.add(0, 0.15, 0), ParticleTypes.SPLASH, large ? 33 : 22, spread, 0.18, 0.24);
		scatter(level, pos, ParticleTypes.BUBBLE, large ? 24 : 16, spread, 0.12, 0.12);
		scatter(level, pos.add(0, 0.1, 0), ParticleTypes.CLOUD, large ? 9 : 6, 0.2, 0.06, 0.08);
	}

	private static void burstMatch(Level level, Vec3 pos) {
		level.playLocalSound(pos.x, pos.y, pos.z, YearEchoSounds.FIRECRACKER_SNAP.get(),
				SoundSource.BLOCKS, 1.0F, 1.0F, false);
		flash(level, pos.add(0.0, 0.06, 0.0));
		FestivalParticles.emit(level, pos, ModParticleEffects.FIRECRACKER_MATCH_BURST);
		FestivalParticles.emit(level, pos, ModParticleEffects.FIRECRACKER_SNAP_FRAGMENTS);
		scatter(level, pos, ParticleTypes.CRIT, 8, 0.12, 0.14, 0.08);
		scatter(level, pos, ParticleTypes.SMOKE, 5, 0.10, 0.04, 0.04);
	}

	private static void burstSnap(Level level, Vec3 pos) {
		level.playLocalSound(pos.x, pos.y, pos.z, YearEchoSounds.FIRECRACKER_SNAP.get(),
				SoundSource.NEUTRAL, 1.0F, 1.0F, false);
		flash(level, pos);
		FestivalParticles.emit(level, pos, ModParticleEffects.FIRECRACKER_SNAP_BURST);
		FestivalParticles.emit(level, pos, ModParticleEffects.FIRECRACKER_SNAP_FRAGMENTS);
		scatter(level, pos, ParticleTypes.CRIT, 5, 0.08, 0.10, 0.06);
		scatter(level, pos, ParticleTypes.CLOUD, 4, 0.08, 0.03, 0.03);
	}

	private static void burstString(Level level, Vec3 pos, Style style) {
		boolean finale = style == Style.STRING_FINALE || style == Style.CHAIN_FINALE;
		boolean chain = style.isChainBurst();
		RandomSource random = level.getRandom();
		level.playLocalSound(pos.x, pos.y, pos.z, YearEchoSounds.FIRECRACKER_STRING_POP.get(),
				SoundSource.BLOCKS, 1.0F, 1.0F, false);
		if (finale || random.nextFloat() < 0.65F) {
			var flash = chain ? ModParticleEffects.CHAIN_FLASH : ModParticleEffects.COMMON_FLASH;
			FestivalParticles.emit(level, pos.add(0.0, finale ? 0.12 : 0.08, 0.0), flash);
		}
		var spark = chain ? ModParticleEffects.CHAIN_SPARK : ModParticleEffects.FIRECRACKER_SPARK;
		FestivalParticles.emit(level, pos, spark);
		FestivalParticles.emit(level, pos, ModParticleEffects.FIRECRACKER_CHAIN_BURST);
		scatter(level, pos, ParticleTypes.SMOKE, finale ? 12 : 6, 0.18, 0.06, 0.06, chain);
		if (finale) {
			scatter(level, pos.add(0.0, 0.15, 0.0), ParticleTypes.CAMPFIRE_COSY_SMOKE, 4, 0.15, 0.02, 0.05, chain);
		}
	}

	private static void flash(Level level, Vec3 position) {
		FestivalParticles.emit(level, position, ModParticleEffects.COMMON_FLASH);
	}

	private static void scatter(Level level, Vec3 pos, ParticleOptions particle, int count,
	                            double spread, double speed, double upward) {
		scatter(level, pos, particle, count, spread, speed, upward, false);
	}

	private static void scatter(Level level, Vec3 pos, ParticleOptions particle, int count,
	                            double spread, double speed, double upward, boolean chain) {
		RandomSource random = level.getRandom();
		for (int index = 0; index < count; index++) {
			double dx = (random.nextDouble() - 0.5) * 2.0;
			double dy = random.nextDouble();
			double dz = (random.nextDouble() - 0.5) * 2.0;
			if (chain) {
				var puff = Minecraft.getInstance().particleEngine.createParticle(particle,
						pos.x + dx * spread, pos.y + dy * spread, pos.z + dz * spread,
						dx * speed, upward + dy * speed, dz * speed);
				if (puff != null) {
					puff.scale(1.0F / 3.0F);
				}
			} else {
				level.addParticle(particle,
						pos.x + dx * spread, pos.y + dy * spread, pos.z + dz * spread,
						dx * speed, upward + dy * speed, dz * speed);
			}
		}
	}

	public static void tickSparks(Entity entity) {
		if (!entity.level().isClientSide()) return;
		if (entity instanceof ItemEntity drop) {
			tickDroppedFuse(drop);
			return;
		}
		if (!(entity instanceof Player player) || player.isSpectator()) return;

		// 手持粒子由手部渲染路径提交，这里只维持声音。
		ItemStack main = player.getMainHandItem();
		ItemStack off = player.getOffhandItem();
		if (SparklerItem.isLit(main) || SparklerItem.isLit(off)) {
			FuseSound.sustain(player, player.getEyePosition().add(0, -0.35, 0), true);
		}
		if (lit(main) || lit(off)) {
			FuseSound.sustain(player, player.getEyePosition().add(0, -0.35, 0), false);
		}
	}

	private static void tickDroppedFuse(ItemEntity drop) {
		ItemStack stack = drop.getItem();
		boolean sparkler = SparklerItem.isLit(stack);
		if (!sparkler && !lit(stack)) return;

		FuseSound.sustain(drop, drop.position(), sparkler);
		if (sparkler) {
			SparklerSparks.follow(drop, null, drop.position().add(0, SparklerModel.dropTip(drop), 0));
			return;
		}
		if (drop.tickCount % 2 == 0) {
			IgnitionSparks.emit(drop.level(), drop.position().add(0, 0.20, 0), stack.getItem() instanceof FirecrackerChainItem);
		}
	}

	private static boolean lit(ItemStack stack) {
		return YearEchoDataComponents.FUSE.has(stack) && !(stack.getItem() instanceof SparklerItem);
	}

	private static void enhance(Level level, Vec3 pos, int appearance) {
		int effect = appearance >> 5 & 3;
		int power = Math.min(4, appearance >>> 8);
		if (power == 0 && effect == 0) return;

		if (power > 0) {
			level.playLocalSound(pos.x, pos.y, pos.z, SoundEvents.FIREWORK_ROCKET_BLAST,
					SoundSource.AMBIENT, 0.35F + power * 0.16F, 1.25F - power * 0.15F, true);
		}
		var particle = switch (effect) {
			case 1 -> ParticleTypes.END_ROD;
			case 2 -> ParticleTypes.CRIT;
			case 3 -> ParticleTypes.FIREWORK;
			default -> ParticleTypes.FLAME;
		};
		for (int index = 0; index < 12 + power * 8; index++) {
			double speed = 0.08 + 0.04 * power;
			double angle = index * 2.4;
			level.addParticle(particle, pos.x, pos.y, pos.z, Math.cos(angle) * speed,
					level.getRandom().nextDouble() * speed, Math.sin(angle) * speed);
		}
	}
}
