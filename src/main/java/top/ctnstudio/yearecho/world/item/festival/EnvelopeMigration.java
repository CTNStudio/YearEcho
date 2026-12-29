package top.ctnstudio.yearecho.world.item.festival;

import net.minecraft.world.item.component.CustomData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.PatchedDataComponentMap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemContainerContents;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.registry.YearEchoItems;

public class EnvelopeMigration {
	/** 栈和容器内模板共用旧档迁移。只复制组件补丁，不构造物品栈或展开嵌套物品。 */
	public static DataComponentPatch migrate(Holder<Item> item, DataComponentPatch patch) {
		if (patch.isEmpty()) return patch;
		if (item.value() instanceof RawDumplingItem
				|| item.value() instanceof ReunionFoodItem && item.value() == YearEchoItems.DUMPLING.get()) {
			return migrateMaker(item, patch);
		}
		boolean riddle = item.value() instanceof LanternRiddleItem;
		if (!riddle && (!(item.value() instanceof RedEnvelopeItem) || item.value() != YearEchoItems.RED_ENVELOPE.get())) {
			return patch;
		}
		CustomData metadata = patch.get(item.components(), DataComponents.CUSTOM_DATA);
		ItemContainerContents legacy = patch.get(item.components(), DataComponents.CONTAINER);
		boolean moveGifts = !riddle && legacy != null && legacy.getSlots() > 0;
		if (!moveGifts && metadata == null) return patch;
		PatchedDataComponentMap data = PatchedDataComponentMap.fromPatch(item.components(), patch);
		if (moveGifts) {
			ItemContainerContents stored = data.get(YearEchoDataComponents.ENVELOPE_GIFTS.get());
			if (stored == null || stored.getSlots() == 0) {
				data.set(YearEchoDataComponents.ENVELOPE_GIFTS.get(), legacy);
			}
			data.set(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
		}
		if (metadata != null) {
			if (riddle) {
				hide(data, metadata, LanternRiddleItem.RIDDLE);
			} else {
				hide(data, metadata, RedEnvelopeItem.AUTHOR, RedEnvelopeItem.NAME, RedEnvelopeItem.WISH);
			}
		}
		return data.asPatch();
	}

	private static DataComponentPatch migrateMaker(Holder<Item> item, DataComponentPatch patch) {
		CustomData metadata = patch.get(item.components(), DataComponents.CUSTOM_DATA);
		if (metadata == null || !metadata.contains("yearecho:diner")) return patch;
		CompoundTag visible = metadata.copyTag();
		PatchedDataComponentMap data = PatchedDataComponentMap.fromPatch(item.components(), patch);
		if (!data.has(YearEchoDataComponents.DUMPLING_MAKER.get())) {
			data.set(YearEchoDataComponents.DUMPLING_MAKER.get(), visible.getStringOr("yearecho:diner", ""));
		}
		visible.remove("yearecho:diner");
		if (visible.isEmpty()) {
			data.remove(DataComponents.CUSTOM_DATA);
		} else {
			data.set(DataComponents.CUSTOM_DATA, CustomData.of(visible));
		}
		return data.asPatch();
	}

	private static void hide(PatchedDataComponentMap data, CustomData metadata, String... keys) {
		CompoundTag visible = metadata.copyTag();
		CompoundTag hidden = data.getOrDefault(YearEchoDataComponents.PRIVATE_PAPER.get(), CustomData.EMPTY).copyTag();
		boolean moved = false;
		for (String key : keys) {
			if (!visible.contains(key)) continue;
			if (!hidden.contains(key)) {
				hidden.putString(key, visible.getStringOr(key, ""));
			}
			visible.remove(key);
			moved = true;
		}
		if (!moved) return;
		data.set(YearEchoDataComponents.PRIVATE_PAPER.get(), CustomData.of(hidden));
		if (visible.isEmpty()) {
			data.remove(DataComponents.CUSTOM_DATA);
		} else {
			data.set(DataComponents.CUSTOM_DATA, CustomData.of(visible));
		}
	}
}
