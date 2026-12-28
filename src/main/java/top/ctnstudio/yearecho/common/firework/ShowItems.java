package top.ctnstudio.yearecho.common.firework;

import net.minecraft.sounds.SoundSource;
import top.ctnstudio.yearecho.world.entity.firework.FireworkTubeEntity;
import top.ctnstudio.yearecho.world.entity.firework.LargeFireworkTubeEntity;
import top.ctnstudio.yearecho.registry.YearEchoSounds;
import top.ctnstudio.yearecho.server.firecracker.PyroProgress;
import top.ctnstudio.yearecho.world.entity.firework.FireworkCarrierEntity;
import top.ctnstudio.yearecho.events.FirecrackerPayloadEvents;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.core.BlockPos;
import top.ctnstudio.yearecho.network.clientbound.FirecrackerBurstPayload;
import top.ctnstudio.yearecho.network.clientbound.HeldTubeLaunchPayload;
import net.minecraft.world.InteractionHand;
import org.jetbrains.annotations.Nullable;
import java.util.ArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.world.item.FireworkRocketItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import top.ctnstudio.yearecho.common.gameplay.firework.Fireworks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import top.ctnstudio.yearecho.api.firework.FireworkProgram;
import top.ctnstudio.yearecho.api.firework.FireworkProgram.Shot;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.registry.YearEchoItems;

import java.util.List;
import java.util.Objects;

public final class ShowItems {
	public static int count(ItemStack stack) {
		if (stack.is(Items.FIREWORK_ROCKET) || stack.is(YearEchoItems.SKY_MONKEY.get())) return 1;
		if (stack.is(YearEchoItems.FIREWORK_TUBE_NORMAL.get())) return 4;
		if (stack.is(YearEchoItems.FIREWORK_TUBE_LARGE.get())) return 8;
		return stack.is(YearEchoItems.FIREWORK_TUBE_LONG.get()) ? 6 : 0;
	}

	public static String data(ItemStack stack) {
		return Objects.requireNonNullElse(YearEchoDataComponents.SHOW.get(stack), "");
	}

	public static Fireworks inherited(ItemStack stack) {
		return YearEchoDataComponents.FIREWORKS.get(stack);
	}

	public static int progress(ItemStack stack) {
		int fired = Objects.requireNonNullElse(YearEchoDataComponents.SALVO_INDEX.get(stack), 0);
		if (fired <= 0) return 0;
		int capacity = count(stack);
		return capacity > 1 ? Math.min(capacity, fired) : 0;
	}

	public static boolean isSpentTube(ItemStack stack) {
		int fired = progress(stack);
		return fired > 0 && fired == count(stack);
	}

	public static void progress(ItemStack stack, int index) {
		if (index == 0) { YearEchoDataComponents.SALVO_INDEX.remove(stack); }
		else { YearEchoDataComponents.SALVO_INDEX.set(stack, index); }
	}

	public static void write(ItemStack stack, String data) {
		if (data == null || data.isEmpty()) { YearEchoDataComponents.SHOW.remove(stack); }
		else { YearEchoDataComponents.SHOW.set(stack, data); }
	}

	public static Fireworks effects(Shot shot) {
		int index = shot.shape().ordinal();
		var shape = FireworkRocketItem.Shape.values()[index < 5 ? index : 0];
		var colors = IntList.of(shot.primary(), shot.secondary());
		var fade = shot.fade() == -1 ? IntList.of() : IntList.of(shot.fade());
		return new Fireworks(shot.flight(), List.of(Fireworks.effect(shape, colors, fade, shot.trail(), shot.flicker())));
	}

	public static void apply(ItemStack stack, FireworkProgram program) {
		apply(stack, program, inherited(stack));
	}

	private static void apply(ItemStack stack, FireworkProgram program, Fireworks original) {
		Fireworks effects = effects(program.shot(0));
		if (original != null && original.explosions().size() > 1) {
			var stars = new ArrayList<>(original.explosions());
			stars.set(0, effects.explosions().get(0));
			effects = new Fireworks(effects.flightDuration(), stars);
		}
		write(stack, program.encode());
		YearEchoDataComponents.FIREWORKS.set(stack, effects);
	}

