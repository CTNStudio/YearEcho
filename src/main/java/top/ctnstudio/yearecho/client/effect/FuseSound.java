package top.ctnstudio.yearecho.client.effect;

import top.ctnstudio.yearecho.registry.YearEchoSounds;
import net.minecraft.world.phys.Vec3;

public class FuseSound {
	public static void sustain(Object source, Vec3 position, boolean sparkler) {
		var layer = sparkler ? CrossfadeLoopSound.Layer.SPARKLER : fuseLayer(source);
		layer.sustain(source, position, sparkler ? 0.55F : 0.15F, 1);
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
