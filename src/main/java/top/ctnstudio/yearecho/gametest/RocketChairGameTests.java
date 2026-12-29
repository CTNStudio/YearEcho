package top.ctnstudio.yearecho.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import top.ctnstudio.yearecho.network.serverbound.RocketChairInputPayload;
import top.ctnstudio.yearecho.registry.YearEchoCreativeModeTabs;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.registry.YearEchoEntityTypes;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.world.entity.firework.RocketChairEntity;

import java.util.Collections;
import java.util.List;

public class RocketChairGameTests {
	public static void sustainedFlight(GameTestHelper helper) {
		var chair = new RocketChairEntity(YearEchoEntityTypes.ROCKET_CHAIR.get(), helper.getLevel());
		var base = new BlockPos(1, 1, 1);
		helper.setBlock(base.below(), Blocks.STONE);
		var origin = Vec3.atBottomCenterOf(helper.absolutePos(base));
		chair.setPos(origin);
		chair.place(false, 100);
		var pilot = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.assertTrue(pilot.startRiding(chair, true, true), "Could not mount chair");
		chair.control(new RocketChairInputPayload(0, 0, true, false));
		var release = new RocketChairInputPayload(0, 0, false, false);
		chair.control(release);
		for (int i = 0; i < 4; i++) {
			chair.tick();
			helper.assertTrue(!chair.running() && chair.mode() == RocketChairEntity.CHARGE, "Early ignition");
		}
		chair.tick();
		helper.assertTrue(chair.running() && chair.getDeltaMovement().y > 0 && chair.getDeltaMovement().horizontalDistance() < 1E-5, "Expected vertical thrust");
		var saved = TestEntityData.save(chair);
		var restored = new RocketChairEntity(YearEchoEntityTypes.ROCKET_CHAIR.get(), helper.getLevel());
		TestEntityData.load(restored, saved);
		helper.assertTrue(restored.running(), "Lost ignition on reload");
		chair.control(new RocketChairInputPayload(0, 45, false, false));
		chair.tick();
		helper.assertTrue(chair.getDeltaMovement().z > 0 && chair.getDeltaMovement().y > 0, "Looking down must tilt forward");
		chair.control(release);
		float fuel = chair.fuel();
		for (int i = 0; i < 8; i++) { chair.tick(); }
		helper.assertTrue(chair.running() && chair.fuel() < fuel, "Release stopped the engine");
		chair.setPos(origin.add(0, 60, 0));
		pilot.stopRiding();
		helper.assertTrue(!chair.isVehicle() && !chair.running() && chair.mode() == RocketChairEntity.OVERHEAT_SPIN,
				"Dismount must immediately trigger loss of control");
		for (int i = 0; i < 24 && chair.mode() == RocketChairEntity.OVERHEAT_SPIN; i++) { chair.tick(); }
		helper.assertTrue(chair.mode() == RocketChairEntity.OVERHEAT_FALL && !chair.launch(), "Blowout did not lock");
		for (int i = 0; i < 200 && chair.heat() >= 70; i++) { chair.tick(); }
		helper.assertTrue(chair.heat() < 70 && chair.fuel() == 0 && !chair.launch(), "Empty chair restarted after blowout");
		saved.putDouble("Fuel", 0.01);
		TestEntityData.load(restored, saved);
		restored.tick();
		helper.assertTrue(!restored.running() && restored.fuel() == 0, "Empty chair kept running");
		helper.setBlock(base, Blocks.WATER);
		saved.putDouble("Fuel", 50);
		TestEntityData.load(restored, saved);
		restored.setPos(origin);
		restored.tick();
		helper.assertTrue(restored.running() && restored.getDeltaMovement().y > 0, "Water surface blocked thrust");
		float remaining = restored.fuel();
		helper.setBlock(base.above(), Blocks.WATER);
		restored.setPos(origin);
		restored.setDeltaMovement(Vec3.ZERO);
		restored.tick();
		helper.assertTrue(!restored.running() && restored.fuel() == remaining
				&& restored.mode() != RocketChairEntity.OVERHEAT_SPIN, "Submersion failed to stop thrust or consumed fuel");
		helper.succeed();
	}

