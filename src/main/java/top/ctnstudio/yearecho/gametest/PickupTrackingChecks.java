package top.ctnstudio.yearecho.gametest;

import com.mojang.logging.LogUtils;
import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import top.ctnstudio.yearecho.food.DumplingStack;
import top.ctnstudio.yearecho.food.KitchenData;
import top.ctnstudio.yearecho.registry.YearEchoItems;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/** 同一个服务端跟踪器生成初始包、增量包和重入包。接收端只应用解码后的实体数据。 */
class PickupTrackingChecks {
	static void verify(ServerLevel level, ServerPlayer first, ServerPlayer second) {
		ItemStack carrot = raw(first, Items.CARROT);
		ItemStack mixed = carrot.copy();
		append(mixed, raw(second, Items.POTATO));
		append(mixed, raw(second, Items.BEETROOT));

		Observation control = pickup(level, first, second, new ItemStack(Items.STICK), new ItemStack(Items.STICK, 3));
		Observation result = pickup(level, first, second, carrot, mixed);
		ItemStack uniform = raw(second, Items.BEETROOT).copyWithCount(3);
		require(!DumplingStack.mixed(uniform), "Uniform source was already grouped");
		Observation legacy = pickup(level, first, second, carrot, uniform);
		require(legacy.delta() && legacy.after() == 2 && legacy.later() == 2 && legacy.reentry() == 2,
				"Stale single-filling drop after partial pickup: " + legacy);
		LogUtils.getLogger().info("Partial pickup tracking: stick={}, mixed={}", control, result);
		require(result.delta() && result.after() == 2 && result.later() == 2 && result.reentry() == 2,
				"Stale mixed drop after partial pickup: " + result + ", stick control: " + control);
	}

	private static ItemStack raw(ServerPlayer author, Item filling) {
		ItemStack unit = new ItemStack(YearEchoItems.RAW_DUMPLING.get());
		KitchenData.pack(unit, List.of(new ItemStack(filling)));
		KitchenData.mark(unit, author.getUUID());
		return unit;
	}

	private static void append(ItemStack mixed, ItemStack unit) {
		require(DumplingStack.move(unit, mixed, 3, 1) == 1 && unit.isEmpty(), "Failed to prepare mixed drop");
	}

	private static Observation pickup(ServerLevel level, ServerPlayer first, ServerPlayer second, ItemStack base, ItemStack source) {
		Inventory inventory = first.getInventory();
		for (int slot = 0; slot < 36; slot++) {
			inventory.setItem(slot, new ItemStack(Items.STONE, 64));
			second.getInventory().setItem(slot, ItemStack.EMPTY);
		}
		int capacity = base.getMaxStackSize();
		inventory.setItem(8, base.copyWithCount(capacity - 1));
		// 单独记录原版末轮重试的返回值，再恢复同一容量走实际碰撞拾取。
		ItemStack original = source.copy();
		ItemStack probe = source.copy();
		boolean added = inventory.add(probe);
		require(probe.getCount() == 2 && inventory.getItem(8).getCount() == capacity, "Unexpected inventory capacity");
		inventory.setItem(8, base.copyWithCount(capacity - 1));
		ItemEntity drop = new ItemEntity(level, first.getX(), first.getY(), first.getZ(), source);
		drop.setNoPickUpDelay();
		// 先消费构造时产生的脏值，否则会把初始同步误判为拾取触发的更新。
		List<Packet<?>> packets = new ArrayList<>();
		ServerEntity tracker = tracker(level, drop, packets);
		tracker.sendChanges();
		ItemEntity observer = snapshot(level, tracker, second, drop);
		require(observer.getItem().getCount() == 3, "Observer missed initial stack");
		packets.clear();

		drop.playerTouch(first);
		ItemStack accepted = inventory.getItem(8);
		require(!drop.isRemoved() && drop.getItem().getCount() == 2 && accepted.getCount() == capacity,
				"First player must collect exactly one");
		tracker.sendChanges();
		boolean delta = apply(level, packets, drop, observer);
		int after = observer.getItem().getCount();
		// 只推进同一跟踪器的发送周期，不通过其他实体更新或重新构造跟踪器刷新缓存。
		packets.clear();
		for (int cycle = 0; cycle < 20; cycle++) {
			tracker.sendChanges();
		}
		apply(level, packets, drop, observer);
		ItemEntity rejoined = snapshot(level, tracker, second, drop);
		Observation result = new Observation(added, delta, after, observer.getItem().getCount(), rejoined.getItem().getCount());

		boolean dumplings = DumplingStack.supports(base);
		if (dumplings) {
			List<ItemStack> units = DumplingStack.units(accepted);
			require(units.size() == capacity, "First player lost dumplings");
			for (int i = 0; i < capacity - 1; i++) {
				checkUnit(units.get(i), first.getUUID(), Items.CARROT);
			}
			checkUnit(units.get(capacity - 1), second.getUUID(), Items.BEETROOT);
			checkRemainder(drop.getItem(), first, second, original);
		}
		drop.playerTouch(second);
		ItemStack collected = second.getInventory().getItem(0);
		require(drop.isRemoved() && collected.is(base.getItem()) && collected.getCount() == 2
				&& second.getInventory().countItem(base.getItem()) == 2, "Observer failed to collect remainder");
		if (dumplings) {
			checkRemainder(collected, first, second, original);
		}
		return result;
	}

