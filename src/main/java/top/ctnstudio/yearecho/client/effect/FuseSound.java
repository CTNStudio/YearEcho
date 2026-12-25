package top.ctnstudio.yearecho.client.effect;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import top.ctnstudio.yearecho.registry.YearEchoSounds;
import top.ctnstudio.yearecho.world.blockentity.firecracker.FuseWireBlockEntity;

public final class FuseSound extends AbstractTickableSoundInstance {
	private static final Map<Object, FuseSound> FUSES = new WeakHashMap<>();
	private static final Map<Object, FuseSound> SPARKLERS = new WeakHashMap<>();
	private int remaining;

	private FuseSound(Object source, boolean sparkler) {
		super(sparkler ? YearEchoSounds.FIREWORK_SPARKLER.get() : YearEchoSounds.fuse(source).get(),
				source instanceof Player ? SoundSource.PLAYERS : SoundSource.BLOCKS, RandomSource.create());
		looping = true;
		volume = 1.0F;
	}

	public static void tickWire(Level level, BlockPos pos, BlockState state, FuseWireBlockEntity wire) {
		wire.tickClient(level);
		if (wire.isBurning() && !wire.isClientFinished() && !wire.isRemoved()) {
			sustain(wire, pos.getCenter(), false);
		}
	}

	public static void sustain(Object source, Vec3 position, boolean sparkler) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || client.player.distanceToSqr(position) > 256.0) return;
		Map<Object, FuseSound> sounds = sparkler ? SPARKLERS : FUSES;
		FuseSound sound = sounds.get(source);
		boolean start = sound == null || sound.isStopped();
		if (start) {
			sound = new FuseSound(source, sparkler);
			sounds.put(source, sound);
		}
		sound.x = position.x;
		sound.y = position.y;
		sound.z = position.z;
		sound.remaining = 4;
		if (start) { client.getSoundManager().play(sound); }
	}

	@Override
	public void tick() {
		if (--remaining <= 0) { stop(); }
	}
}
