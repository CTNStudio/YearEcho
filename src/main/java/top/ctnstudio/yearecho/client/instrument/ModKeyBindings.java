package top.ctnstudio.yearecho.client.instrument;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

public class ModKeyBindings {
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(top.ctnstudio.yearecho.YearEcho.id("instrument"));
	public static final KeyMapping PERFORMANCE_MODE = new KeyMapping(
			"key.yearecho.performance", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, CATEGORY);
	public static final KeyMapping BOW = new KeyMapping(
			"key.yearecho.bow", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, CATEGORY);
	public static final KeyMapping RECORD = new KeyMapping(
			"key.yearecho.record", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_L, CATEGORY);

	// 数字键1-7
	public static final KeyMapping KEY_1 = new KeyMapping("key.yearecho.note1", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_1, CATEGORY);
	public static final KeyMapping KEY_2 = new KeyMapping("key.yearecho.note2", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_2, CATEGORY);
	public static final KeyMapping KEY_3 = new KeyMapping("key.yearecho.note3", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_3, CATEGORY);
	public static final KeyMapping KEY_4 = new KeyMapping("key.yearecho.note4", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_4, CATEGORY);
	public static final KeyMapping KEY_5 = new KeyMapping("key.yearecho.note5", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_5, CATEGORY);
	public static final KeyMapping KEY_6 = new KeyMapping("key.yearecho.note6", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_6, CATEGORY);
	public static final KeyMapping KEY_7 = new KeyMapping("key.yearecho.note7", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_7, CATEGORY);

	// 八度切换键
	public static final KeyMapping OCTAVE_UP = new KeyMapping("key.yearecho.octave_up", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_KP_ADD, CATEGORY);
	public static final KeyMapping OCTAVE_DOWN = new KeyMapping("key.yearecho.octave_down", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_KP_SUBTRACT, CATEGORY);

	public static final KeyMapping ENSEMBLE_LOBBY = new KeyMapping(
			"key.yearecho.ensemble", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, CATEGORY);

	public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
		event.register(PERFORMANCE_MODE);
		event.register(ENSEMBLE_LOBBY);
		event.register(RECORD);
		event.register(BOW);
		event.register(KEY_1);
		event.register(KEY_2);
		event.register(KEY_3);
		event.register(KEY_4);
		event.register(KEY_5);
		event.register(KEY_6);
		event.register(KEY_7);
		event.register(OCTAVE_UP);
		event.register(OCTAVE_DOWN);
	}
}