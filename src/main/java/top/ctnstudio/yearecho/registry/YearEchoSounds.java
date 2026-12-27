package top.ctnstudio.yearecho.registry;

import top.ctnstudio.yearecho.world.entity.firework.FireworkTubeEntity;
import top.ctnstudio.yearecho.world.entity.firework.LargeFireworkTubeEntity;
import top.ctnstudio.yearecho.world.entity.firework.FirecrackerChainEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;
import top.ctnstudio.yearecho.YearEcho;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class YearEchoSounds {
	public static final DeferredRegister<SoundEvent> SOUNDS =
			DeferredRegister.create(Registries.SOUND_EVENT, YearEcho.MOD_ID);
	public static final Supplier<SoundEvent> IGNITE = register("ignite");
	public static final Supplier<SoundEvent> BURN = register("burn");
	public static final Supplier<SoundEvent> FIREWORK_SPARKLER = register("sparkler");
	public static final List<Supplier<SoundEvent>> GUZHENG = registerScale("guzheng", 2, 3);
	public static final List<Supplier<SoundEvent>> DIZI = registerScale("dizi", 4, 3);
	public static final List<Supplier<SoundEvent>> DIZI_FAST = registerScale("dizi_fast", 4, 3);
	public static final List<Supplier<SoundEvent>> SUONA = registerScale("suona", 4, 3);
	public static final List<Supplier<SoundEvent>> ERHU_LONG = registerScale("erhu_sus", 3, 3);
	public static final List<Supplier<SoundEvent>> ERHU_SHORT = registerScale("erhu_stac", 3, 3);
	public static final Supplier<SoundEvent> DALUO = register("daluo.hit");
	public static final List<Supplier<SoundEvent>> XIAOLUO = List.of(register("xiaoluo.low"), register("xiaoluo.high"));
	public static final List<Supplier<SoundEvent>> NAOBO = List.of(register("naobo.low"), register("naobo.high"));

	private static List<Supplier<SoundEvent>> registerScale(String name, int first, int count) {
		List<Supplier<SoundEvent>> samples = new ArrayList<>();
		for (int octave = first; octave < first + count; octave++) {
			for (char note : "cdefgab".toCharArray()) {
				samples.add(register(name + "." + note + octave));
			}
		}
		return List.copyOf(samples);
	}
	public static final Supplier<SoundEvent> FIRECRACKER_POP = registerFixed("firecracker_pop", 30.0F);
	public static final Supplier<SoundEvent> FIRECRACKER_LARGE_BLAST = registerFixed("firecracker_large_blast", 30.0F);
	public static final Supplier<SoundEvent> FIRECRACKER_SNAP = registerFixed("firecracker_snap", 30.0F);
	public static final Supplier<SoundEvent> FIRECRACKER_STRING_POP = registerFixed("firecracker_string_pop", 30.0F);
	public static final Supplier<SoundEvent> FIREWORK_LAUNCH = registerFixed("firework_launch", 40.0F);
	public static final Supplier<SoundEvent> FIREWORK_BURST = registerFixed("firework_burst", 80.0F);
	public static final Supplier<SoundEvent> ROCKET_CHAIR_IGNITION = registerFixed("rocket_chair_ignition", 40.0F);
	public static final Supplier<SoundEvent> ROCKET_CHAIR_THRUST = register("rocket_chair_thrust");
	public static final Supplier<SoundEvent> ROCKET_CHAIR_BOOST = registerFixed("rocket_chair_boost", 40.0F);
	public static final Supplier<SoundEvent> ROCKET_CHAIR_OVERHEAT = register("rocket_chair_overheat");

	public static final Supplier<SoundEvent> CHAIN_IGNITE = register("chain_ignite");
	public static final Supplier<SoundEvent> CHAIN_BURN = register("chain_burn");
	public static final Supplier<SoundEvent> TUBE_FUSE = register("tube_fuse");
	public static final Supplier<SoundEvent> LARGE_FUSE = register("large_fuse");
	public static final Supplier<SoundEvent> LONG_FUSE = register("long_fuse");
	public static final Supplier<SoundEvent> ROCKET_FUSE = register("rocket_fuse");
	private static final List<Supplier<SoundEvent>> FLIGHTS = salvo("flight", 40);
	private static final List<Supplier<SoundEvent>> BURSTS = salvo("burst", 80);

	private static List<Supplier<SoundEvent>> salvo(String phase, int distance) {
		var events = new ArrayList<Supplier<SoundEvent>>();
		for (String model : List.of("tube", "large", "long")) {
			int count = model.equals("tube") ? 4 : model.equals("large") ? 8 : 6;
			for (int shot = 1; shot <= count; shot++) {
				events.add(registerFixed(model + "_" + phase + "_0" + shot, distance));
			}
		}
		return List.copyOf(events);
	}

	public static SoundEvent flight(int cue) {
		return FLIGHTS.get(cue - 1).get();
	}

	public static SoundEvent burst(int cue) {
		return cue > 0 && cue <= BURSTS.size() ? BURSTS.get(cue - 1).get() : FIREWORK_BURST.get();
	}

	public static Supplier<SoundEvent> fuse(Object source) {
		if (source instanceof ItemEntity drop) return itemFuse(drop.getItem());
		if (source instanceof Player player) {
			var main = itemFuse(player.getMainHandItem());
			return main == BURN ? itemFuse(player.getOffhandItem()) : main;
		}
		if (source instanceof FirecrackerChainEntity) return CHAIN_BURN;
		if (source instanceof LargeFireworkTubeEntity) return LARGE_FUSE;
		if (source instanceof FireworkTubeEntity tube) {
			if (tube.isRocket()) return ROCKET_FUSE;
			return tube.isLongTube() ? LONG_FUSE : TUBE_FUSE;
		}
		return BURN;
	}

	private static Supplier<SoundEvent> itemFuse(ItemStack stack) {
		if (!stack.has(YearEchoDataComponents.FUSE.get())) return BURN;
		if (stack.is(YearEchoItems.FIRECRACKER_CHAIN.get())) return CHAIN_BURN;
		return stack.is(YearEchoItems.FIREWORK_TUBE_LONG.get()) ? LONG_FUSE : BURN;
	}

	public static void ignite(ServerLevel level, Entity entity) {
		SoundSource channel = entity instanceof Player ? SoundSource.PLAYERS : SoundSource.BLOCKS;
		double y = entity instanceof Player ? entity.getEyeY() - 0.35 : entity.getY();
		var sound = fuse(entity) == CHAIN_BURN ? CHAIN_IGNITE.get() : IGNITE.get();
		level.playSound(null, entity.getX(), y, entity.getZ(), sound, channel, 1.0F, 1.0F);
	}

	public static void ignite(ServerLevel level, BlockPos position) {
		level.playSound(null, position, IGNITE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
	}

	public static void ignite(ServerLevel level, Vec3 origin) {
		level.playSound(null, origin.x, origin.y, origin.z, IGNITE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
	}

	public static void igniteChain(ServerLevel level, Vec3 origin) {
		level.playSound(null, origin.x, origin.y, origin.z, CHAIN_IGNITE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
	}

	private static Supplier<SoundEvent> register(String name) {
		return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(YearEcho.id(name)));
	}

	private static Supplier<SoundEvent> registerFixed(String name, float distance) {
		return SOUNDS.register(name, () -> SoundEvent.createFixedRangeEvent(YearEcho.id(name), distance));
	}
}
