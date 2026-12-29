package top.ctnstudio.yearecho.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.common.advancement.FestivalAchievements;
import top.ctnstudio.yearecho.common.advancement.FestivalCatalogue;
import top.ctnstudio.yearecho.common.gameplay.firecracker.fuse.FuseState;
import top.ctnstudio.yearecho.registry.YearEchoEntityTypes;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.util.server.firecracker.FuseInventory;
import top.ctnstudio.yearecho.world.entity.projectile.firecracker.ThrownFirecracker;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** 通过服务端玩家列表和内存通道验证登录与跨玩家同步，不建立外部连接。 */
public class MultiplayerChecks {
	/** 同一 UUID 重连使用新的玩家、网络通道与玩家进度实例。 */
	public static void multiplayerReconnect(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		UUID owner = UUID.randomUUID();
		try (Session holder = join(level, UUID.randomUUID(), "ye-holder")) {
			ThrownFirecracker thrown = new ThrownFirecracker(YearEchoEntityTypes.FIRECRACKER_NORMAL.get(), level);
			thrown.setOwner(holder.player());
			try (Session observer = join(level, owner, "ye-owner")) {
				thrown.setOwner(observer.player());
				require(holder.player().getUUID().equals(thrown.placer()) && thrown.getOwner() == observer.player(),
						"Changing owner lost original placer");
				PickupTrackingChecks.verify(level, holder.player(), observer.player());
				checkHands(level, holder, observer.player());
			}
			require(level.getServer().getPlayerList().getPlayer(owner) == null && thrown.getOwner() == null,
					"Departed owner still present");
			checkReconnect(level, holder.player(), owner, thrown);
		}
		helper.succeed();
	}

	private static void checkHands(ServerLevel level, Session holder, ServerPlayer observer) {
		ServerPlayer player = holder.player();
		ItemStack stack = new ItemStack(YearEchoItems.FIRECRACKER_NORMAL.get());
		FuseState fuse = FuseState.igniteFromBlast(level.getGameTime(), observer.getUUID(), FuseState.STANDARD_DURATION);
		FuseInventory.write(stack, fuse);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		player.inventoryMenu.broadcastChanges();
		ClientboundContainerSetSlotPacket slot = holder.channel().outboundMessages().stream()
				.filter(ClientboundContainerSetSlotPacket.class::isInstance)
				.map(ClientboundContainerSetSlotPacket.class::cast)
				.filter(packet -> packet.getItem().is(YearEchoItems.FIRECRACKER_NORMAL.get()))
				.findFirst().orElseThrow(() -> new AssertionError("Missing holder slot update"));
		ItemStack local = PickupTrackingChecks.roundTrip(level, slot, ClientboundContainerSetSlotPacket.STREAM_CODEC).getItem();

		List<Packet<?>> packets = new ArrayList<>();
		PickupTrackingChecks.pair(PickupTrackingChecks.tracker(level, player, packets), observer, packets);
		ClientboundSetEquipmentPacket equipment = packets.stream().filter(ClientboundSetEquipmentPacket.class::isInstance)
				.map(ClientboundSetEquipmentPacket.class::cast).filter(packet -> packet.getEntity() == player.getId())
				.findFirst().orElseThrow(() -> new AssertionError("Missing observer equipment"));
		ItemStack remote = PickupTrackingChecks.roundTrip(level, equipment, ClientboundSetEquipmentPacket.STREAM_CODEC)
				.getSlots().stream().filter(pair -> pair.getFirst() == EquipmentSlot.MAINHAND)
				.findFirst().orElseThrow(() -> new AssertionError("Missing main hand")).getSecond();
		require(remote.is(local.getItem()), "Observer saw wrong held item");
		checkFuse(fuse, local, "holder slot");
		checkFuse(fuse, remote, "observer equipment");
	}

	private static void checkFuse(FuseState expected, ItemStack stack, String path) {
		FuseState actual = FuseInventory.read(stack);
		require(actual != null, path + ": missing fuse");
		require(actual.isBlastIgnited() == expected.isBlastIgnited(), path + ": lost blast ignition");
		require(expected.equals(actual), path + ": changed fuse identity, timing, owner or exposure");
	}

	private static void checkReconnect(ServerLevel level, ServerPlayer placer, UUID owner, ThrownFirecracker thrown) {
		for (int number : List.of(19, 40, 19)) {
			FestivalAchievements.share(level, number, placer.getUUID(), owner);
			require(done(level, placer, number), "Missing online credit " + number);
		}
		try (Session bystander = join(level, UUID.randomUUID(), "ye-other")) {
			require(!done(level, bystander.player(), 19) && !done(level, bystander.player(), 40),
					"Unrelated login claimed pending awards");
		}
		try (Session back = join(level, owner, "ye-owner")) {
			ServerPlayer player = back.player();
			require(thrown.getOwner() == player && placer.getUUID().equals(thrown.placer()), "Owner not rebound after login");
			thrown.shotFromBow();
			thrown.awardBurst(level);
			require(done(level, player, 5) && !done(level, placer, 5), "Bow award credited to wrong player");
			for (int number : List.of(19, 40)) {
				require(done(level, player, number), "Login did not deliver pending award " + number);
				// 撤回已发奖励，否则原版进度去重会掩盖重复补发。
				require(player.getAdvancements().revoke(find(level, number), FestivalCatalogue.CRITERION), "Revoke failed");
			}
		}
		try (Session again = join(level, owner, "ye-owner")) {
			require(!done(level, again.player(), 19) && !done(level, again.player(), 40), "Pending rewards delivered twice");
		}
	}

	private static boolean done(ServerLevel level, ServerPlayer player, int number) {
		return player.getAdvancements().getOrStartProgress(find(level, number)).isDone();
	}

	private static AdvancementHolder find(ServerLevel level, int number) {
		AdvancementHolder advancement = level.getServer().getAdvancements().get(YearEcho.id(FestivalCatalogue.entry(number).path()));
		if (advancement == null) throw new AssertionError("Missing advancement " + number);
		return advancement;
	}

	private static Session join(ServerLevel level, UUID id, String name) {
		GameProfile profile = new GameProfile(id, name);
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(profile, false);
		// 与原生测试玩家相同，使用子类避免为无配置握手的通道发送配置。
		ServerPlayer player = new ServerPlayer(level.getServer(), level, profile, cookie.clientInformation()) {};
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		Session session = new Session(level, player, new EmbeddedChannel(connection));
		try {
			NetworkRegistry.configureMockConnection(connection);
			level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
			player.setGameMode(GameType.SURVIVAL);
			require(!player.getAbilities().instabuild && level.getServer().getPlayerList().getPlayer(id) == player,
					"Expected connected survival player");
			return session;
		} catch (RuntimeException | Error failure) {
			session.close();
			throw failure;
		}
	}

	private static void require(boolean ok, String message) {
		if (!ok) throw new AssertionError(message);
	}

	private record Session(ServerLevel level, ServerPlayer player, EmbeddedChannel channel) implements AutoCloseable {
		@Override
		public void close() {
			try {
				if (level.getServer().getPlayerList().getPlayer(player.getUUID()) == player) {
					level.getServer().getPlayerList().remove(player);
				}
			} finally {
				channel.finishAndReleaseAll();
			}
		}
	}
}
