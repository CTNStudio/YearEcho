package top.ctnstudio.yearecho.gametest;

import com.mojang.logging.LogUtils;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.component.ItemContainerContents;
import com.mojang.datafixers.util.Pair;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.List;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.component.CustomData;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.world.item.festival.LanternRiddleItem;
import top.ctnstudio.yearecho.world.item.festival.RedEnvelopeItem;

class DecorationPrivacyChecks {
	/** 独立保留各包原始字节，诊断只记录键名、首差偏移和长度，避免把私密值写入日志。 */
	private record Capture(String channel, byte[] bytes, ItemStack view) {
		Map<String, Object> fields() {
			Map<String, Object> fields = new LinkedHashMap<>();
			for (var entry : view.getComponentsPatch().entrySet()) {
				String key = String.valueOf(BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(entry.getKey()));
				fields.put(key, entry.getValue());
			}
			return fields;
		}

		String difference(Capture other) {
			return view.getItem() + " " + channel + " offset=" + Arrays.mismatch(bytes, other.bytes)
					+ " lengths=" + bytes.length + "/" + other.bytes.length
					+ " keys=" + fields().keySet() + " vs " + other.fields().keySet();
		}
	}

	/** 同生命周期逐包比较原始字节，另核两份物品重载前后各自的完整公开状态。 */
	static void samePublicData(GameTestHelper helper, ItemStack first, ItemStack second) {
		List<Capture> fresh = packets(helper, first);
		List<Capture> other = packets(helper, second);
		List<Capture> loaded = packets(helper, reload(helper, first));
		List<Capture> reloadedOther = packets(helper, reload(helper, second));
		for (int index = 0; index < fresh.size(); index++) {
			sameBytes(helper, "fresh", fresh.get(index), other.get(index));
			sameBytes(helper, "reloaded", loaded.get(index), reloadedOther.get(index));
			checkReload(helper, fresh.get(index), loaded.get(index));
			checkReload(helper, other.get(index), reloadedOther.get(index));
		}
	}

	private static void sameBytes(GameTestHelper helper, String stage, Capture first, Capture second) {
		helper.assertTrue(Arrays.equals(first.bytes(), second.bytes()),
				"Private fields changed tracking bytes " + stage + " " + first.difference(second));
	}

	private static void checkReload(GameTestHelper helper, Capture fresh, Capture loaded) {
		Map<String, Object> before = fresh.fields();
		Map<String, Object> after = loaded.fields();
		for (var entry : before.entrySet()) {
			helper.assertTrue(entry.getValue().equals(after.get(entry.getKey())),
					"Reload changed " + entry.getKey() + " " + fresh.difference(loaded));
		}
		helper.assertTrue(before.size() == after.size() && ItemStack.matches(fresh.view(), loaded.view()),
				"Reload changed public stack " + fresh.difference(loaded));
		if (!Arrays.equals(fresh.bytes(), loaded.bytes())) {
			// NBT 的映射迭代顺序可能不同。公开键值、物品、数量和包长度都必须相同。
			helper.assertTrue(fresh.bytes().length == loaded.bytes().length
					&& !List.copyOf(before.keySet()).equals(List.copyOf(after.keySet())),
					"Unexplained reload bytes " + fresh.difference(loaded));
			LogUtils.getLogger().info("Paper tracking order changed on reload {}", fresh.difference(loaded));
		}
	}

	static List<Capture> packets(GameTestHelper helper, ItemStack stack) {
		RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
		try {
			ClientboundContainerSetSlotPacket slot = new ClientboundContainerSetSlotPacket(1, 0, 5, stack);
			ClientboundSetEquipmentPacket hand = new ClientboundSetEquipmentPacket(7,
					List.of(Pair.of(EquipmentSlot.MAINHAND, stack)));
			ClientboundSetEntityDataPacket dropped = new ClientboundSetEntityDataPacket(8,
					List.of(new SynchedEntityData.DataValue<>(8, EntityDataSerializers.ITEM_STACK, stack)));
			ClientboundContainerSetSlotPacket.STREAM_CODEC.encode(buffer, slot);
			int slotEnd = buffer.writerIndex();
			ClientboundSetEquipmentPacket.STREAM_CODEC.encode(buffer, hand);
			int handEnd = buffer.writerIndex();
			ClientboundSetEntityDataPacket.STREAM_CODEC.encode(buffer, dropped);
			List<Capture> captures = List.of(
					new Capture("slot", ByteBufUtil.getBytes(buffer, 0, slotEnd),
							ClientboundContainerSetSlotPacket.STREAM_CODEC.decode(buffer).getItem()),
					new Capture("hand", ByteBufUtil.getBytes(buffer, slotEnd, handEnd - slotEnd),
							ClientboundSetEquipmentPacket.STREAM_CODEC.decode(buffer).getSlots().get(0).getSecond()),
					new Capture("drop", ByteBufUtil.getBytes(buffer, handEnd, buffer.writerIndex() - handEnd),
							(ItemStack) ClientboundSetEntityDataPacket.STREAM_CODEC.decode(buffer).packedItems().get(0).value()));
			helper.assertTrue(!buffer.isReadable(), "Trailing item data");
			for (Capture capture : captures) {
				check(helper, capture.view());
			}
			return captures;
		} finally {
			buffer.release();
		}
	}

	private static void check(GameTestHelper helper, ItemStack view) {
		CompoundTag visible = view.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
		helper.assertTrue(!visible.contains("yearecho_sender") && !visible.contains("yearecho_signature")
				&& !visible.contains("yearecho_wish") && visible.getStringOr("yearecho_riddle", "").isEmpty(),
				"Private paper fields sent as public tags");
		helper.assertTrue(view.getOrDefault(YearEchoDataComponents.PRIVATE_PAPER.get(), CustomData.EMPTY).copyTag().isEmpty(),
				"Private paper payload sent to observer");
		if (view.getItem() instanceof LanternRiddleItem) {
			helper.assertTrue(LanternRiddleItem.written(view), "Written paper became blank");
		} else {
			helper.assertTrue(view.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).getSlots() == 0
					&& view.getOrDefault(YearEchoDataComponents.ENVELOPE_GIFTS.get(), ItemContainerContents.EMPTY).getSlots() == 0,
					"Gift components reached the wire");
			helper.assertTrue(RedEnvelopeItem.sealed(view) && RedEnvelopeItem.gifts(view).isEmpty(), "Missing seal or visible gifts");
		}
	}

	static ItemStack reload(GameTestHelper helper, ItemStack stack) {
		Tag saved = ItemStack.CODEC.encodeStart(helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE), stack)
				.getOrThrow();
		return ItemStack.CODEC.parse(helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE), saved)
				.getOrThrow();
	}

	static CompoundTag privateData(ItemStack stack) {
		return stack.getOrDefault(YearEchoDataComponents.PRIVATE_PAPER.get(), CustomData.EMPTY).copyTag();
	}

	static void legacyTag(ItemStack stack, String key, String text) {
		CustomData.update(DataComponents.CUSTOM_DATA, stack, data -> data.putString(key, text));
	}
}
