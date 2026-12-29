package top.ctnstudio.yearecho.client.firework;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import top.ctnstudio.yearecho.api.firework.FireworkProgram;

public final class CanvasTextChecks {
	public static void main(String[] args) {
		var base = FireworkProgram.Shot.festival();
		var editor = new CanvasEditor(base);
		var shots = new ArrayList<FireworkProgram.Shot>();
		for (int i = 0; i < 6; i++) {
			editor.ink = i + 1;
			editor.stamp("年声送福", i % 3);
			if (editor.snapshot().size() == 0) throw new AssertionError();
			editor.paint(127, 127, false);
			editor.paint(0, 0, true);
			shots.add(base.painted(editor.snapshot()));
		}
		var show = new FireworkProgram(16, 20, shots);
		String encoded = show.encode();
		String packet = "save:年声送福:" + encoded;
		int bytes = packet.getBytes(StandardCharsets.UTF_8).length;
		if (packet.length() > FireworkProgram.MAX_LENGTH || bytes > FireworkProgram.MAX_LENGTH * 3
				|| !show.equals(FireworkProgram.decode(encoded))) throw new AssertionError();
		System.out.println("sixText=" + encoded.length() + ", saveChars=" + packet.length() + ", bytes=" + bytes);
	}
}
