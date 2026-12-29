package top.ctnstudio.yearecho.client.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;
import top.ctnstudio.yearecho.network.serverbound.WriteRiddlePayload;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.world.menu.DecorationDialogMenu;

public class DecorationDialogScreen extends AbstractContainerScreen<DecorationDialogMenu> {
	private static final String PREFIX = "screen.yearecho.decoration.";
	private final String[] fields;
	private final List<EditBox> inputs = new ArrayList<>();
	private final List<Button> choices = new ArrayList<>();
	private int answer;

	public DecorationDialogScreen(DecorationDialogMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 264, 198);
		fields = title.getString().split("\n", -1);
	}

	@Override
	protected void init() {
		super.init();
		switch (fields[0]) {
			case "write" -> editor();
			case "guess" -> {
				for (int index = 0; index < 4; index++) {
					option(Component.literal(fields[index + 2]), index, 77 + index * 23);
				}
			}
			case "door" -> {
				option(YearEchoItems.ZHONG_KUI_PRINT.get().getDefaultInstance().getHoverName(), 0, 47);
				option(YearEchoItems.QIN_QIONG_PRINT.get().getDefaultInstance().getHoverName(), 1, 84);
				option(YearEchoItems.YUCHI_GONG_PRINT.get().getDefaultInstance().getHoverName(), 2, 121);
			}
			case "offer" -> {
				option(Component.translatable(PREFIX + "accept"), 0, 104);
				button(Component.translatable(PREFIX + "decline"), 16, 131, 232, ignored -> onClose());
			}
			case "open" -> option(Component.translatable(PREFIX + "unwrap"), 0, 130);
		}
	}

	private void option(Component text, int choice, int y) {
		button(text, 16, y, 232, ignored -> {
			if (minecraft.gameMode != null) {
				minecraft.gameMode.handleInventoryButtonClick(menu.containerId, choice);
			}
		});
	}

	private Button button(Component text, int x, int y, int width, Button.OnPress action) {
		return addRenderableWidget(Button.builder(text, action).bounds(leftPos + x, topPos + y, width, 20).build());
	}

	private void editor() {
		List<String> previous = inputs.stream().map(EditBox::getValue).toList();
		inputs.clear();
		choices.clear();
		for (int index = 0; index < 5; index++) {
			boolean clue = index == 0;
			int y = 31 + index * 24;
			Component hint = Component.translatable(PREFIX + (clue ? "clue" : "option"));
			EditBox input = addRenderableWidget(new EditBox(font, leftPos + (clue ? 16 : 48), topPos + y,
					clue ? 232 : 200, 18, hint));
			input.setMaxLength(clue ? 64 : 20);
			input.setHint(hint);
			if (!previous.isEmpty()) {
				input.setValue(previous.get(index));
			}
			inputs.add(input);
			if (!clue) {
				int choice = index - 1;
				choices.add(button(Component.literal(String.valueOf((char) ('A' + choice))), 16, y - 1, 26,
						ignored -> choose(choice)));
			}
		}
		choose(answer);
		button(Component.translatable(PREFIX + "save"), 16, 153, 232, ignored -> {
			String draft = inputs.stream().map(EditBox::getValue).collect(Collectors.joining("\n"));
			ClientPacketDistributor.sendToServer(new WriteRiddlePayload(menu.containerId, answer + "\n" + draft));
		});
	}

	private void choose(int index) {
		answer = index;
		for (int choice = 0; choice < choices.size(); choice++) {
			choices.get(choice).active = choice != index;
			choices.get(choice).setMessage(Component.literal((choice == index ? "✓ " : "") + (char) ('A' + choice)));
		}
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();
		if (getFocused() instanceof EditBox input && key != GLFW.GLFW_KEY_ESCAPE && key != GLFW.GLFW_KEY_TAB) {
			input.keyPressed(event);
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(graphics, mouseX, mouseY, partialTick);
		int center = leftPos + imageWidth / 2;
		graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xff661815);
		graphics.fill(leftPos + 3, topPos + 3, leftPos + imageWidth - 3, topPos + imageHeight - 3, 0xffffe7b2);
		graphics.centeredText(font, Component.translatable(PREFIX + fields[0]), center, topPos + 12, 0xff993228);
		switch (fields[0]) {
			case "offer" -> lines(graphics, Component.translatable(PREFIX + "from", fields[1]), 58);
			case "open" -> {
				lines(graphics, Component.translatable(PREFIX + "signature", fields[1]), 38);
				lines(graphics, Component.literal(fields[2]), 66);
			}
			case "guess" -> lines(graphics, Component.literal(fields[1]), 30);
		}
		if (menu.failed()) {
			String error = switch (fields[0]) {
				case "guess" -> PREFIX + "retry";
				case "write" -> PREFIX + "invalid";
				default -> "message.yearecho.envelope.full";
			};
			graphics.centeredText(font, Component.translatable(error), center, topPos + 180, 0xff99261e);
		}
	}

	private void lines(GuiGraphicsExtractor graphics, Component text, int y) {
		for (FormattedCharSequence line : font.split(text, 232)) {
			graphics.text(font, line, leftPos + 16, topPos + y, 0xff542112, false);
			y += font.lineHeight + 1;
		}
	}
}