	public static void recoveryAndTabOrder(GameTestHelper helper) {
		var level = helper.getLevel();
		for (boolean bamboo : List.of(false, true)) {
			var chair = new RocketChairEntity(YearEchoEntityTypes.ROCKET_CHAIR.get(), level);
			chair.place(bamboo, 65.25F);
			var stack = chair.recoveryStack();
			helper.assertTrue(stack.is(bamboo ? YearEchoItems.BAMBOO_ROCKET_CHAIR.get() : YearEchoItems.OAK_ROCKET_CHAIR.get())
					&& stack.get(YearEchoDataComponents.ROCKET_CHAIR_FUEL.get()) == 65.25F, "Chair lost material or fuel");
		}
		var tab = YearEchoCreativeModeTabs.MAIN.get();
		tab.buildContents(new CreativeModeTab.ItemDisplayParameters(level.enabledFeatures(), true, level.registryAccess()));
		var items = tab.getDisplayItems().stream().map(ItemStack::getItem).toList();
		boolean development = Boolean.getBoolean("yearecho.developmentCatalog");
		helper.assertTrue(items.size() == (development ? 181 : 57), "Wrong creative catalogue size");
		helper.assertTrue(Collections.disjoint(items, List.of(YearEchoItems.FESTIVAL_GUIDE.get(),
				YearEchoItems.LION_DANCE_TOKEN.get(), YearEchoItems.LARGE_TANGYUAN_BOWL.get())), "Retired items in creative tab");
		if (development) {
			helper.assertTrue(Collections.indexOfSubList(items, List.of(YearEchoItems.RED_LANTERN.get(), YearEchoItems.MEDIUM_RED_LANTERN.get(),
					YearEchoItems.LARGE_RED_LANTERN.get(), YearEchoItems.FESTIVAL_LANTERN.get(), YearEchoItems.MEDIUM_FESTIVAL_LANTERN.get(),
					YearEchoItems.LARGE_FESTIVAL_LANTERN.get())) >= 0, "Lantern families out of order");
			helper.assertTrue(Collections.indexOfSubList(items, List.of(YearEchoItems.FIREWORK_RACK.get(), YearEchoItems.OAK_ROCKET_CHAIR.get(),
					YearEchoItems.BAMBOO_ROCKET_CHAIR.get())) >= 0, "Missing chairs beside firework rack");
		} else {
			helper.assertTrue(Collections.indexOfSubList(items, List.of(YearEchoItems.RED_LANTERN.get(),
					YearEchoItems.FESTIVAL_LANTERN.get())) >= 0, "Released lanterns out of order");
			helper.assertTrue(Collections.disjoint(items, List.of(YearEchoItems.MEDIUM_RED_LANTERN.get(),
					YearEchoItems.LARGE_RED_LANTERN.get(), YearEchoItems.MEDIUM_FESTIVAL_LANTERN.get(),
					YearEchoItems.LARGE_FESTIVAL_LANTERN.get(), YearEchoItems.FIREWORK_RACK.get(),
					YearEchoItems.OAK_ROCKET_CHAIR.get(), YearEchoItems.BAMBOO_ROCKET_CHAIR.get(),
					YearEchoItems.FIREWORK_BLUEPRINT.get())), "Development items in release tab");
		}
		helper.succeed();
	}

	public static void blockedThrust(GameTestHelper helper) {
		var chair = new RocketChairEntity(YearEchoEntityTypes.ROCKET_CHAIR.get(), helper.getLevel());
		var base = new BlockPos(1, 1, 1);
		helper.setBlock(base.above(2), Blocks.STONE);
		chair.setPos(Vec3.atBottomCenterOf(helper.absolutePos(base)));
		chair.place(false, 100);
		var pilot = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.assertTrue(pilot.startRiding(chair, true, true), "Could not mount chair");
		chair.control(new RocketChairInputPayload(0, 0, true, false));
		helper.setBlock(base.below(), Blocks.STONE);
		for (int tick = 0; tick < 12 && !chair.isRemoved(); tick++) {
			chair.setDeltaMovement(0, 0, 0);
			chair.tick();
		}
		helper.assertTrue(!chair.isRemoved() && pilot.isPassenger(), "Low-speed contact destroyed the chair");
		chair.setDeltaMovement(0, 1.5, 0);
		chair.tick();
		helper.assertTrue(chair.isRemoved() && !pilot.isPassenger(), "Ceiling collision must destroy the chair");
		helper.assertTrue(helper.getBlockState(base.above(2)).is(Blocks.STONE), "Collision damaged terrain");
		helper.succeed();
	}

