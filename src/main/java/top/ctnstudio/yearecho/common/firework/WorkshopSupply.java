package top.ctnstudio.yearecho.common.firework;

import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;
import top.ctnstudio.yearecho.api.firework.FireworkProgram;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.world.entity.firework.WorkbenchCredit;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

public final class WorkshopSupply {
	public static final int TYPES = 6;

	public static ItemStack product(int kind, int batches) {
		return switch (kind) {
			case 0 -> new ItemStack(YearEchoItems.FIREWORK_TUBE_LONG.get(), batches);
			case 1 -> new ItemStack(YearEchoItems.FIREWORK_TUBE_NORMAL.get(), batches);
			case 2 -> new ItemStack(YearEchoItems.FIREWORK_TUBE_LARGE.get(), batches);
			case 3 -> new ItemStack(YearEchoItems.SKY_MONKEY.get(), batches * 4);
			case 4 -> new ItemStack(YearEchoItems.FIRECRACKER_LARGE.get(), batches);
			case 5 -> new ItemStack(YearEchoItems.FIRECRACKER_CHAIN.get(), batches);
			default -> ItemStack.EMPTY;
		};
	}

	public static ItemStack product(Inventory bag, int kind, int batches) {
		var base = product(kind, batches);
		if (kind != 0 && kind != 3) return base;
		int count = kind == 0 ? 3 : 1;
		var shots = new ArrayList<FireworkProgram.Shot>();
		for (int slot = 0; slot < 36 && shots.size() < count; slot++) {
			var rocket = bag.getItem(slot);
			if (!WorkbenchOrder.usable(rocket, Items.FIREWORK_ROCKET)) continue;
			var stored = FireworkProgram.decode(ShowItems.data(rocket));
			var payload = ShowItems.inherited(rocket);
			if (kind == 0 && payload != null && payload.explosions().size() > 256) return ItemStack.EMPTY;
			var shot = kind == 0 ? ShowItems.tubeShot(rocket) : stored == null ? ShowItems.initial(rocket) : stored.shot(0);
			for (int i = 0; i < rocket.getCount() && shots.size() < count; i++) {
				shots.add(shot);
			}
		}
		while (shots.size() < count) {
			shots.add(FireworkProgram.Shot.festival().withoutStars());
		}
		if (kind == 0) {
			shots.addAll(new ArrayList<>(shots));
		}
		ShowItems.write(base, new FireworkProgram(kind == 0 ? 16 : 10, 20, shots).encode());
		return base;
	}

	public static @Nullable WorkbenchOrder quote(Inventory bag, ItemStack input, String data, WorkbenchRules rules) {
		if (data.length() > FireworkProgram.MAX_LENGTH) return null;
		if (!input.isEmpty()) return WorkbenchOrder.quote(input, data, rules);
		String[] fields = data.split(":", 4);
		if (fields.length != 4 || !fields[0].equals("make")) return null;
		try {
			int kind = Integer.parseInt(fields[1]);
			int batches = Integer.parseInt(fields[2]);
			if (batches < 1 || batches > 64) return null;
			ItemStack base = product(bag, kind, batches);
			if (base.isEmpty() || base.getCount() > base.getMaxStackSize()
					|| ShowItems.data(base).length() > FireworkProgram.MAX_LENGTH) return null;
			var order = WorkbenchOrder.quote(base, fields[3], rules);
			if (order == null) return null;
			return ingredients(bag, order, kind, batches);
		} catch (NumberFormatException invalid) {
			return null;
		}
	}

