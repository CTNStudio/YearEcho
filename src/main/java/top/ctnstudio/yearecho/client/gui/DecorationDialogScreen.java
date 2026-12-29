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
import top.ctnstudio.yearecho.world.menu.EnvelopeLayout;
import top.ctnstudio.yearecho.YearEcho;
import net.minecraft.util.Util;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;

public class DecorationDialogScreen extends AbstractContainerScreen<DecorationDialogMenu> {
	private static final String PREFIX = "screen.yearecho.decoration.";
	private final String[] fields;
	private final List<EditBox> inputs = new ArrayList<>();
	private final List<Button> choices = new ArrayList<>();
	private int answer;
	private long lastOpen = -1;

	public DecorationDialogScreen(DecorationDialogMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, isEnvelope(title) ? EnvelopeLayout.CLOSED_WIDTH : 264,
				isEnvelope(title) ? EnvelopeLayout.CLOSED_HEIGHT : 198);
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
		if ("open".equals(fields[0])) {
			drawEnvelope(graphics, mouseX, mouseY);
			return;
		}
		int center = leftPos + imageWidth / 2;
		graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xff661815);
		graphics.fill(leftPos + 3, topPos + 3, leftPos + imageWidth - 3, topPos + imageHeight - 3, 0xffffe7b2);
		graphics.centeredText(font, Component.translatable(PREFIX + fields[0]), center, topPos + 12, 0xff993228);
		switch (fields[0]) {
			case "offer" -> lines(graphics, Component.translatable(PREFIX + "from", fields[1]), 58);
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

	private static boolean isEnvelope(Component title) {
		return title.getString().startsWith("open\n");
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mouseX = event.x();
		double mouseY = event.y();
		int button = event.button();
		if (!"open".equals(fields[0])) return super.mouseClicked(event, doubleClick);
		if (button == 0 && EnvelopeLayout.OPEN.contains(mouseX - leftPos, mouseY - topPos)
				&& minecraft.gameMode != null && minecraft.isWindowActive()) {
			long now = Util.getMillis();
			if (lastOpen < 0 || menu.failed() && now - lastOpen >= 250) {
				lastOpen = now;
				minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
			}
		}
		return true;
	}

	private void drawEnvelope(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		var texture = YearEcho.id("textures/gui/red_envelope_closed.png");
		graphics.blit(RenderPipelines.GUI_TEXTURED, texture, leftPos, topPos, 0, 0, imageWidth, imageHeight, EnvelopeLayout.ATLAS, EnvelopeLayout.ATLAS);
		var open = EnvelopeLayout.OPEN;
		boolean hover = open.contains(mouseX - leftPos, mouseY - topPos);
		graphics.blit(RenderPipelines.GUI_TEXTURED, texture, leftPos + open.x(), topPos + open.y(), hover ? 118 : 103, 0,
				open.width(), open.height(), EnvelopeLayout.ATLAS, EnvelopeLayout.ATLAS);
		EnvelopeWishBox.drawText(graphics, font, EnvelopeLayout.SIGNATURE, leftPos, topPos, fields[1], true);
		EnvelopeWishBox.drawText(graphics, font, EnvelopeLayout.MESSAGE, leftPos, topPos, fields[2], false);
		if (menu.failed()) {
			graphics.centeredText(font, Component.translatable("message.yearecho.envelope.full"),
					leftPos + imageWidth / 2, topPos + imageHeight + 4, 0xffffffff);
		}
		if (hover) {
			graphics.setTooltipForNextFrame(font, Component.translatable(PREFIX + "unwrap"), mouseX, mouseY);
		}
	}

	private void lines(GuiGraphicsExtractor graphics, Component text, int y) {
		for (FormattedCharSequence line : font.split(text, 232)) {
			graphics.text(font, line, leftPos + 16, topPos + y, 0xff542112, false);
			y += font.lineHeight + 1;
		}
	}
}
