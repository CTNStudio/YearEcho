package top.ctnstudio.yearecho.client.effect;

import top.ctnstudio.yearecho.registry.YearEchoSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import top.ctnstudio.yearecho.world.blockentity.firecracker.FuseWireBlockEntity;

public class FuseSound {
	public static void tickWire(Level level, BlockPos pos, BlockState state, FuseWireBlockEntity wire) {
		wire.tickClient(level);
		if (wire.isBurning() && !wire.isClientFinished() && !wire.isRemoved()) {
			sustain(wire, pos.getCenter(), false);
		}
	}

	public static void sustain(Object source, Vec3 position, boolean sparkler) {
		var layer = sparkler ? CrossfadeLoopSound.Layer.SPARKLER : fuseLayer(source);
		layer.sustain(source, position, 1.0F, 1);
	}

	private static CrossfadeLoopSound.Layer fuseLayer(Object source) {
		var event = YearEchoSounds.fuse(source);
		if (event == YearEchoSounds.CHAIN_BURN) return CrossfadeLoopSound.Layer.CHAIN;
		if (event == YearEchoSounds.LARGE_FUSE) return CrossfadeLoopSound.Layer.LARGE;
		if (event == YearEchoSounds.TUBE_FUSE) return CrossfadeLoopSound.Layer.TUBE;
		if (event == YearEchoSounds.LONG_FUSE) return CrossfadeLoopSound.Layer.LONG;
		if (event == YearEchoSounds.ROCKET_FUSE) return CrossfadeLoopSound.Layer.ROCKET;
		return CrossfadeLoopSound.Layer.BURN;
	}
}