	public static void gazeSteering(GameTestHelper helper) {
		var chair = new RocketChairEntity(YearEchoEntityTypes.ROCKET_CHAIR.get(), helper.getLevel());
		chair.setPos(Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 60, 1))));
		chair.place(false, 100);
		var pilot = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.assertTrue(pilot.startRiding(chair, true, true) && chair.launch(), "Could not start steering test");
		for (int tick = 0; tick < 5; tick++) { chair.tick(); }
		for (int pitch : new int[]{45, -45, 90, 179, -179, -90, 0}) {
			chair.control(new RocketChairInputPayload(60, pitch, true, false));
			float previous = chair.getXRot();
			chair.tick();
			float turn = Mth.wrapDegrees(chair.getXRot() - previous);
			helper.assertTrue(turn * Mth.wrapDegrees(pitch - previous) > 0 && Math.abs(turn) < 25, "Expected gradual short-arc steering");
			for (int tick = 0; tick < 22; tick++) { chair.tick(); }
			var thrust = new Vec3(chair.attitude(1).transformPositiveY(new Vector3f()));
			var look = Vec3.directionFromRotation(pitch, 60);
			helper.assertTrue(Math.abs(thrust.dot(look)) < 0.001, "Settled thrust must stay perpendicular to gaze");
			helper.assertTrue(thrust.dot(Vec3.directionFromRotation(pitch - 90, 60)) > 0.999, "Incorrect thrust direction");
		}
		helper.succeed();
	}

	public static void coastAndRecover(GameTestHelper helper) {
		var chair = new RocketChairEntity(YearEchoEntityTypes.ROCKET_CHAIR.get(), helper.getLevel());
		var start = helper.absolutePos(new BlockPos(1, 100, 1));
		// This synchronous flight crosses several chunks without a player ticket following the chair.
		for (int distance = 0; distance <= 96; distance += 16) {
			helper.getLevel().getChunkAt(start.south(distance));
		}
		chair.setPos(Vec3.atCenterOf(start));
		chair.place(false, 10);
		var pilot = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.assertTrue(pilot.startRiding(chair, true, true) && chair.launch(), "Could not start glide test");
		chair.control(new RocketChairInputPayload(0, 90, false, false));
		for (int tick = 0; tick < 4; tick++) {
			chair.tick();
		}
		helper.assertTrue(!chair.running() && chair.fuel() == 10, "Charge consumed flight time");
		for (int tick = 0; tick < 29; tick++) {
			chair.tick();
		}
		helper.assertTrue(chair.running() && chair.fuel() > 0, "Engine cut out early");
		chair.tick();
		var coast = chair.getDeltaMovement();
		helper.assertTrue(!chair.running() && chair.fuel() == 0 && coast.z > 0.3, "Fuel exhaustion erased momentum");
		chair.tick();
		helper.assertTrue(chair.getDeltaMovement().z > coast.z * 0.996 && chair.getDeltaMovement().y < coast.y, "Expected ballistic coast");
		// Check alignment with the actual trajectory before checking the steeper late descent.
		for (int tick = 1; tick < 25; tick++) {
			chair.tick();
		}
		var descent = chair.getDeltaMovement();
		var axis = new Vec3(chair.attitude(1).transformPositiveY(new Vector3f()));
		helper.assertTrue(descent.y < 0 && descent.z > 0 && axis.y < 0 && axis.dot(descent.normalize()) > 0.98,
				"Chair failed to follow its ballistic descent at 25 ticks");
		for (int tick = 25; tick < 30; tick++) {
			chair.tick();
		}
		helper.assertTrue(chair.attitude(1).transformPositiveY(new Vector3f()).y < -0.7, "Chair did not tip down");
		chair.feed(new ItemStack(Items.BLAZE_POWDER), pilot, true);
		chair.control(new RocketChairInputPayload(0, 0, true, false));
		for (int tick = 0; tick < 5; tick++) { chair.tick(); }
		helper.assertTrue(chair.running() && chair.getDeltaMovement().y < 0, "Ignition cancelled the descent instantly");
		for (int tick = 0; tick < 20; tick++) { chair.tick(); }
		helper.assertTrue(chair.getDeltaMovement().y < 0, "Pull-up lost downward momentum too quickly");
		for (int tick = 0; tick < 22; tick++) { chair.tick(); }
		helper.assertTrue(chair.getDeltaMovement().y > 0, "Unable to pull up");
		helper.succeed();
	}

	public static void attitudePersistence(GameTestHelper helper) {
		var chair = new RocketChairEntity(YearEchoEntityTypes.ROCKET_CHAIR.get(), helper.getLevel());
		chair.setPos(Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 60, 1))));
		chair.setYRot(37);
		chair.place(true, 100);
		var pilot = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.assertTrue(pilot.startRiding(chair, true, true), "Could not mount bamboo chair");
		helper.assertTrue(chair.launch(), "Could not launch bamboo chair");
		for (int tick = 0; tick < 12; tick++) {
			chair.control(new RocketChairInputPayload(179, 50, false, false));
			chair.tick();
		}
		var pose = chair.attitude(1);
		helper.assertTrue(pose.transformPositiveY(new Vector3f()).z < -0.7F, "Expected forward tilt");
		var saved = TestEntityData.save(chair);
		var restored = new RocketChairEntity(YearEchoEntityTypes.ROCKET_CHAIR.get(), helper.getLevel());
		TestEntityData.load(restored, saved);
		helper.assertTrue(Math.abs(pose.dot(restored.attitude(1))) > 0.99999F, "Lost compound attitude on reload");
		for (String key : List.of("RotX", "RotY", "RotZ", "RotW")) { saved.putFloat(key, 0); }
		TestEntityData.load(restored, saved);
		helper.assertTrue(restored.attitude(1).w == 1, "Invalid rotation did not reset to identity");
		saved.remove("RotW");
		TestEntityData.load(restored, saved);
		var heading = RocketChairEntity.orientation(chair.getYRot(), 0, 0);
		helper.assertTrue(Math.abs(heading.dot(restored.attitude(1))) > 0.99999F, "Legacy save lost its heading");
		pilot.stopRiding();
		helper.succeed();
	}
}