	private static WorkbenchOrder ingredients(Inventory bag, WorkbenchOrder order, int kind, int batches) {
		var bill = new LinkedHashMap<>(order.price());
		int sheets = 0;
		int excess = 0;
		if (kind == 0 || kind == 3) {
			bill.merge(Items.FIREWORK_ROCKET, batches * (kind == 0 ? 3 : 1), Integer::sum);
			if (kind == 0) {
				sheets = batches * 3;
			} else {
				bill.merge(Items.STICK, batches, Integer::sum);
			}
		} else {
			if (kind == 1 || kind == 2) {
				bill.merge(Items.PAPER, batches * kind * 2, Integer::sum);
				bill.merge(Items.RED_DYE, batches, Integer::sum);
				bill.merge(Items.YELLOW_DYE, batches, Integer::sum);
				bill.merge(Items.GUNPOWDER, batches * kind, Integer::sum);
			} else {
				Item normal = YearEchoItems.FIRECRACKER_NORMAL.get();
				int count = batches * (kind == 4 ? 2 : 4);
				int owned = Math.min(count, order.owned(bag, normal));
				if (owned > 0) {
					bill.merge(normal, owned, Integer::sum);
				}
				if (kind == 5) {
					bill.merge(Items.STRING, batches, Integer::sum);
				}
				sheets = (count - owned + 3) / 4;
				excess = sheets * 4 + owned - count;
				if (sheets > 0) {
					bill.merge(Items.GUNPOWDER, sheets, Integer::sum);
				}
			}
		}
		Item red = YearEchoItems.RED_PAPER.get();
		int ready = Math.min(sheets, order.owned(bag, red));
		if (ready > 0) {
			bill.merge(red, ready, Integer::sum);
		}
		if (sheets > ready) {
			bill.merge(Items.PAPER, sheets - ready, Integer::sum);
			bill.merge(Items.RED_DYE, sheets - ready, Integer::sum);
		}
		return new WorkbenchOrder(order.result(), bill, new ItemStack(YearEchoItems.FIRECRACKER_NORMAL.get(), excess));
	}

	public static @Nullable WorkbenchOrder save(ServerPlayer player, ItemStack source, ItemStack input, String request) {
		String[] parts = request.split(":", 3);
		if (parts.length != 3 || parts[1].isBlank() || parts[1].length() > 32
				|| parts[1].chars().anyMatch(Character::isISOControl)) return null;
		var program = FireworkProgram.decode(parts[2]);
		if (program == null) return null;
		var plan = new ItemStack(YearEchoItems.FIREWORK_BLUEPRINT.get());
		String author = WorkbenchCredit.read(source, "ShowAuthor");
		String current = player.getName().getString();
		if (author.isEmpty()) {
			author = current;
		}
		String title = parts[1] + " · " + author + (current.equals(author) ? "" : " / " + current);
		plan.set(DataComponents.CUSTOM_NAME, Component.literal(title));
		WorkbenchCredit.write(plan, "ShowAuthor", author);
		WorkbenchCredit.write(plan, "ShowEditor", current);
		ShowItems.write(plan, program.encode());
		credit(player, plan, source, ShowItems.count(input) > 0 ? input : ItemStack.EMPTY);
		return new WorkbenchOrder(plan, Map.of(Items.PAPER, 1));
	}

	public static void credit(ServerPlayer player, ItemStack result, ItemStack plan, ItemStack input) {
		var show = FireworkProgram.decode(ShowItems.data(result));
		if (show == null) return;
		var original = input.isEmpty() ? null : WorkbenchOrder.original(input);
		if (!show.equals(original)) {
			WorkbenchCredit.write(result, "ShowEdited", "1");
		}
		String artist = "";
		if (show.shots().stream().anyMatch(shot -> shot.canvas().size() > 0)) {
			var previous = FireworkProgram.decode(ShowItems.data(plan));
			artist = player.getUUID().toString();
			if (samePaint(show, previous)) {
				artist = WorkbenchCredit.read(plan, "ShowArtist");
			} else {
				if (samePaint(show, original)) {
					artist = WorkbenchCredit.read(input, "ShowArtist");
				}
			}
		}
		WorkbenchCredit.write(result, "ShowArtist", artist);
	}

	private static boolean samePaint(FireworkProgram show, @Nullable FireworkProgram original) {
		return original != null && show.shots().stream().filter(shot -> shot.canvas().size() > 0)
				.allMatch(shot -> original.shots().stream().anyMatch(old -> old.canvas().equals(shot.canvas())));
	}
}