	public static Shot initial(ItemStack stack) {
		var fireworks = inherited(stack);
		if (fireworks == null) return Shot.festival();
		if (fireworks.explosions().isEmpty()) {
			Shot fallback = Shot.festival();
			return new Shot(fallback.shape(), fallback.primary(), fallback.secondary(), fallback.fade(), fallback.trail(),
					fallback.flicker(), Math.min(3, Math.max(1, fireworks.flightDuration())), fallback.speed(), fallback.size(),
					fallback.density(), fallback.duration(), fallback.trigger(), fallback.action(), fallback.pattern());
		}
		var first = fireworks.explosions().get(0);
		int index = first.getByte("Type") & 255;
		int[] colors = first.getIntArray("Colors");
		int[] fade = first.getIntArray("FadeColors");
		int primary = colors.length > 0 ? colors[0] & 0xffffff : FireworkProgram.RED;
		return new Shot(FireworkProgram.Shape.values()[index < 5 ? index : 0], primary,
				colors.length > 1 ? colors[1] & 0xffffff : primary, fade.length > 0 ? fade[0] & 0xffffff : -1,
				first.getBoolean("Trail"), first.getBoolean("Flicker"), Math.min(3, Math.max(1, fireworks.flightDuration())), 10, 10, 96, 40,
				FireworkProgram.Trigger.TIMER, FireworkProgram.Action.BLOOM, Shot.festival().pattern());
	}

	public static boolean launch(ServerLevel level, Entity owner, Vec3 origin, Vec3 axis, Fireworks inherited,
	                             FireworkProgram program, int index) {
		return launch(level, owner, origin, axis, inherited, program, index, null);
	}

	public static boolean launch(ServerLevel level, Entity owner, Vec3 origin, Vec3 axis, Fireworks inherited,
	                             FireworkProgram program, int index, @Nullable InteractionHand heldHand) {
		return launch(level, owner, origin, axis, inherited, program, index, heldHand, null, false);
	}

	public static boolean launch(ServerLevel level, Entity owner, Vec3 origin, Vec3 axis, Fireworks inherited,
	                             FireworkProgram program, int index, @Nullable InteractionHand heldHand,
	                             @Nullable FireworkCarrierEntity tube, boolean last) {
		int offset = tube instanceof LargeFireworkTubeEntity ? 4
				: tube instanceof FireworkTubeEntity normal && !normal.isLongTube() ? 0 : 12;
		var rocket = spawnRocket(level, owner, origin, axis, inherited, program, index, offset);
		if (rocket == null) return false;
		if (tube != null) { PyroProgress.launched(level, rocket, tube, last); }
		if (heldHand != null && owner != null) {
			PyroProgress.heldShot(level, rocket, owner);
			FirecrackerPayloadEvents.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> owner),
					new HeldTubeLaunchPayload(owner.getId(), heldHand == InteractionHand.OFF_HAND));
		} else {
			FirecrackerPayloadEvents.send(level, new ChunkPos(BlockPos.containing(origin)),
					new FirecrackerBurstPayload(origin, FirecrackerBurstPayload.Style.TUBE_LAUNCH));
		}
		return true;
	}

	public static @Nullable FireworkRocketEntity spawnRocket(ServerLevel level, Entity owner, Vec3 origin, Vec3 axis,
			Fireworks inherited, @Nullable FireworkProgram program, int index) {
		return spawnRocket(level, owner, origin, axis, inherited, program, index, 12);
	}

	private static @Nullable FireworkRocketEntity spawnRocket(ServerLevel level, Entity owner, Vec3 origin, Vec3 axis,
			Fireworks inherited, @Nullable FireworkProgram program, int index, int offset) {
		var payload = new ItemStack(Items.FIREWORK_ROCKET);
		if (program != null) {
			apply(payload, new FireworkProgram(1, program.interval(), List.of(program.shot(index))), inherited);
		} else {
			YearEchoDataComponents.FIREWORKS.set(payload, inherited == null ? effects(Shot.festival()) : inherited);
		}
		YearEchoDataComponents.TUBE_LAUNCH.set(payload, true);
		int cue = offset + Math.floorMod(index, offset == 0 ? 4 : offset == 4 ? 8 : 6) + 1;
		payload.getOrCreateTag().putInt("YearEchoCue", cue);
		var rocket = new FireworkRocketEntity(level, payload, origin.x, origin.y, origin.z, true);
		if (owner != null) { rocket.setOwner(owner); }
		rocket.setDeltaMovement(axis.normalize().scale(program == null ? 1.0 : program.shot(index).speed() / 10.0));
		rocket.setSilent(true);
		if (!level.addFreshEntity(rocket) || rocket.isRemoved()) return null;

		level.playSound(null, origin.x, origin.y, origin.z, YearEchoSounds.flight(cue), SoundSource.AMBIENT, 1, 1);
		return rocket;
	}

	public static int soundCue(ItemStack stack) {
		return stack.hasTag() ? stack.getTag().getInt("YearEchoCue") : 0;
	}
}