	private static void checkRemainder(ItemStack stack, ServerPlayer first, ServerPlayer second, ItemStack original) {
		if (!DumplingStack.mixed(original)) {
			for (ItemStack unit : DumplingStack.units(stack)) {
				checkUnit(unit, second.getUUID(), Items.BEETROOT);
				require(KitchenData.seal(unit).equals(KitchenData.seal(original)), "Uniform seal changed");
			}
			return;
		}
		List<ItemStack> units = DumplingStack.units(stack);
		require(units.size() == 2 && KitchenData.contents(stack).size() == 2, "Wrong remaining unit count");
		checkUnit(units.get(0), first.getUUID(), Items.CARROT);
		checkUnit(units.get(1), second.getUUID(), Items.POTATO);
	}

	private static void checkUnit(ItemStack unit, UUID author, Item filling) {
		List<ItemStack> contents = KitchenData.contents(unit);
		require(author.equals(KitchenData.person(unit)) && contents.size() == 1
				&& contents.get(0).is(filling) && contents.get(0).getCount() == 1, "Wrong author or filling: " + filling);
	}

	private static ItemEntity snapshot(ServerLevel level, ServerEntity tracker, ServerPlayer player, ItemEntity drop) {
		List<Packet<?>> initial = new ArrayList<>();
		pair(tracker, player, initial);
		ItemEntity remote = new ItemEntity(level, 0, 0, 0, new ItemStack(Items.DIRT));
		require(apply(level, initial, drop, remote), "Missing item metadata on pairing");
		return remote;
	}

	private static boolean apply(ServerLevel level, List<Packet<?>> packets, ItemEntity drop, ItemEntity remote) {
		boolean received = false;
		for (Packet<?> packet : packets) {
			if (packet instanceof ClientboundSetEntityDataPacket data && data.id() == drop.getId()) {
				ClientboundSetEntityDataPacket decoded = roundTrip(level, data, ClientboundSetEntityDataPacket.STREAM_CODEC);
				require(decoded.id() == drop.getId(), "Wrong item entity id");
				remote.getEntityData().assignValues(decoded.packedItems());
				received = true;
			}
		}
		return received;
	}

	static ServerEntity tracker(ServerLevel level, Entity entity, List<Packet<?>> packets) {
		return new ServerEntity(level, entity, 1, true, new ServerEntity.Synchronizer() {
			@Override
			public void sendToTrackingPlayers(Packet<? super ClientGamePacketListener> packet) {
				packets.add(packet);
			}

			@Override
			public void sendToTrackingPlayersAndSelf(Packet<? super ClientGamePacketListener> packet) {
				packets.add(packet);
			}

			@Override
			public void sendToTrackingPlayersFiltered(Packet<? super ClientGamePacketListener> packet, Predicate<ServerPlayer> filter) {
				throw new AssertionError("Unexpected filtered broadcast");
			}
		});
	}

	static void pair(ServerEntity tracker, ServerPlayer observer, List<Packet<?>> packets) {
		tracker.sendPairingData(observer, packets::add);
	}

	static <T extends Packet<?>> T roundTrip(ServerLevel level, T packet, StreamCodec<RegistryFriendlyByteBuf, T> codec) {
		RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
		try {
			codec.encode(buffer, packet);
			T decoded = codec.decode(buffer);
			require(!buffer.isReadable(), "Trailing bytes in " + packet.getClass().getSimpleName());
			return decoded;
		} finally {
			buffer.release();
		}
	}

	private static void require(boolean ok, String message) {
		if (!ok) throw new AssertionError(message);
	}

	private record Observation(boolean inventoryAdd, boolean delta, int after, int later, int reentry) {}
}
