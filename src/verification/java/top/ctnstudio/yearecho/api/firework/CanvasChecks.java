package top.ctnstudio.yearecho.api.firework;

import java.util.Collections;
import java.util.Random;
import top.ctnstudio.yearecho.common.firework.WorkbenchCost;
import top.ctnstudio.yearecho.world.entity.firework.RocketChairEngine;

public final class CanvasChecks {
	public static void main(String[] args) {
		byte[] pixels = new byte[FireworkCanvas.AREA];
		pixels[0] = 1;
		pixels[pixels.length - 1] = 16;
		var canvas = FireworkCanvas.of(pixels);
		pixels[0] = 0;
		var shot = FireworkProgram.Shot.festival().painted(canvas);
		var show = new FireworkProgram(16, 20, Collections.nCopies(6, shot));
		if (!show.equals(FireworkProgram.decode(show.encode())) || canvas.colors() != 32769
				|| canvas.cell(1) != 16383 || canvas.dye(0) != 0) throw new AssertionError();
		if (FireworkProgram.decode(show.encode() + "x") != null
				|| FireworkProgram.decode("x".repeat(32768)) != null) throw new AssertionError();
		if (!FireworkProgram.Shot.decode(shot.withoutStars().encode()).starless()) throw new AssertionError();

		var plain = new FireworkProgram(16, 20, Collections.nCopies(6, FireworkProgram.Shot.festival()));
		var counts = WorkbenchCost.compare(plain, show).counts();
		if (counts.getOrDefault("dye.0", 0) != 1 || counts.getOrDefault("dye.15", 0) != 1) throw new AssertionError(counts);
		if (!WorkbenchCost.compare(show, show).counts().isEmpty()) throw new AssertionError();
		Random random = new Random(42);
		for (int i = 0; i < pixels.length; i++) {
			pixels[i] = (byte) random.nextInt(17);
		}
		var noisy = shot.painted(FireworkCanvas.of(pixels));
		var full = new FireworkProgram(16, 20, Collections.nCopies(6, noisy));
		if (full.encode().length() <= FireworkProgram.MAX_LENGTH || FireworkProgram.decode(full.encode()) != null) throw new AssertionError();
		var chair = new RocketChairEngine<Integer>();
		chair.restore(50, 0, 0, false);
		for (int i = 0; i < 150; i++) {
			if (chair.fuel() <= 0) throw new AssertionError();
			chair.advance(true, ignored -> {});
		}
		if (chair.fuel() != 0) throw new AssertionError();
		chair.restore(50, 100, 24, true);
		chair.thermalTick(false, false, false, false, true, 1);
		if (chair.fuel() != 50 || chair.spin() != 0 || chair.heat() >= 100) throw new AssertionError();
		System.out.println("sixSparse=" + show.encode().length() + ", sixRandom=" + full.encode().length());
	}
}
