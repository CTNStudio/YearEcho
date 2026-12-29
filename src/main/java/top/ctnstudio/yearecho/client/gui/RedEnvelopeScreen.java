package top.ctnstudio.yearecho.client.gui;

import net.minecraft.util.Util;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.lwjgl.glfw.GLFW;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.network.serverbound.SealEnvelopePayload;
import top.ctnstudio.yearecho.world.menu.EnvelopeLayout;
import top.ctnstudio.yearecho.world.menu.RedEnvelopeMenu;

public final class RedEnvelopeScreen extends AbstractContainerScreen<RedEnvelopeMenu> {
	private final EnvelopeLayout.SealClicks clicks = new EnvelopeLayout.SealClicks();
	private EnvelopeWishBox wish;
	private boolean pressingSeal;
	private boolean editing;

	public RedEnvelopeScreen(RedEnvelopeMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, EnvelopeLayout.WIDTH, EnvelopeLayout.HEIGHT);
	}

	@Override
	protected void init() {
		super.init();
		clicks.cancel();
		pressingSeal = false;
		editing = false;
		String previous = wish == null ? null : wish.getValue();
		setFocused(null);
		wish = new EnvelopeWishBox(font, leftPos, topPos, previous);
	}

	private boolean ready() {
		if (!minecraft.isWindowActive() || !menu.getCarried().isEmpty()) return false;
		for (int index = 0; index < RedEnvelopeMenu.SLOTS; index++) {
			if (menu.getSlot(index).hasItem()) return true;
		}
		return false;
	}

	@Override
	protected void containerTick() {
		if (!ready()) {
			clicks.cancel();
		}
	}

	@Override
	public void setFocused(boolean focused) {
		if (!focused) {
			clicks.cancel();
			pressingSeal = false;
			editing = false;
		}
		super.setFocused(focused);
	}

	@Override
	public void removed() {
		clicks.cancel();
		super.removed();
	}

	private boolean canEdit(double x, double y) {
		if (!EnvelopeLayout.WISH.contains(x, y) || !menu.getCarried().isEmpty()) return false;
		// 祝词区上沿六像素与原图礼格重合。已有礼物时保留原版取物和快速移动。
		for (int index = 0; index < RedEnvelopeMenu.SLOTS; index++) {
			if (EnvelopeLayout.gift(index).contains(x, y) && menu.getSlot(index).hasItem()) return false;
		}
		return true;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mouseX = event.x();
		double mouseY = event.y();
		int button = event.button();
		double x = mouseX - leftPos;
		double y = mouseY - topPos;
		if (pressingSeal && button == 0) return true;
		pressingSeal = button == 0 && EnvelopeLayout.SEAL.contains(x, y);
		editing = button == 0 && canEdit(x, y);
		if (clicks.press(Util.getMillis(), pressingSeal && ready())) {
			ClientPacketDistributor.sendToServer(new SealEnvelopePayload(menu.containerId, wish.getValue()));
		}
		if (editing) {
			setFocused(wish);
			wish.placeCursor(mouseX, mouseY, false);
			return true;
		}
		setFocused(null);
		if (EnvelopeLayout.SEAL.contains(x, y)) return true;
		return super.mouseClicked(event, doubleClick);
	}

	private void track(double x, double y) {
		if (!EnvelopeLayout.SEAL.contains(x - leftPos, y - topPos) || !minecraft.isWindowActive()) {
			clicks.cancel();
		}
	}

	@Override
	public void mouseMoved(double x, double y) {
		track(x, y);
		super.mouseMoved(x, y);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		double mouseX = event.x();
		double mouseY = event.y();
		track(mouseX, mouseY);
		if (editing) {
			wish.placeCursor(mouseX, mouseY, true);
		}
		return editing || pressingSeal || super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		track(event.x(), event.y());
		if (editing || pressingSeal) {
			editing = false;
			pressingSeal = false;
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();
		clicks.cancel();
		if (wish.isFocused() && key != GLFW.GLFW_KEY_ESCAPE) {
			wish.keyPressed(event);
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {}

	@Override
	protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		super.extractTooltip(graphics, mouseX, mouseY);
		if (EnvelopeLayout.SEAL.contains(mouseX - leftPos, mouseY - topPos)) {
			graphics.setTooltipForNextFrame(font, Component.translatable("screen.yearecho.envelope.seal"), mouseX, mouseY);
		}
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(graphics, mouseX, mouseY, partialTick);
		track(mouseX, mouseY);
		var texture = YearEcho.id("textures/gui/red_envelope.png");
		graphics.blit(RenderPipelines.GUI_TEXTURED, texture, leftPos, topPos, 0, 0, imageWidth, imageHeight, EnvelopeLayout.ATLAS, EnvelopeLayout.ATLAS);
		var seal = EnvelopeLayout.SEAL;
		boolean hover = seal.contains(mouseX - leftPos, mouseY - topPos);
		graphics.blit(RenderPipelines.GUI_TEXTURED, texture, leftPos + seal.x(), topPos + seal.y(), hover ? 196 : 177, 200,
				seal.width(), seal.height(), EnvelopeLayout.ATLAS, EnvelopeLayout.ATLAS);
		wish.drawWish(graphics);
	}
}
