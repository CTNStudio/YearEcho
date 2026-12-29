package top.ctnstudio.yearecho.client.gui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import top.ctnstudio.yearecho.world.menu.EnvelopeLayout;
import top.ctnstudio.yearecho.world.menu.RedEnvelopeMenu;

/** 保留原版字符输入、粘贴与选区操作。绘制区域独立于上方重叠的礼格。 */
final class EnvelopeWishBox extends EditBox {
	private final Font face;
	private int anchor;
	private boolean selectDefault;

	EnvelopeWishBox(Font font, int left, int top, String previous) {
		super(font, left + EnvelopeLayout.WISH.x(), top + EnvelopeLayout.WISH.y(),
				EnvelopeLayout.WISH.width(), EnvelopeLayout.WISH.height(), Component.translatable("screen.yearecho.envelope.wish"));
		face = font;
		setBordered(false);
		setMaxLength(RedEnvelopeMenu.MAX_WISH);
		selectDefault = previous == null;
		setValue(selectDefault ? Component.translatable("screen.yearecho.envelope.wish_0").getString() : previous);
	}

	@Override
	public void setHighlightPos(int position) {
		super.setHighlightPos(position);
		anchor = Math.max(0, Math.min(position, getValue().length()));
	}

	/** 至多显示两行，长文字跟随光标滚动。用字体实际字宽分行，保留空格和 UTF-16 光标索引。 */
	private List<String> rows() {
		List<String> lines = new ArrayList<>();
		String rest = getValue();
		do {
			String line = face.plainSubstrByWidth(rest, EnvelopeLayout.WISH.width() - 1);
			if (line.isEmpty() && !rest.isEmpty()) {
				line = rest.substring(0, rest.offsetByCodePoints(0, 1));
			}
			lines.add(line);
			rest = rest.substring(line.length());
		} while (!rest.isEmpty());
		return lines;
	}

	private int firstRow(List<String> rows) {
		if (!isFocused()) return 0;
		int cursor = getCursorPosition();
		int index = 0;
		while (index + 1 < rows.size() && cursor > rows.get(index).length()) {
			cursor -= rows.get(index++).length();
		}
		return Math.max(0, index - 1);
	}

	private int startY(int count) {
		return getY() + (EnvelopeLayout.WISH.height() - Math.min(2, count) * face.lineHeight) / 2;
	}

	private int startX(String line) {
		return getX() + (EnvelopeLayout.WISH.width() - face.width(line)) / 2;
	}

	void placeCursor(double mouseX, double mouseY, boolean drag) {
		if (selectDefault && !drag) {
			selectDefault = false;
			setCursorPosition(getValue().length());
			setHighlightPos(0);
			return;
		}
		List<String> lines = rows();
		int index = firstRow(lines);
		if (index + 1 < lines.size() && mouseY >= startY(lines.size()) + face.lineHeight) {
			index++;
		}
		int offset = 0;
		for (int row = 0; row < index; row++) {
			offset += lines.get(row).length();
		}
		String line = lines.get(index);
		int width = Math.max(0, (int) mouseX - startX(line));
		int cursor = offset + face.plainSubstrByWidth(line, width).length();
		setCursorPosition(cursor);
		if (!drag) {
			setHighlightPos(cursor);
		}
	}

	void drawWish(GuiGraphicsExtractor graphics) {
		List<String> lines = rows();
		int y = startY(lines.size());
		int offset = 0;
		int first = firstRow(lines);
		int cursor = getCursorPosition();
		graphics.enableScissor(getX(), getY() + 6, getX() + EnvelopeLayout.WISH.width(), getY() + EnvelopeLayout.WISH.height());
		for (int index = 0; index < Math.min(first + 2, lines.size()); index++) {
			String line = lines.get(index);
			int end = offset + line.length();
			if (index >= first) {
				int x = startX(line);
				int from = Math.max(offset, Math.min(cursor, anchor));
				int to = Math.min(end, Math.max(cursor, anchor));
				if (isFocused() && from < to) {
					graphics.fill(x + face.width(line.substring(0, from - offset)), y,
							x + face.width(line.substring(0, to - offset)), y + face.lineHeight, 0xff632434);
				}
				graphics.text(face, line, x, y, EnvelopeLayout.GOLD, false);
				if (isFocused() && cursor <= end && (cursor > offset || index == 0)) {
					int caret = x + face.width(line.substring(0, cursor - offset));
					graphics.fill(caret, y, caret + 1, y + face.lineHeight, EnvelopeLayout.GOLD);
				}
				y += face.lineHeight;
			}
			offset = end;
		}
		graphics.disableScissor();
	}

	/** 已封红包只有持有者从菜单获得署名与祝词。长署名及超高文字等比缩小，避免越界。 */
	static void drawText(GuiGraphicsExtractor graphics, Font font, EnvelopeLayout.Box box, int left, int top,
			String text, boolean signature) {
		if (text.isEmpty()) return;
		Component literal = Component.literal(text);
		List<FormattedCharSequence> lines = signature ? List.of(literal.getVisualOrderText()) : font.split(literal, box.width());
		if (lines.isEmpty()) return;
		int widest = lines.stream().mapToInt(font::width).max().orElse(1);
		int height = lines.size() * font.lineHeight;
		float scale = Math.min(1.0F, Math.min((float) box.width() / Math.max(widest, 1), (float) box.height() / height));
		int x = left + box.x();
		int y = top + box.y();
		graphics.enableScissor(x, y, x + box.width(), y + box.height());
		var pose = graphics.pose();
		pose.pushMatrix();
		pose.translate(x + box.width() / 2.0F, y + (signature ? (box.height() - height * scale) / 2 : 0));
		pose.scale(scale, scale);
		int row = 0;
		for (FormattedCharSequence line : lines) {
			graphics.text(font, line, -font.width(line) / 2, row, EnvelopeLayout.GOLD, false);
			row += font.lineHeight;
		}
		pose.popMatrix();
		graphics.disableScissor();
	}
}
