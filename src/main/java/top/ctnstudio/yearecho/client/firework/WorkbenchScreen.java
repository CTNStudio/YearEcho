package top.ctnstudio.yearecho.client.firework;

import top.ctnstudio.yearecho.client.gui.FestivalWidgets.Tile;
import top.ctnstudio.yearecho.client.gui.FestivalWidgets;
import top.ctnstudio.yearecho.common.firework.WorkbenchCost;
import top.ctnstudio.yearecho.common.firework.WorkshopSupply;
import top.ctnstudio.yearecho.api.firework.FireworkCanvas;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.world.item.firecracker.FirecrackerChainItem;
import top.ctnstudio.yearecho.client.decoration.CrackerPreview;
import net.minecraft.ChatFormatting;
import java.nio.file.Path;
import java.nio.file.Files;
import java.io.IOException;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import top.ctnstudio.yearecho.world.menu.WorkbenchMenu;
import top.ctnstudio.yearecho.common.firework.CrackerProgram;
import top.ctnstudio.yearecho.common.firework.WorkbenchOrder;
import top.ctnstudio.yearecho.common.firework.WorkbenchRules;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import top.ctnstudio.yearecho.api.firework.BloomPattern;
import top.ctnstudio.yearecho.api.firework.FireworkProgram;
import top.ctnstudio.yearecho.api.firework.FireworkProgram.Shot;
import top.ctnstudio.yearecho.api.firework.FireworkProgram.Shape;
import top.ctnstudio.yearecho.common.firework.ShowItems;
import top.ctnstudio.yearecho.common.firework.ShowPayload;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class WorkbenchScreen extends AbstractContainerScreen<WorkbenchMenu> {
	private static final Path PRESET_PATH = Minecraft.getInstance().gameDirectory.toPath().resolve("config/yearecho/salvo.txt");
	private FireworkProgram saved;
	private static final Shape[] PRESETS = {Shape.PEONY, Shape.GOLD_WILLOW, Shape.DOUBLE_PEONY, Shape.GLITTER_WILLOW, Shape.SATURN, Shape.HEART};
	private static final int[] PALETTE = {0xe12329, 0xffbe32, 0x1ba8ff, 0x58dfce, 0x9a72ff, 0xff4683};
	private final Inventory inventory;
	private int revision;
	private int materialPage;
	private int parameterPage;
	private boolean quick;
	private CrackerProgram cracker;
	private CrackerProgram baseline;
	private int copied = -1;
	private int first;
	private int angle;
	private CrackerPreview model;
	private boolean explosive;
	private WorkbenchRules prices;
	private String lastOrder = "";
	private WorkbenchOrder quote;
	private final List<Shot> slots = new ArrayList<>();
	private FireworkProgram initial;
	private final int[] values = new int[13];
	private int selected;
	private int colorTab;
	private int dragging = -1;
	private int fuse;
	private int interval;
	private long pattern;
	private int product;
	private int batches = 1;
	private CanvasEditor editor;
	private boolean naming;
	private String blueprintName = "";
	private long playing;
	private int playingIndex;
	private Shot copy;
	private Shot preview;


	public WorkbenchScreen(WorkbenchMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 318, 234);
		this.inventory = inventory;
		resetInput();
		try {
			if (Files.isRegularFile(PRESET_PATH) && Files.size(PRESET_PATH) <= FireworkProgram.MAX_LENGTH) {
				saved = FireworkProgram.decode(Files.readString(PRESET_PATH));
			}
		} catch (IOException failure) {
			reportPresetError();
		}
	}

	private ItemStack baseItem() {
		var input = menu.getSlot(0).getItem();
		return input.isEmpty() ? WorkshopSupply.product(product, batches) : input;
	}

	private void resetInput() {
		ItemStack stack = menu.getSlot(0).getItem().isEmpty() ? WorkshopSupply.product(inventory, product, batches) : baseItem();
		naming = false;
		editor = null;
		playing = 0;
		revision = menu.revision();
		quote = null;
		lastOrder = "";
		model = null;
		materialPage = 0;
		parameterPage = 0;
		tab = 0;
		selected = 0;
		first = 0;
		dragging = -1;
		drawing = false;
		frozen = false;
		noticeTicks = 0;
		start = System.nanoTime();
		slots.clear();
		cracker = CrackerProgram.capacity(stack) > 0 ? CrackerProgram.original(stack) : null;
		baseline = cracker;
		if (cracker != null) {
			first = cracker.sequence().length() > 2 ? FirecrackerChainItem.popped(stack) : 0;
			selected = first;
		}
		initial = ShowItems.count(stack) > 0 ? WorkbenchOrder.original(stack) : new FireworkProgram(1, 20, List.of(Shot.festival()));
		var plan = FireworkProgram.decode(ShowItems.data(menu.blueprint()));
		if (plan != null && menu.getSlot(0).getItem().isEmpty() && (cracker != null || plan.shots().size() != initial.shots().size())) {
			product = switch (plan.shots().size()) {
				case 4 -> 1;
				case 8 -> 2;
				case 1 -> 3;
				default -> 0;
			};
			batches = 1;
			cracker = null;
			baseline = null;
			initial = WorkbenchOrder.original(WorkshopSupply.product(inventory, product, batches));
		}
		if (plan != null && cracker == null && plan.shots().size() == initial.shots().size()) {
			slots.addAll(plan.shots());
		} else {
			slots.addAll(initial.shots());
		}
		fuse = plan != null && plan.shots().size() == slots.size() ? plan.fuse() : initial.fuse();
		interval = plan != null && plan.shots().size() == slots.size() ? plan.interval() : initial.interval();
		load(slots.get(0));
		shapePage = values[0] / 9;
		if (ShowItems.count(stack) == 6) {
			fuse = 16;
			interval = 20;
		}
	}

	private void reportPresetError() {
		var player = Minecraft.getInstance().player;
		if (player != null) { player.sendSystemMessage(Component.translatable("show.yearecho.save_failed").withStyle(ChatFormatting.RED)); }
	}

	private void store() {
		if (new FireworkProgram(fuse, interval, slots).encode().length() > FireworkProgram.MAX_LENGTH) {
			reportPresetError();
			return;
		}
		var program = new FireworkProgram(fuse, interval, slots);
		try {
			Files.createDirectories(PRESET_PATH.getParent());
			Files.writeString(PRESET_PATH, program.encode());
			saved = program;
			notifyUser("stored");
		} catch (IOException failure) {
			reportPresetError();
		}
	}

	private void load(Shot shot) {
		values[0] = shot.shape().ordinal();
		values[1] = shot.primary();
		values[2] = shot.secondary();
		values[3] = shot.fade();
		values[4] = shot.trail() ? 1 : 0;
		values[5] = shot.flicker() ? 1 : 0;
		values[6] = shot.flight();
		values[7] = shot.speed();
		values[8] = shot.size();
		values[9] = shot.density();
		values[10] = shot.duration();
		values[11] = shot.trigger().ordinal();
		values[12] = shot.action().ordinal();
		pattern = shot.pattern();
		preview = shot;
		slots.set(selected, shot);
	}

	private void update() {
		load(new Shot(Shape.values()[values[0]], values[1], values[2], values[3], values[4] == 1, values[5] == 1,
				values[6], values[7], values[8], values[9], values[10], FireworkProgram.Trigger.values()[values[11]],
				FireworkProgram.Action.values()[values[12]], pattern,
				values[0] == Shape.CUSTOM.ordinal() ? preview.canvas() : FireworkCanvas.EMPTY, false).editedFrom(preview));
	}

	private String canvasLabel(String key, String fallback) {
		return Component.translatableWithFallback("show.yearecho.canvas_" + key, fallback).getString();
	}

	private String label(String key) { return Component.translatable("show.yearecho." + key).getString(); }
	private String shape(Shape type) { return label("shape." + type.name().toLowerCase(Locale.ROOT)); }
	private static final int[] SWATCHES = {0xff4d45, 0xff982f, 0xffd740, 0xa3e151, 0x25bc8a, 0x4fd1f9,
			0x387bff, 0x7253eb, 0xbd63ff, 0xff75ba, 0xffffff, 0x9ea7ba};
	private final List<Control> controls = new ArrayList<>();
	private int tab;
	private int shapePage;
	private int sliderStart;
	private int sliderWidth;
	private int mouseLeft;
	private int mouseTop;
	private int noticeTicks;
	private String notice = "";
	private String hint = "";
	private boolean drawing;
	private boolean erasing;
	private boolean frozen;
	private double stopped;
	private long start = System.nanoTime();



	private int panelWidth() { return imageWidth; }
	private int panelHeight() { return imageHeight; }
	private int left() { return leftPos; }
	private int top() { return topPos; }
	private int divider() { return panelWidth() * 39 / 100; }
	private int bottom() { return 117; }
	private int previewSize() { return 76; }
	private int previewLeft() { return 7 + (divider() - 10 - previewSize()) / 2; }
	private int previewTop() { return 17; }

	@Override
	public boolean isPauseScreen() { return false; }

	@Override
	protected void containerTick() {
		if (noticeTicks > 0) { noticeTicks--; }
	}

	private void notifyUser(String key) {
		notice = label(key);
		noticeTicks = 50;
	}

	private void text(GuiGraphicsExtractor graphics, String value, int across, int down, int span, int color, boolean centered) {
		String fit = font.plainSubstrByWidth(value, Math.max(0, span));
		int offset = centered ? (span - font.width(fit)) / 2 : 0;
		graphics.text(font, fit, left() + across + offset, top() + down, color, color == FestivalWidgets.WHITE);
	}

	private void tile(GuiGraphicsExtractor graphics, Tile style, int across, int down, int span, int rows) {
		FestivalWidgets.draw(graphics, style, left() + across, top() + down, span, rows);
	}

	private void button(GuiGraphicsExtractor graphics, int across, int down, int span, int rows, String title, boolean chosen, Runnable action) {
		var control = new Control(across, down, span, rows, -1, action);
		boolean hover = control.contains(mouseLeft, mouseTop);
		if (action != null) { controls.add(control); }
		if (hover && font.width(title) > span - 6) { hint = title; }
		FestivalWidgets.button(graphics, left() + across, top() + down, span, rows, action != null, chosen, hover);
		text(graphics, title, across + 3, down + (rows - 8) / 2, span - 6, action == null ? 0xffa0a0a0 : FestivalWidgets.WHITE, true);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(graphics, mouseX, mouseY, partialTick);
		if (revision != menu.revision()) {
			resetInput();
		}
		mouseLeft = mouseX - left();
		mouseTop = mouseY - top();
		controls.clear();
		hint = "";
		int span = panelWidth();
		int right = divider() + 4;
		int space = span - right - 7;
		graphics.fill(0, 0, width, height, 0x86000000);
		tile(graphics, Tile.PANEL, 0, 0, span, panelHeight());
		if (editor != null || naming) {
			for (var slot : menu.slots) {
				tile(graphics, Tile.SLOT, slot.x - 1, slot.y - 1, 18, 18);
			}
			editorPanel(graphics);
			return;
		}
		advancePreview();
		productControls(graphics);
		String caption = cracker != null ? baseItem().getHoverName().getString() : label("shot") + " " + (selected + 1) + " / " + slots.size() + "   " + shape(preview.shape());
		text(graphics, noticeTicks > 0 ? notice : caption, right, 6, space - 22, FestivalWidgets.INK, false);
		button(graphics, span - 22, 3, 15, 13, "×", false, this::onClose);
		for (int index = 0; index < 4; index++) {
			int page = index;
			button(graphics, right + index * space / 4, 17, space / 4 - 1, 16, label((cracker == null ? "page" : "cracker") + index), tab == index, () -> {
				tab = page;
				shapePage = values[0] / 9;
			});
		}
		if (cracker != null) {
			crackers(graphics, right, space);
		} else {
			drawPreview(graphics);
			switch (tab) {
				case 0 -> shapes(graphics, right, space);
				case 1 -> colors(graphics, right, space);
				case 2 -> parameters(graphics, right, space);
				case 3 -> presets(graphics, right, space);
			}
			sequence(graphics);
		}
		materials(graphics);
		if (!hint.isEmpty()) { graphics.setTooltipForNextFrame(font, Component.literal(hint), mouseX, mouseY); }
	}

	private void advancePreview() {
		if (playing != 0 && System.nanoTime() - playing >= interval * 50_000_000L) {
			if (++playingIndex < slots.size()) {
				select(playingIndex);
				start = playing = System.nanoTime();
			} else {
				playing = 0;
			}
		}
	}

	private void productControls(GuiGraphicsExtractor graphics) {
		if (menu.getSlot(0).getItem().isEmpty()) {
			button(graphics, 6, 3, 76, 13, baseItem().getHoverName().getString(), false, () -> {
				product = (product + 1) % WorkshopSupply.TYPES;
				batches = 1;
				resetInput();
			});
			button(graphics, 83, 3, 13, 13, "-", false, batches > 1 ? () -> batches-- : null);
			text(graphics, Integer.toString(batches), 96, 6, 14, FestivalWidgets.INK, true);
			var next = WorkshopSupply.product(product, batches + 1);
			button(graphics, 110, 3, 13, 13, "+", false, next.getCount() <= next.getMaxStackSize() ? () -> batches++ : null);
		} else {
			text(graphics, title.getString(), 8, 6, divider() - 8, FestivalWidgets.INK, false);
		}
	}

	private double phase() {
		return frozen ? stopped : ((System.nanoTime() - start) / 50_000_000.0 % preview.duration()) / preview.duration();
	}

	private void drawPreview(GuiGraphicsExtractor graphics) {
		int side = previewSize();
		int originX = left() + previewLeft();
		int originY = top() + previewTop();
		FestivalWidgets.sky(graphics, left() + 7, originY, divider() - 10, side);
		boolean grid = preview.shape() == Shape.CUSTOM && tab == 0 && preview.canvas().encode().isEmpty();
		if (grid) { drawPattern(graphics, originX, originY, side); } else { drawBloom(graphics, originX, originY, side); }
		drawPlayback(graphics, grid);
	}

	private void drawPattern(GuiGraphicsExtractor graphics, int originX, int originY, int side) {
		int step = (side - 8) / 8;
		int inset = (side - 8 * step) / 2;
		for (int bit = 0; bit < 64; bit++) {
			int east = originX + inset + bit % 8 * step;
			int south = originY + inset + bit / 8 * step;
			int tint = (pattern & 1L << bit) == 0 ? 0xff424954 : 0xff000000 | preview.primary();
			graphics.fill(east, south, east + step - 1, south + step - 1, tint);
		}
	}

	private void drawBloom(GuiGraphicsExtractor graphics, int originX, int originY, int side) {
		double time = phase();
		graphics.enableScissor(originX + 2, originY + 2, originX + side - 2, originY + side - 2);
		for (int index = 0; index < Math.max(BloomPattern.pointCount(preview), preview.canvas().size()); index++) {
			if (!BloomPattern.visible(preview, index, time)) continue;
			for (int tail = preview.trail() ? 2 : 0; tail >= 0; tail--) {
				double moment = Math.max(0, time - tail * 0.04);
				var point = BloomPattern.point(preview, index, moment);
				double zoom = side / (20.0 + preview.size() * 1.6);
				int east = originX + side / 2 + (int)Math.round(point.x * zoom);
				int south = originY + side / 2 - (int)Math.round(point.y * zoom);
				int tint = BloomPattern.color(preview, index, moment);
				if (tail == 0) { graphics.fill(east - 1, south - 1, east + 2, south + 2, 0x44000000 | tint); }
				graphics.fill(east, south, east + 1, south + 1, (tail == 0 ? 0xff000000 : 0x80000000) | tint);
			}
		}
		graphics.disableScissor();
	}

	private void drawPlayback(GuiGraphicsExtractor graphics, boolean grid) {
		int span = divider() - 10;
		button(graphics, 7, bottom() - 23, span / 2 - 1, 18, label(grid ? "erase" : frozen ? "resume" : "pause"), false, () -> {
			if (grid) { pattern = 0; update(); }
			else {
				if (frozen) { start = System.nanoTime() - (long)(stopped * preview.duration() * 50_000_000); frozen = false; } else { stopped = phase(); frozen = true; }
			}
		});
		button(graphics, 7 + span / 2, bottom() - 23, span / 2, 18, label(grid ? "view" : "replay"), false, () -> {
			if (grid) { tab = 1; }
			start = System.nanoTime();
			frozen = false;
		});
	}

	private void shapes(GuiGraphicsExtractor graphics, int right, int span) {
		int height = 19;
		for (int index = 0; index < 9; index++) {
			int choice = index + shapePage * 9;
			if (choice >= Shape.values().length) break;
			button(graphics, right + index % 3 * span / 3, 36 + index / 3 * height, span / 3 - 2, height - 2,
					shape(Shape.values()[choice]), values[0] == choice, () -> {
						values[0] = choice;
						update();
						start = System.nanoTime();
					});
		}
		button(graphics, right, bottom() - 21, 28, 16, "<", false, shapePage > 0 ? () -> shapePage-- : null);
		text(graphics, (shapePage + 1) + " / 3", right + 30, bottom() - 17, span - 60, FestivalWidgets.INK, true);
		button(graphics, right + span - 29, bottom() - 21, 28, 16, ">", false, shapePage < 2 ? () -> shapePage++ : null);
	}

	private void colors(GuiGraphicsExtractor graphics, int right, int span) {
		for (int index = 0; index < 3; index++) {
			int choice = index;
			int column = right + index * span / 3;
			button(graphics, column, 35, span / 3 - 2, 13, label("color" + index), colorTab == index, () -> colorTab = choice);
			if (values[index + 1] >= 0) { graphics.fill(left() + column + 3, top() + 46, left() + column + span / 3 - 5, top() + 48, 0xff000000 | values[index + 1]); }
		}
		for (int index = 0; index < SWATCHES.length; index++) {
			int color = SWATCHES[index];
			int col = right + index * span / SWATCHES.length;
			int size = span / SWATCHES.length;
			var pick = new Control(col, 49, size, 10, -1, () -> { values[colorTab + 1] = color; update(); });
			controls.add(pick);
			tile(graphics, pick.contains(mouseLeft, mouseTop) ? Tile.FOCUS : Tile.SLOT, col, 49, size, 10);
			graphics.fill(left() + col + 2, top() + 51, left() + col + size - 2, top() + 57, 0xff000000 | color);
		}
		int spacing = 14;
		for (int row = 0; row < 3; row++) { slider(graphics, right, 60 + row * spacing, span, row); }
		button(graphics, right, 102, span / 2 - 1, 14, label("random"), false, () -> {
			values[colorTab + 1] = (int)(Math.random() * 0x1000000);
			update();
		});
		button(graphics, right + span / 2, 102, span / 2 - 1, 14, label("fade"), values[3] >= 0, () -> {
			values[3] = values[3] < 0 ? values[2] : -1;
			update();
		});
	}

	private void parameters(GuiGraphicsExtractor graphics, int right, int span) {
		int rows = slots.size() == 1 ? 6 : 7;
		int begin = parameterPage * 4;
		for (int row = begin; row < Math.min(rows, begin + 4); row++) {
			slider(graphics, right, 36 + (row - begin) * 14, span, row + 3);
		}
		button(graphics, right + span - 32, 92, 31, 23, (parameterPage + 1) + "/2", false,
				() -> parameterPage = 1 - parameterPage);
		span -= 34;
		for (int index = 0; index < 4; index++) {
			int key = index < 2 ? index + 4 : index + 9;
			String caption = label(switch (index) { case 0 -> "trail"; case 1 -> "twinkle"; case 2 -> "trigger" + values[key]; default -> "action" + values[key]; });
			button(graphics, right + index % 2 * span / 2, 91 + index / 2 * 13, span / 2 - 2, 12,
					caption, index < 2 && values[key] == 1, () -> {
						values[key] = (values[key] + 1) % (key < 6 ? 2 : 3);
						update();
					});
		}
	}

	private void slider(GuiGraphicsExtractor graphics, int right, int down, int span, int row) {
		int value = number(row);
		int nameWidth = row < 3 ? 12 : Math.min(64, span / 3);
		String title = row < 3 ? "RGB".substring(row, row + 1) : label("param" + row);
		String display = row == 4 || row == 5 ? String.format(Locale.ROOT, "%.1f", value / 10.0) : Integer.toString(value);
		text(graphics, title, right, down + 3, nameWidth, FestivalWidgets.INK, false);
		int track = right + nameWidth + 15;
		int length = span - nameWidth - 58;
		tile(graphics, Tile.TRACK, track, down, length, 13);
		int offset = (length - 7) * (value - WorkbenchParameters.min(row)) / (WorkbenchParameters.max(row) - WorkbenchParameters.min(row));
		tile(graphics, dragging == row ? Tile.FOCUS : Tile.KNOB, track + offset, down, 7, 13);
		text(graphics, display, right + span - 28, down + 3, 28, FestivalWidgets.INK, true);
		button(graphics, track - 15, down, 14, 13, "−", false, value > WorkbenchParameters.min(row) ? () -> slide(row, number(row) - 1) : null);
		button(graphics, track + length + 1, down, 14, 13, "+", false, value < WorkbenchParameters.max(row) ? () -> slide(row, number(row) + 1) : null);
		controls.add(new Control(track, down, length, 13, row, () -> {
			dragging = row;
			sliderStart = track + 3;
			sliderWidth = length - 7;
			drag(mouseLeft);
		}));
	}

	private void presets(GuiGraphicsExtractor graphics, int right, int span) {
		int spacing = 18;
		for (int index = 0; index < PRESETS.length; index++) {
			int choice = index;
			int col = right + index % 2 * span / 2;
			int row = 36 + index / 2 * spacing;
			button(graphics, col, row, span / 2 - 2, spacing - 3, shape(PRESETS[index]), preview.shape() == PRESETS[index], () -> {
				load(Shot.festival());
				values[0] = PRESETS[choice].ordinal();
				values[1] = PALETTE[choice];
				values[2] = PALETTE[(choice + 1) % PALETTE.length];
				values[5] = choice == 3 ? 1 : 0;
				shapePage = values[0] / 9;
				update();
			});
			graphics.fill(left() + col + 4, top() + row + 4, left() + col + 8, top() + row + spacing - 7, 0xff000000 | PALETTE[index]);
		}
		button(graphics, right, bottom() - 26, span / 2 - 2, 21, label("store"), false, this::store);
		button(graphics, right + span / 2, bottom() - 26, span / 2 - 2, 21, label("recall"), false,
				saved == null ? null : () -> { restore(saved); notifyUser("loaded"); });
	}

	private void restore(FireworkProgram program) {
		fuse = program.fuse();
		interval = program.interval();
		for (int index = 0; index < slots.size(); index++) { slots.set(index, program.shot(index)); }
		load(slots.get(selected));
		shapePage = values[0] / 9;
	}

	private void sequence(GuiGraphicsExtractor graphics) {
		int count = cracker == null ? slots.size() : cracker.sequence().length() / 2;
		shotButtons(graphics, count);
		button(graphics, 143, 118, 14, 18, "<", false, selected > first ? () -> move(-1) : null);
		button(graphics, 158, 118, 14, 18, ">", false, selected + 1 < count ? () -> move(1) : null);
		button(graphics, 173, 118, 31, 18, label("copy"), false, () -> {
			if (cracker == null) {
				copy = preview;
			} else {
				copied = cracker.value(selected);
			}
			notifyUser("copied");
		});
		boolean available = cracker == null ? copy != null : copied >= 0;
		button(graphics, 205, 118, 31, 18, label("paste"), false, !available ? null : () -> {
			if (cracker == null) {
				load(copy);
				shapePage = values[0] / 9;
			} else {
				cracker = cracker.change(selected, copied);
			}
		});
		button(graphics, 237, 118, 31, 18, label("reset"), false, () -> {
			if (cracker == null) {
				restore(initial);
			} else {
				cracker = baseline;
			}
		});
		button(graphics, 269, 118, 43, 18, label("all"), false, count == 1 ? null : () -> {
			if (cracker == null) {
				Collections.fill(slots, preview);
			} else {
				int value = cracker.value(selected);
				for (int index = first; index < count; index++) {
					cracker = cracker.change(index, value);
				}
			}
			notifyUser("filled");
		});
	}

	private void shotButtons(GuiGraphicsExtractor graphics, int count) {
		int begin = selected / 8 * 8;
		for (int index = begin; index < Math.min(count, begin + 8); index++) {
			int target = index;
			int x = 6 + (index - begin) * 17;
			button(graphics, x, 118, 17, 18, Integer.toString(index + 1), selected == index,
					index < first ? null : () -> select(target));
			int color = cracker == null ? slots.get(index).primary() : paperColor(cracker.value(index));
			if (cracker == null && slots.size() == 6) {
				var shot = slots.get(index);
				int length = Math.max(shot.density(), shot.canvas().size());
				for (int point = 0; point < length; point += Math.max(1, length / 160)) {
					if (!BloomPattern.visible(shot, point, 0.75)) continue;
					var dot = BloomPattern.point(shot, point, 0.75);
					int col = left() + x + 8 + (int) Math.round(dot.x * 5 / shot.size());
					int row = top() + 126 - (int) Math.round(dot.y * 5 / shot.size());
					graphics.fill(col, row, col + 1, row + 1, 0xff000000 | BloomPattern.color(shot, point, 0.75));
				}
			}
			graphics.fill(left() + x + 2, top() + 132, left() + x + 15, top() + 135, 0xff000000 | color);
		}
	}

	private void select(int target) {
		selected = target;
		if (cracker == null) {
			load(slots.get(target));
			shapePage = values[0] / 9;
		}
	}

	private void move(int direction) {
		int target = selected + direction;
		if (cracker == null) {
			Collections.swap(slots, selected, target);
		} else {
			cracker = cracker.change(selected, cracker.value(target)).change(target, cracker.value(selected));
		}
		selected = target;
	}

	private int paperColor(int value) {
		return (value & 31) == 0 ? 0xbb2020 : WorkbenchCost.color((value & 31) - 1);
	}

	private void crackers(GuiGraphicsExtractor graphics, int right, int span) {
		int value = cracker.value(selected);
		int count = cracker.sequence().length() / 2;
		crackerPreview(graphics, value);
		switch (tab) {
			case 0 -> wrapperColors(graphics, right, span, value);
			case 1 -> crackerEffects(graphics, right, span, value);
			case 2 -> strength(graphics, right, span);
			case 3 -> crackerPresets(graphics, right, span);
		}
		if (count > 8) {
			button(graphics, right, 98, 27, 16, "<", false, selected / 8 > first / 8 ? () -> select(Math.max(first, selected - 8)) : null);
			text(graphics, (selected + 1) + " / " + count, right + 28, 102, span - 56, FestivalWidgets.INK, true);
			button(graphics, right + span - 27, 98, 27, 16, ">", false, selected + 8 < count ? () -> select(selected + 8) : null);
		}
		sequence(graphics);
	}

	private void crackerPreview(GuiGraphicsExtractor graphics, int value) {
		FestivalWidgets.sky(graphics, left() + 7, top() + 17, divider() - 10, 76);
		int center = left() + divider() / 2;
		int y = top() + 55;
		if (explosive) {
			double time = phase();
			for (int i = 0; i < 28 + cracker.power() * 10; i++) {
				double radius = time * (10 + i % 19 + cracker.power() * 2);
				int x = center + (int) (Math.cos(i * 2.4) * radius);
				int down = y + (int) (Math.sin(i * 2.4) * radius + time * time * 3);
				graphics.fill(x, down, x + 2, down + 2, 0xff000000 | previewSpark(value, i, time));
			}
		} else {
			if (model == null) {
				model = new CrackerPreview(Minecraft.getInstance().getResourceManager(), baseItem());
			}
			model.render(graphics, cracker, angle, center, y);
		}
		button(graphics, 7, 96, 35, 17, "↻", false, () -> angle = (angle + 45) % 360);
		button(graphics, 44, 96, 74, 17, label(explosive ? "model" : "explode"), false, () -> {
			explosive = !explosive;
			start = System.nanoTime();
		});
	}

	private int previewSpark(int value, int index, double time) {
		if (index % 3 != 0) return paperColor(value);

		return switch (value >> 5) {
			case 1 -> ((int) (time * 16) + index) % 2 == 0 ? 0xffffff : 0xaccdff;
			case 2 -> 0xffd447;
			case 3 -> WorkbenchCost.color((index + (int) (time * 6)) % 16);
			default -> cracker.power() == 0 ? 0xffce59 : 0xff8028;
		};
	}

	private void wrapperColors(GuiGraphicsExtractor graphics, int right, int span, int value) {
		for (int index = 0; index < 16; index++) {
			int dye = index;
			int x = right + index % 8 * 22;
			int down = 38 + index / 8 * 22;
			button(graphics, x, down, 21, 21, "", (value & 31) == dye + 1,
					() -> cracker = cracker.recolor(selected, dye + 1));
			graphics.fill(left() + x + 4, top() + down + 4, left() + x + 17, top() + down + 17,
					0xff000000 | WorkbenchCost.color(dye));
		}
		button(graphics, right, 82, span, 14, label("plain"), false, () -> cracker = cracker.recolor(selected, 0));
	}

	private void crackerEffects(GuiGraphicsExtractor graphics, int right, int span, int value) {
		for (int index = 0; index < 4; index++) {
			int effect = index;
			button(graphics, right + index % 2 * span / 2, 40 + index / 2 * 24, span / 2 - 2, 21,
					label("effect" + index), value >> 5 == index, () -> cracker = cracker.effect(selected, effect));
		}
	}

	private void strength(GuiGraphicsExtractor graphics, int right, int span) {
		boolean large = baseItem().is(YearEchoItems.FIRECRACKER_LARGE.get());
		text(graphics, label(large ? "power" : "noPower"), right, 43, span, FestivalWidgets.INK, true);
		for (int index = 0; index <= 4; index++) {
			int power = index;
			button(graphics, right + index * span / 5, 62, span / 5 - 2, 19, Integer.toString(index),
					cracker.power() == index, large ? () -> cracker = new CrackerProgram(power, cracker.sequence()) : null);
		}
	}

	private void crackerPresets(GuiGraphicsExtractor graphics, int right, int span) {
		for (int index = 0; index < 3; index++) {
			int style = index;
			button(graphics, right, 37 + 19 * index, span, 17, label("plan" + index), false, () -> cracker = cracker.preset(first, style));
		}
	}

	private void editorPanel(GuiGraphicsExtractor graphics) {
		if (naming) {
			text(graphics, canvasLabel("name", "图纸名称"), 12, 15, 280, FestivalWidgets.INK, false);
			text(graphics, blueprintName + "_", 12, 36, 296, FestivalWidgets.INK, false);
			String data = "save:" + blueprintName + ":" + new FireworkProgram(fuse, interval, slots).encode();
			boolean fits = data.length() <= FireworkProgram.MAX_LENGTH;
			text(graphics, fits ? canvasLabel("cost", "保存消耗 1 张纸，原物及原图保留") : canvasLabel("limit", "图案超限，请减少笔画或颜色"), 12, 58, 296, FestivalWidgets.INK, false);
			button(graphics, 12, 80, 100, 18, Component.translatable("gui.cancel").getString(), false, () -> naming = false);
			button(graphics, 120, 80, 100, 18, Component.translatable("gui.done").getString(), false, !fits || blueprintName.isBlank() ? null : () -> {
				ClientPacketDistributor.sendToServer(new ShowPayload(menu.containerId, revision, false, data));
				naming = false;
			});
			return;
		}
		int x = left() + 6;
		int y = top() + 6;
		graphics.fill(x, y, x + 128, y + 128, 0xff15223b);
		for (int i = 0; i < editor.pixels.length; i++) {
			int ink = editor.pixels[i];
			if (ink == 0) continue;
			int col = x + i % 128;
			int row = y + i / 128;
			graphics.fill(col, row, col + 1, row + 1, 0xff000000 | WorkbenchCost.color(ink - 1));
		}
		for (int i = 0; i < 16; i++) {
			int dye = i;
			int col = 140 + i % 8 * 21;
			int row = 5 + i / 8 * 17;
			button(graphics, col, row, 20, 16, "", editor.ink == i + 1, () -> editor.ink = dye + 1);
			graphics.fill(left() + col + 4, top() + row + 4, left() + col + 16, top() + row + 12,
					0xff000000 | WorkbenchCost.color(i));
		}
		button(graphics, 140, 41, 84, 15, canvasLabel("pen", "画笔 ") + editor.brush, false, () -> editor.brush = editor.brush == 7 ? 1 : editor.brush + 2);
		button(graphics, 225, 41, 82, 15, canvasLabel("clear", "清空"), false, () -> Arrays.fill(editor.pixels, (byte) 0));
		text(graphics, canvasLabel("text", "文字 ") + editor.text + "_", 140, 60, 167, FestivalWidgets.INK, false);
		String[] titles = {canvasLabel("h", "横排"), canvasLabel("v", "竖排"), canvasLabel("box", "方阵"), canvasLabel("shots", "逐发")};
		for (int i = 0; i < titles.length; i++) {
			int layout = i;
			boolean valid = !editor.text.isBlank() && (i < 3 || editor.text.codePointCount(0, editor.text.length()) <= slots.size());
			button(graphics, 140 + i * 42, 74, 41, 16, titles[i], false, valid ? () -> stamp(layout) : null);
		}
		text(graphics, canvasLabel("hint", "左绘右擦，直接键入文字"), 140, 95, 167, FestivalWidgets.INK, false);
		button(graphics, 140, 111, 82, 18, Component.translatable("gui.cancel").getString(), false, () -> editor = null);
		button(graphics, 224, 111, 83, 18, Component.translatable("gui.done").getString(), false, () -> {
			load(preview.painted(editor.snapshot()));
			editor = null;
			tab = 1;
		});
	}

	private void stamp(int layout) {
		if (layout != 3) {
			editor.stamp(editor.text, layout);
			return;
		}
		int index = 0;
		for (int code : editor.text.codePoints().toArray()) {
			editor.stamp(Character.toString(code), 0);
			slots.set(index, slots.get(index).painted(editor.snapshot()));
			index++;
		}
		selected = 0;
		load(slots.get(0));
		tab = 1;
		editor = null;
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (editor == null && !naming) return super.charTyped(event);
		String value = event.codepointAsString();
		if (value.equals(":") || value.chars().anyMatch(Character::isISOControl)) return true;
		if (naming && blueprintName.length() + value.length() <= 32) {
			blueprintName += value;
		}
		if (editor != null && editor.text.length() + value.length() <= 32) {
			editor.text += value;
		}
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (editor == null && !naming) return super.keyPressed(event);
		int key = event.key();
		if (key == 256) {
			editor = null;
			naming = false;
		} else {
			if (key == 259) {
				String value = naming ? blueprintName : editor.text;
				if (!value.isEmpty()) {
					value = value.substring(0, value.offsetByCodePoints(value.length(), -1));
				}
				if (naming) {
					blueprintName = value;
				} else {
					editor.text = value;
				}
			}
		}
		return true;
	}

	private void materials(GuiGraphicsExtractor graphics) {
		if (cracker == null) {
			button(graphics, 7, 138, 46, 13, "128×128", false, () -> editor = new CanvasEditor(preview));
			button(graphics, 54, 138, 53, 13, canvasLabel("save", "存图纸"), false, () -> naming = true);
			button(graphics, 108, 138, 55, 13, playing == 0 ? canvasLabel("all", "整套试放") : canvasLabel("stop", "停止"), playing != 0, () -> {
				if (playing != 0) {
					playing = 0;
					return;
				}
				playingIndex = 0;
				select(0);
				tab = 1;
				frozen = false;
				start = playing = System.nanoTime();
			});
		}
		text(graphics, label("materials"), 177, 141, 93, FestivalWidgets.INK, false);
		for (var slot : menu.slots) {
			tile(graphics, Tile.SLOT, slot.x - 1, slot.y - 1, 18, 18);
		}
		text(graphics, canvasLabel("plan", "图"), 181, 197, 14, FestivalWidgets.INK, true);
		text(graphics, canvasLabel("edit", "改"), 208, 197, 14, FestivalWidgets.INK, true);
		text(graphics, "→", 224, 212, 17, FestivalWidgets.INK, true);
		text(graphics, label("output"), 243, 212, 41, FestivalWidgets.INK, true);
		tile(graphics, Tile.SLOT, 287, 207, 18, 18);
		ItemStack stack = menu.getSlot(0).getItem();
		String plan = cracker == null ? new FireworkProgram(fuse, interval, slots).encode() : cracker.encode();
		String encoded = stack.isEmpty() ? "make:" + product + ":" + batches + ":" + plan : plan;
		if (encoded.length() > FireworkProgram.MAX_LENGTH) {
			text(graphics, canvasLabel("limit", "图案超限，请减少笔画或颜色"), 174, 170, 138, 0xffae1919, true);
			return;
		}
		if (stack.isEmpty() || !encoded.equals(lastOrder) || prices != WorkbenchRules.client()) {
			prices = WorkbenchRules.client();
			lastOrder = encoded;
			quote = WorkshopSupply.quote(inventory, stack, encoded, prices);
		}
		if (quote == null) {
			text(graphics, label("missing"), 174, 170, 138, 0xffae1919, true);
			return;
		}

		boolean enough = drawPrice(graphics);
		graphics.item(quote.result(), left() + 288, top() + 208);
		if (!enough) {
			graphics.fill(left() + 287, top() + 207, left() + 305, top() + 225, 0x77aa0000);
		}
		var result = new Control(286, 206, 20, 20, -1, () -> ClientPacketDistributor.sendToServer(new ShowPayload(menu.containerId, revision, quick, encoded)));
		if (result.contains(mouseLeft, mouseTop)) {
			hint = label(enough ? "claim" : "missing");
		}
		if (enough) {
			controls.add(result);
		}
	}

	private boolean drawPrice(GuiGraphicsExtractor graphics) {
		var entries = List.copyOf(quote.price().entrySet());
		int pages = (entries.size() + 3) / 4;
		if (pages > 1) {
			button(graphics, 268, 138, 19, 14, "<", false, materialPage > 0 ? () -> materialPage-- : null);
			button(graphics, 289, 138, 19, 14, ">", false, materialPage + 1 < pages ? () -> materialPage++ : null);
		}
		boolean creative = inventory.player.getAbilities().instabuild;
		boolean enough = creative || entries.stream().allMatch(e -> quote.owned(inventory, e.getKey()) >= e.getValue());
		for (int i = materialPage * 4; i < Math.min(entries.size(), materialPage * 4 + 4); i++) {
			var entry = entries.get(i);
			int x = 175 + i % 4 * 34;
			ItemStack material = new ItemStack(entry.getKey());
			int owned = quote.owned(inventory, entry.getKey());
			tile(graphics, Tile.SLOT, x + 8, 157, 18, 18);
			graphics.item(material, left() + x + 9, top() + 158);
			String ratio = (creative ? "∞" : Integer.toString(owned)) + "/" + entry.getValue();
			int ink = creative || owned >= entry.getValue() ? 0xff15621c : 0xffa81414;
			if (font.width(ratio) <= 34) {
				text(graphics, ratio, x, 178, 34, ink, true);
			} else {
				text(graphics, ratio.substring(0, ratio.indexOf('/')), x, 178, 34, ink, true);
				text(graphics, ratio.substring(ratio.indexOf('/')), x, 188, 34, ink, true);
			}
			if (mouseLeft >= x && mouseLeft < x + 34 && mouseTop >= 154 && mouseTop < 190) {
				hint = material.getHoverName().getString() + " " + ratio + " · " + label("inventorySource");
			}
		}
		if (entries.isEmpty()) {
			text(graphics, label("free"), 176, 171, 135, FestivalWidgets.INK, true);
		}
		return enough;
	}

	private int number(int row) {
		if (row < 3) return (Math.max(0, values[colorTab + 1]) >> (16 - row * 8)) & 255;
		return row == 8 ? fuse : row == 9 ? interval : values[row + 3];
	}

	private void slide(int row, int value) {
		int bounded = WorkbenchParameters.constrain(row, value);
		switch (row) {
			case 8 -> fuse = bounded;
			case 9 -> interval = bounded;
			default -> WorkbenchParameters.setShot(values, colorTab, row, bounded);
		}
		update();
	}

	private void drag(double across) {
		slide(dragging, WorkbenchParameters.min(dragging) + (int)Math.round((across - sliderStart) / sliderWidth * (WorkbenchParameters.max(dragging) - WorkbenchParameters.min(dragging))));
	}

	private boolean pixel(int across, int down) {
		if (editor != null) {
			if (across < 6 || across >= 134 || down < 6 || down >= 134) return false;
			editor.paint(across - 6, down - 6, erasing);
			return true;
		}
		if (naming || !preview.canvas().encode().isEmpty()) return false;
		if (tab != 0 || preview.shape() != Shape.CUSTOM) return false;
		int side = previewSize();
		int size = (side - 8) / 8;
		int inset = (side - size * 8) / 2;
		int east = across - previewLeft() - inset;
		int south = down - previewTop() - inset;
		if (east < 0 || south < 0 || east >= size * 8 || south >= size * 8) return false;
		long mask = 1L << (south / size * 8 + east / size);
		pattern = erasing ? pattern & ~mask : pattern | mask;
		update();
		return true;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mouseX = event.x();
		double mouseY = event.y();
		int button = event.button();
		mouseLeft = (int)mouseX - left();
		mouseTop = (int)mouseY - top();
		dragging = -1;
		quick = (event.modifiers() & 1) != 0;
		erasing = button == 1;
		drawing = cracker == null && button <= 1 && pixel(mouseLeft, mouseTop);
		if (drawing) return true;
		if (button != 0) return super.mouseClicked(event, doubleClick);
		for (Control control : controls) {
			if (control.contains(mouseLeft, mouseTop)) {
				control.action.run();
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
		double mouseX = event.x();
		double mouseY = event.y();
		if (drawing) return pixel((int)mouseX - left(), (int)mouseY - top());
		if (dragging < 0) return super.mouseDragged(event, deltaX, deltaY);
		drag(mouseX - left());
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		dragging = -1;
		drawing = false;
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		int across = (int)mouseX - left();
		int down = (int)mouseY - top();
		if (tab == 0 && across > divider() && across < panelWidth() && down >= 46 && down < bottom()) {
			shapePage = Math.max(0, Math.min(2, shapePage + (scrollY > 0 ? -1 : 1)));
			return true;
		}
		for (var control : controls) {
			if (control.row >= 0 && control.contains(across, down)) {
				slide(control.row, number(control.row) + (scrollY > 0 ? 1 : -1));
				return true;
			}
		}
		return false;
	}

	private record Control(int left, int top, int width, int height, int row, Runnable action) {
		boolean contains(int across, int down) {
			return across >= left && across < left + width && down >= top && down < top + height;
		}
	}
}
