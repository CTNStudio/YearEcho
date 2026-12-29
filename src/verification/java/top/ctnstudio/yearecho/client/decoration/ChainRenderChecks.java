package top.ctnstudio.yearecho.client.decoration;

import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import top.ctnstudio.yearecho.common.firework.CrackerProgram;
import top.ctnstudio.yearecho.common.firework.WorkbenchCost;
import top.ctnstudio.yearecho.common.resource.FireworkLocators;
import top.ctnstudio.yearecho.world.entity.firework.ChainBodyPhysics;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

public final class ChainRenderChecks {
	private ChainRenderChecks() {}

	public static void main(String[] args) throws IOException {
		run();
	}

	public static void run() throws IOException {
		var model = loadModel();
		int count = FireworkLocators.BURSTS.size();
		var colored = new CrackerProgram(0, "00".repeat(count)).preset(0, 2);
		// The top layer draws index 20 first, even when a slot change supplied an empty program.
		for (String sequence : new String[]{"", "0f", "0f0", "01".repeat(20), colored.sequence(), ""}) {
			var program = new CrackerProgram(0, sequence);
			for (int popped : new int[]{0, 5, count - 1}) {
				checkDraw(model, program, popped);
			}
		}
		for (int index : new int[]{Integer.MIN_VALUE, -1, count, Integer.MAX_VALUE}) {
			checkTint(colored, index, -1);
		}
		checkTint(new CrackerProgram(0, ""), 20, -1);
		checkTint(new CrackerProgram(0, "0f"), 20, -1);
		checkTint(new CrackerProgram(0, "00".repeat(20) + "1"), 20, -1);
		checkTint(colored, 20, 0xfffed83d);
		for (String sequence : new String[]{"0f0", "0fZZ", "0f80", "0f11"}) {
			var partial = new CrackerProgram(0, sequence);
			checkTint(partial, 0, 0xffb02e26);
			checkTint(partial, 1, -1);
		}
		for (int effect = 0; effect <= 3; effect++) {
			for (int dye = 0; dye <= 16; dye++) {
				var program = colored.change(20, effect << 5 | dye);
				checkTint(program, 20, dye == 0 ? -1 : 0xff000000 | WorkbenchCost.color(dye - 1));
			}
		}
	}

	private static HeldChainModel loadModel() throws IOException {
		String path = "/assets/yearecho/geckolib/models/entity/firecracker/chain.json";
		var stream = ChainRenderChecks.class.getResourceAsStream(path);
		try (var reader = new InputStreamReader(Objects.requireNonNull(stream), StandardCharsets.UTF_8)) {
			var model = JsonParser.parseReader(reader).getAsJsonObject();
			return new HeldChainModel(model.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject());
		}
	}

	private static void checkTint(CrackerProgram program, int index, int expected) {
		if (program.tint(index) != expected) throw new AssertionError("Incorrect paper at " + index);
	}

	private static void checkDraw(HeldChainModel model, CrackerProgram program, int popped) {
		int remaining = FireworkLocators.BURSTS.size() - popped;
		var poses = new PoseStack();
		var output = new Counter();
		var tip = model.drawHeld(poses, output, null, popped, PyroVisuals.OFF, program);
		if (!tip.isFinite() || output.vertices != (remaining * 3 + 6) * 24 || !poses.isEmpty()) {
			throw new AssertionError("Incomplete held chain at " + popped);
		}
		var world = new ChainBodyPhysics().pose(Vec3.ZERO, new Quaternionf(), 1);
		model.drawWorld(poses, output, world, popped, PyroVisuals.OFF, program);
		if (output.vertices != (remaining * 3 + 6) * 48 || !poses.isEmpty()) {
			throw new AssertionError("Incomplete placed chain at " + popped);
		}
	}

	private static final class Counter implements HeldChainModel.MeshDraw {
		private int vertices;

		@Override
		public void draw(FixtureMesh mesh, PoseStack poses, PyroVisuals.Frame glow, int color) {
			vertices += mesh.vertices().size();
		}
	}
}
