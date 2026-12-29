package top.ctnstudio.yearecho.client.gui;

import net.minecraft.world.inventory.Slot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.lwjgl.glfw.GLFW;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.world.menu.RedEnvelopeMenu;
import top.ctnstudio.yearecho.network.serverbound.SealEnvelopePayload;

public final class RedEnvelopeScreen extends AbstractContainerScreen<RedEnvelopeMenu> {
	private EditBox wish;
	private Button seal;
	private int preset;

	public RedEnvelopeScreen(RedEnvelopeMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
	}

	@Override
	protected void init() {
		super.init();
		Component hint = Component.translatable("screen.yearecho.envelope.wish");
		String previous = wish == null ? "" : wish.getValue();
		wish = addRenderableWidget(new EditBox(font, leftPos + 9, topPos + 22, 158, 18, hint));
		wish.setMaxLength(RedEnvelopeMenu.MAX_WISH);
		wish.setHint(hint);
		wish.setValue(previous);
		addRenderableWidget(Button.builder(Component.translatable("screen.yearecho.envelope.preset"), button -> {
			wish.setValue(Component.translatable("screen.yearecho.envelope.wish_" + preset).getString());
			preset = (preset + 1) % 3;
		}).bounds(leftPos + 66, topPos + 47, 43, 20).build());
		seal = addRenderableWidget(Button.builder(Component.translatable("screen.yearecho.envelope.seal"),
				button -> ClientPacketDistributor.sendToServer(new SealEnvelopePayload(menu.containerId, wish.getValue())))
				.bounds(leftPos + 111, topPos + 47, 56, 20).build());
		seal.active = menu.slots.subList(0, RedEnvelopeMenu.SLOTS).stream().anyMatch(Slot::hasItem);
	}

	@Override
	protected void containerTick() {
		seal.active = menu.slots.subList(0, RedEnvelopeMenu.SLOTS).stream().anyMatch(Slot::hasItem);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (wish.isFocused() && event.key() != GLFW.GLFW_KEY_ESCAPE) {
			wish.keyPressed(event);
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(graphics, mouseX, mouseY, partialTick);
		graphics.blit(RenderPipelines.GUI_TEXTURED, YearEcho.id("textures/gui/red_envelope.png"), leftPos, topPos, 0, 0, 176, 166, 176, 166);
		for (Slot slot : menu.slots) {
			int x = leftPos + slot.x;
			int y = topPos + slot.y;
			graphics.fill(x - 1, y - 1, x + 17, y + 17, 0xff8b4829);
			graphics.fill(x, y, x + 16, y + 16, 0xffffe5ae);
		}
	}
}
