package top.ctnstudio.yearecho.gametest;

import top.ctnstudio.yearecho.util.server.firecracker.FuseInventory;
import top.ctnstudio.yearecho.common.advancement.FestivalCatalogue;
import top.ctnstudio.yearecho.world.entity.firework.TwoStageFirecrackerEntity;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import java.util.UUID;
import top.ctnstudio.yearecho.food.KitchenData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.api.physics.BlastField;
import top.ctnstudio.yearecho.common.gameplay.festival.FestivalProgress;
import top.ctnstudio.yearecho.registry.YearEchoEntityTypes;
import top.ctnstudio.yearecho.util.collision.EntityContactBoxes;
import top.ctnstudio.yearecho.world.entity.festival.FestivalChild;
import top.ctnstudio.yearecho.world.entity.festival.Caishen;
import top.ctnstudio.yearecho.world.entity.festival.NianBeast;
import top.ctnstudio.yearecho.world.blockentity.firecracker.FuseWireBlockEntity;
import top.ctnstudio.yearecho.world.block.festival.GuzhengStandBlock;
import top.ctnstudio.yearecho.world.block.festival.FeastBlock;
import top.ctnstudio.yearecho.world.item.festival.RedEnvelopeItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import top.ctnstudio.yearecho.world.entity.firecracker.BigRedFirecracker;
import top.ctnstudio.yearecho.world.entity.firecracker.FlyingBasinEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.TooltipDisplay;
import it.unimi.dsi.fastutil.ints.IntList;
import top.ctnstudio.yearecho.world.block.decoration.ClusterLantern;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.world.item.firecracker.BigRedFirecrackerItem;
import top.ctnstudio.yearecho.world.item.firecracker.SparklerItem;
import top.ctnstudio.yearecho.common.gameplay.firecracker.fuse.FuseState;
import top.ctnstudio.yearecho.util.firecracker.FirecrackerWaterproof;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import top.ctnstudio.yearecho.world.block.decoration.FestivalFixture;
import top.ctnstudio.yearecho.world.item.decoration.IncenseItem;
import top.ctnstudio.yearecho.world.entity.firework.FireworkTubeEntity;
import top.ctnstudio.yearecho.world.entity.projectile.firecracker.ThrownFirecracker;
import top.ctnstudio.yearecho.world.entity.projectile.firecracker.ThrownSnapCracker;
import top.ctnstudio.yearecho.common.gameplay.placement.PropPlacement;
import top.ctnstudio.yearecho.world.item.firecracker.FirecrackerItem;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.server.firecracker.FirecrackerExplosion;
import top.ctnstudio.yearecho.server.firecracker.FuseExposure;
import top.ctnstudio.yearecho.util.firecracker.FuseIgnitionUtil;
import top.ctnstudio.yearecho.util.server.firecracker.FuseStackUtil;

import java.util.List;

public final class FestivalGameTests {
	/** 原生 makeMockServerPlayerInLevel 的 gameMode() 固定返回创造模式。 */
	static ServerPlayer survivalPlayer(GameTestHelper helper) {
		var level = helper.getLevel();
		var profile = new GameProfile(UUID.randomUUID(), "test-mock-player");
		var cookie = CommonListenerCookie.createInitial(profile, false);
		// ConfigSync 以 ServerPlayer 子类识别无配置握手的测试玩家，沿用原生测试方式。
		var player = new ServerPlayer(level.getServer(), level, profile, cookie.clientInformation()) {};
		var connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		NetworkRegistry.configureMockConnection(connection);
		level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setGameMode(GameType.SURVIVAL);
		helper.assertTrue(player.gameMode() == GameType.SURVIVAL && !player.isCreative()
				&& !player.getAbilities().instabuild && player.getAbilities().mayBuild, "Expected survival test player");
		return player;
	}

	public static void bigRedSections(GameTestHelper helper) {
		// The two-tick check starts only after the whole loose line can receive entity ticks.
		PropPhysicsGameTests.inTickingArea(helper, new BlockPos(1, 8, 1), 4, 4, () -> checkBigRedSections(helper));
	}

	private static void checkBigRedSections(GameTestHelper helper) {
		var level = helper.getLevel();
		var player = survivalPlayer(helper);
		var hand = InteractionHand.MAIN_HAND;
		player.setPos(helper.absolutePos(new BlockPos(1, 8, 1)).getCenter());
		player.setYRot(0);
		player.setXRot(0);
		ProjectileCollisionChecks.verify(helper, player);
		Vec3 origin = FuseExposure.handPoint(player, hand).add(0, 0, -1.4);
		ItemStack spool = new ItemStack(YearEchoItems.BIG_RED_FIRECRACKER.get());
		player.setItemInHand(hand, spool);
		helper.assertTrue(BigRedFirecracker.place(level, player, hand, origin)
				&& BigRedFirecrackerItem.remaining(spool) == 199, "First section was not charged");
		var red = BigRedFirecracker.pulledBy(player);
		helper.assertTrue(red != null && !red.section(0).pinned(), "Free end was anchored");
		red.tick();
		helper.assertTrue(red.size() == 6 && BigRedFirecrackerItem.remaining(spool) == 194, "Incorrect hand feed");
		red.interact(player, hand, red.position());
		helper.assertTrue(red.holder() == null, "Right click failed to release");
		red.igniteNear(level, player.getUUID(), red.point(0, 1), 15);
		player.setPos(red.point(3, 1).add(0, 0.25, 0));
		player.setXRot(90);
		red.skipAttackInteraction(player);
		var area = new AABB(origin, origin).inflate(3);
		var runs = BigRedFirecracker.near(level, area);
		helper.assertTrue(runs.size() == 2 && red.size() == 3 && red.isBurning(), "Emergency cut lost the lit run");
		var safe = runs.stream().filter(run -> run != red).findFirst().orElseThrow();
		helper.assertTrue(!safe.isBurning() && safe.size() == 3, "Emergency cut did not isolate the unlit run");
		player.setItemInHand(hand, new ItemStack(Items.HONEYCOMB));
		safe.interact(player, hand, safe.position());
		player.setItemInHand(hand, ItemStack.EMPTY);
		safe.interact(player, hand, safe.position());
		helper.assertTrue(safe.isRemoved() && BigRedFirecrackerItem.remaining(player.getItemInHand(hand)) == 3
				&& FirecrackerWaterproof.hasCoating(player.getItemInHand(hand)), "Recovery lost wax or length");
		red.igniteNear(level, player.getUUID(), red.point(1, 1), 1);
		helper.assertTrue(red.section(0).burning() && red.section(1).burning(), "Multiple ignition points lost");
		var saved = TestEntityData.save(red);
		var restored = new BigRedFirecracker(YearEchoEntityTypes.BIG_RED_FIRECRACKER.get(), level);
		TestEntityData.load(restored, saved);
		helper.assertTrue(restored.size() == 3 && restored.section(1).remaining(level.getGameTime(), 0) == 1
				&& restored.point(2, 1).equals(red.point(2, 1)), "Section persistence lost position or fuse");
		var shape = EntityContactBoxes.at(restored);
		helper.assertTrue(shape.parts().size() == 3 && shape.parts().get(2).center().equals(restored.point(2, 1)),
				"Cut changed section collision geometry");
		Vec3 farVelocity = restored.sectionVelocity(2);
		Vec3 nearVelocity = restored.sectionVelocity(0);
		var blast = new BlastField(level, restored.point(0, 1), 1, 1);
		helper.assertTrue(restored.applyBlastImpulse(blast, BigRedFirecracker.SECTION_STEP, 1, 1)
				&& restored.sectionVelocity(0).y > nearVelocity.y && restored.sectionVelocity(2).equals(farVelocity),
				"Local blast must only move nearby sections");
		Vec3 wet = red.point(0, 1);
		helper.assertTrue(red.splash(level, new AABB(wet, wet).inflate(0.1), wet, 1)
				&& !red.section(0).burning() && red.section(1).burning(), "Water extinguished another section");
		var shortRoll = new ItemStack(YearEchoItems.BIG_RED_FIRECRACKER.get());
		BigRedFirecrackerItem.setRemaining(shortRoll, 1);
		player.setItemInHand(hand, shortRoll);
		player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SLIME_BALL));
		var support = BlockPos.containing(origin).above(3);
		level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
		var wall = support.getCenter().add(0.5 + BigRedFirecracker.HEIGHT / 2, 0, 0);
		helper.assertTrue(BigRedFirecracker.place(level, player, hand, wall, support)
				&& shortRoll.isEmpty() && player.getOffhandItem().isEmpty(), "Slime or last section not consumed");
		var pinned = BigRedFirecracker.near(level, new AABB(wall, wall).inflate(0.1)).getFirst();
		helper.assertTrue(pinned.holder() == null && pinned.section(0).pinned(), "Exhausted roll did not release");
		helper.assertTrue(pinned.inverseMass(0) == 0 && !pinned.applyBlastImpulse(wall, 1, 1, 1),
				"Blast dislodged a glued section");
		level.removeBlock(support, false);
		pinned.tick();
		helper.assertTrue(!pinned.section(0).pinned() && pinned.point(0, 1).y < wall.y, "Removed support retained pin");
		pinned.discard();
		level.getServer().getPlayerList().remove(player);
		int beforeBurst = red.tickCount;
		helper.runAfterDelay(2, () -> {
			var halves = BigRedFirecracker.near(level, area);
			helper.assertTrue(halves.size() == 2 && halves.stream().allMatch(run -> run.size() == 1 && run.isBurning()),
					"Middle burst did not split and spread in both directions: original ticks=" + (red.tickCount - beforeBurst)
							+ ", runs=" + halves.stream().map(run -> run.size() + "/" + run.isBurning()).toList());
			halves.forEach(BigRedFirecracker::discard);
			helper.succeed();
		});
	}

	public static void fuseWeather(GameTestHelper helper) {
		var level = helper.getLevel();
		BlockPos pos = helper.absolutePos(new BlockPos(0, 28, 0));
		var biome = level.getBiome(pos);
		float rain = level.getRainLevel(1);
		var player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setPos(pos.getBottomCenter().add(0, 0, 0.4));
		player.setYRot(0);
		var box = new AABB(pos);
		var thrown = new ThrownFirecracker(YearEchoEntityTypes.FIRECRACKER_NORMAL.get(), level);
		var tube = new FireworkTubeEntity(YearEchoEntityTypes.FIREWORK_TUBE_NORMAL.get(), level);
		thrown.setPos(pos.getBottomCenter());
		tube.setPos(pos.getBottomCenter());
		var from = pos.offset(-6, -6, -6);
		var to = pos.offset(6, 8, 6);
		level.setRainLevel(1);
		try {
			for (var climate : List.of(Biomes.PLAINS, Biomes.SNOWY_PLAINS)) {
				FillBiomeCommand.fill(level, from, to, level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(climate));
				float chance = climate == Biomes.PLAINS ? 0.7F : 0.0F;
				helper.assertTrue(FuseExposure.exposure(level, pos.getBottomCenter(), box) == chance
						&& FuseExposure.heldExposure(level, player) == chance, "Open precipitation " + climate);
				for (var roof : List.of(Blocks.STONE, Blocks.GLASS, Blocks.STONE_SLAB, Blocks.OAK_TRAPDOOR, Blocks.OAK_LEAVES)) {
					for (int height : List.of(1, 3)) {
						BlockPos cover = pos.above(height);
						level.setBlockAndUpdate(cover, roof.defaultBlockState());
						helper.assertTrue(FuseExposure.exposure(level, pos.getBottomCenter(), box) == 0, "Covered boundary " + roof);
						for (var entity : List.of(thrown, tube)) {
							helper.assertTrue(FuseExposure.exposure(level, entity.position(), entity.getBoundingBox()) == 0,
									"Covered " + entity.getType() + " under " + roof);
						}
						level.removeBlock(cover, false);
						cover = cover.above();
						level.setBlockAndUpdate(cover, roof.defaultBlockState());
						helper.assertTrue(FuseExposure.heldExposure(level, player) == 0, "Covered player facing out " + roof);
						level.removeBlock(cover, false);
					}
				}
			}
		} finally {
			level.setRainLevel(rain);
			FillBiomeCommand.fill(level, from, to, biome);
		}
		helper.succeed();
	}

	public static void festivalSettlement(GameTestHelper helper) {
		var level = helper.getLevel();
		var pos = helper.absolutePos(new BlockPos(0, 28, 0));
		helper.assertTrue(YearEchoItems.IRON_BASIN.get().getDefaultInstance().getMaxStackSize() == 64, "Iron basin stack size");
		checkEnvelopeContainers(helper);
		var blank = new ItemStack(YearEchoItems.RED_ENVELOPE.get(), 2);
		var gift = new ItemStack(YearEchoItems.COPPER_COIN.get(), 6);
		var sealed = RedEnvelopeItem.seal(blank, gift, "新春快乐");
		helper.assertTrue(!RedEnvelopeItem.sealed(blank) && sealed.getCount() == 1
				&& !RedEnvelopeItem.accepts(sealed), "Envelope mutated its template or allowed nesting");
		helper.assertTrue(!sealed.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT)
				.shows(DataComponents.CONTAINER), "Sealed envelope exposed its gift");
		var taken = RedEnvelopeItem.gift(sealed);
		helper.assertTrue(taken.is(YearEchoItems.COPPER_COIN.get()) && taken.getCount() == 6, "Wrong envelope contents");
		taken.shrink(1);
		helper.assertTrue(RedEnvelopeItem.gift(sealed).getCount() == 6, "Gift aliases the sealed contents");
		for (var dish : List.of(YearEchoBlocks.WHOLE_FISH.get(), YearEchoBlocks.POON_CHOI.get(),
				YearEchoBlocks.RICE_CAKE.get(), YearEchoBlocks.FRIED_RICE_CAKE.get(),
				YearEchoBlocks.RICE_CAKE_WITH_SAUCE.get(), YearEchoBlocks.FRIED_RICE_CAKE_WITH_SAUCE.get(),
				YearEchoBlocks.KITCHEN_GOD_CANDY.get(), YearEchoBlocks.LABA_GARLIC.get(), YearEchoBlocks.LABA_PORRIDGE.get())) {
			var feast = (FeastBlock) dish;
			var full = dish.defaultBlockState();
			helper.assertTrue(full.getValue(feast.portions()) == feast.capacity() && Block.getDrops(full, level, pos, null).size() == 1,
					"Full platter must be recoverable");
			int remaining = feast.capacity() - 1;
			if (remaining > 0) {
				List<ItemStack> partial = Block.getDrops(full.setValue(feast.portions(), remaining), level, pos, null);
				helper.assertTrue(partial.size() == 1 && KitchenData.servings(partial.get(0), feast.capacity()) == remaining,
						"A partly eaten dish did not preserve its portions");
			}
		}
		var stand = YearEchoBlocks.GUZHENG_STAND.get().defaultBlockState();
		var fullStand = stand.setValue(GuzhengStandBlock.HAS_GUZHENG, true);
		helper.assertTrue(Block.getDrops(stand, level, pos, null).size() == 1 && Block.getDrops(fullStand, level, pos, null)
				.stream().filter(stack -> stack.is(YearEchoItems.GUZHENG.get())).count() == 1, "Incorrect guzheng return");
		var caishen = new Caishen(YearEchoEntityTypes.CAISHEN.get(), level);
		helper.assertTrue(caishen.getPickResult().is(YearEchoItems.GOLD_INGOT_SYCEE.get()), "Missing statue offering");
		helper.assertTrue(new NianBeast(YearEchoEntityTypes.NIAN_BEAST.get(), level).isAlive()
				&& caishen.isAlive()
				&& new FestivalChild(YearEchoEntityTypes.FESTIVAL_CHILD.get(), level).isAlive(), "Missing festival attributes");
		level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
		level.setBlockAndUpdate(pos, YearEchoBlocks.GREEN_FUSE.get().defaultBlockState());
		var wire = (FuseWireBlockEntity) level.getBlockEntity(pos);
		helper.assertTrue(wire != null && wire.startBurningFromEdge(level, null, null) && wire.extinguish(level)
				&& !wire.isBurning() && !wire.extinguish(level), "Extinguishing a fuse must be idempotent");
		level.removeBlock(pos, false);
		var red = new BigRedFirecracker(YearEchoEntityTypes.BIG_RED_FIRECRACKER.get(), level);
		red.setPos(pos.getBottomCenter());
		helper.assertTrue(level.addFreshEntity(red) && red.ignite(level, null) && !red.ignite(level, null),
				"Big Red was not lit exactly once");
		helper.runAfterDelay(BigRedFirecracker.INITIAL_DELAY + 1, () -> {
			helper.assertTrue(red.isRemoved() && level.isEmptyBlock(pos), "Big Red remained after the burst");
			level.removeBlock(pos.below(), false);
			helper.succeed();
		});
	}

	private static void checkEnvelopeContainers(GameTestHelper helper) {
		for (var item : List.of(Items.BUNDLE, Items.SHULKER_BOX, Items.CHEST, Items.ENDER_CHEST, Items.HOPPER,
				Items.CAMPFIRE, Items.BREWING_STAND, Items.CHISELED_BOOKSHELF, Items.BARREL, Items.FURNACE)) {
			helper.assertTrue(!RedEnvelopeItem.accepts(new ItemStack(item)), "Envelope accepted a container: " + item);
		}
		var pot = new ItemStack(Items.DECORATED_POT);
		helper.assertTrue(RedEnvelopeItem.accepts(pot), "Empty decorative gift refused");
		var coin = new ItemStack(YearEchoItems.COPPER_COIN.get());
		pot.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(coin)));
		helper.assertTrue(!RedEnvelopeItem.accepts(pot), "Envelope accepted a loaded pot");
	}

	private static void checkFuseResume(GameTestHelper helper, ServerPlayer player) {
		var level = helper.getLevel();
		long now = FuseState.now(level);
		var stack = new ItemStack(YearEchoItems.FIRECRACKER_NORMAL.get());
		FuseInventory.write(stack, FuseState.ignite(level, player.getUUID()).withRemaining(now, 9));
		FuseExposure.pause(stack, now);
		helper.assertTrue(FuseInventory.read(stack) == null && FirecrackerItem.igniteStack(stack, player)
				&& FuseInventory.read(stack).remaining(now) == 9, "Hand-held cracker restarted after water");
		var pos = helper.absolutePos(new BlockPos(0, 52, 0));
		var stage = new TwoStageFirecrackerEntity(YearEchoEntityTypes.FIRECRACKER_TWO_STAGE.get(), level);
		stage.setPos(pos.getCenter());
		stage.ignite(player.getUUID());
		int full = stage.getFuseTicks();
		helper.assertTrue(full > 7 && !stage.splashFuse(level, 0), "Dry stage lost fuse time");
		stage.setFuseTicks(7);
		helper.assertTrue(stage.splashFuse(level, 1) && !stage.isIgnited(), "Water did not pause the stage");
		TestEntityData.load(stage, TestEntityData.save(stage));
		var placed = new TwoStageFirecrackerEntity(YearEchoEntityTypes.FIRECRACKER_TWO_STAGE.get(), level);
		placed.setPos(pos.getCenter());
		placed.loadProgram(stage.recoveryStack());
		placed.ignite(player.getUUID());
		helper.assertTrue(placed.getFuseTicks() == 7 && placed.getFuseTotalTicks() == full
				&& FuseExposure.takeRemaining(placed.recoveryStack()) == 0, "Recovered stage forgot its remaining fuse");
		var old = level.getBlockState(pos);
		try {
			level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
			helper.assertTrue(!FuseExposure.canLight(placed, stack)
					&& FuseExposure.canLight(placed, FirecrackerWaterproof.applyCoating(stack)), "Underwater ignition gate");
			placed.setWaterproof(true);
			helper.assertTrue(!placed.splashFuse(level, 1) && placed.getFuseTicks() == 7, "Waxed stage extinguished");
		} finally {
			level.setBlockAndUpdate(pos, old);
			placed.discard();
			stage.discard();
		}
	}

	private static void checkStageImpact(GameTestHelper helper, ServerPlayer player, boolean sideways) {
		var level = helper.getLevel();
		var start = helper.absolutePos(new BlockPos(0, 52, 0)).getCenter();
		var stage = new TwoStageFirecrackerEntity(YearEchoEntityTypes.FIRECRACKER_TWO_STAGE.get(), level);
		Vec3 direction = sideways ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
		stage.setPos(start);
		if (sideways) {
			stage.setPhysicsRotation(new org.joml.Quaternionf().rotationZ((float) (-Math.PI / 2)));
		}
		Vec3 end = start.add(direction.scale(1.2));
		var target = new ArmorStand(level, end.x, end.y, end.z);
		try {
			helper.assertTrue(level.addFreshEntity(target), "Cannot add two-stage impact target");
			stage.ignite(player.getUUID());
			stage.setFuseTicks(0);
			stage.setDeltaMovement(direction);
			stage.tick();
			helper.assertTrue(stage.isRemoved() && stage.getFlightTicks() == 1, "Second burst missed the target");
			var key = YearEcho.id(FestivalCatalogue.entry(7).path());
			helper.assertTrue(FestivalProgress.hasCompleted(player, key) == sideways, "Sideways impact attribution");
		} finally {
			stage.discard();
			target.discard();
		}
	}

	public static void festivalProgression(GameTestHelper helper) {
		var player = survivalPlayer(helper);
		AchievementChecks.run(player);
		checkFuseResume(helper, player);
		checkStageImpact(helper, player, false);
		checkStageImpact(helper, player, true);
		ChainProgressChecks.verify(helper, player);
		HearthGameTests.verify(helper, player);
		CreativeSlotChecks.verify(helper, player);
		var level = helper.getLevel();
		var pos = helper.absolutePos(new BlockPos(0, 30, 0));
		level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
		player.getAbilities().invulnerable = false;
		player.getFoodData().setFoodLevel(10);
		var platter = YearEchoBlocks.RICE_CAKE.get().defaultBlockState();
		var portions = ((FeastBlock) platter.getBlock()).portions();
		level.setBlockAndUpdate(pos, platter);
		player.setPos(pos.east().getCenter());
		var hit = new BlockHitResult(pos.getCenter(), Direction.UP, pos, false);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
		platter.useWithoutItem(level, player, hit);
		helper.assertTrue(level.getBlockState(pos) == platter, "Held item consumed a serving");
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		platter.useWithoutItem(level, player, hit);
		platter.useWithoutItem(level, player, hit);
		helper.assertTrue(level.getBlockState(pos).getValue(portions) == 4, "A stale interaction consumed a second portion");
		level.getBlockState(pos).useWithoutItem(level, player, hit);
		helper.assertTrue(level.getBlockState(pos).getValue(portions) == 3, "A fresh serving was on cooldown");
		level.removeBlock(pos, false);
		var wholeFish = YearEchoItems.WHOLE_FISH.get();
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(wholeFish));
		var table = new BlockHitResult(pos.below().getCenter(), Direction.UP, pos.below(), false);
		var placement = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, player.getMainHandItem(), table);
		helper.assertTrue(wholeFish.place(placement).consumesAction(), "Could not place a fresh fish");
		var fish = level.getBlockState(pos);
		helper.assertTrue(fish.is(YearEchoBlocks.WHOLE_FISH.get()) && fish.getValue(FeastBlock.SERVINGS) == 1
				&& player.getMainHandItem().isEmpty(), "Fresh fish must consume one item and serve one diner");
		player.getFoodData().setFoodLevel(20);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE, 2));
		player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.BOW));
		fish.useWithoutItem(level, player, hit);
		helper.assertTrue(level.getBlockState(pos) == fish && player.getMainHandItem().getCount() == 2
				&& player.getOffhandItem().is(Items.BOW), "Held item changed the fish or inventory");
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		helper.assertTrue(fish.useWithoutItem(level, player, hit).consumesAction(), "Full diner could not take the last fish serving");
		helper.assertTrue(!fish.useWithoutItem(level, player, hit).consumesAction(), "Stale fish served twice");
		var plate = level.getBlockState(pos);
		helper.assertTrue(plate.is(YearEchoBlocks.PORCELAIN_PLATE.get()) && Block.getDrops(plate, level, pos, null)
				.stream().anyMatch(stack -> stack.is(YearEchoItems.PORCELAIN_PLATE.get())), "Missing porcelain plate");
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		level.removeBlock(pos, false);
		level.removeBlock(pos.below(), false);
		player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
		ChainProgressChecks.verifyLive(helper, player);
	}

	private static void checkSparklerRecipes(GameTestHelper helper) {
		var level = helper.getLevel();
		var manager = level.getServer().getRecipeManager();
		var white = YearEchoItems.FIREWORK_SPARKLER.get();
		var materials = CraftingInput.of(1, 3, List.of(new ItemStack(Items.STICK),
				new ItemStack(Items.PAPER), new ItemStack(Items.GUNPOWDER)));
		helper.assertTrue(YearEchoItems.SPARKLERS.size() == 16, "Incomplete sparkler palette");
		YearEchoItems.SPARKLERS.forEach((color, entry) -> {
			var key = ResourceKey.create(Registries.RECIPE, entry.getId());
			var recipe = (CraftingRecipe) manager.byKey(key).orElseThrow().value();
			if (entry.get() == white) {
				var batch = recipe.assemble(materials);
				helper.assertTrue(recipe.matches(materials, level) && batch.is(white) && batch.getCount() == 4, "White sparkler recipe");
				return;
			}
			var id = Identifier.withDefaultNamespace(color.getName() + "_dye");
			var dye = new ItemStack(BuiltInRegistries.ITEM.getOptional(id).orElseThrow());
			var stick = new ItemStack(white);
			var input = CraftingInput.of(2, 1, List.of(dye, stick));
			var result = recipe.assemble(input);
			helper.assertTrue(recipe.matches(input, level) && result.is(entry.get()) && result.getCount() == 1
					&& result.getItem() != white && entry.get().color() == color, "Sparkler dye " + color);
			long now = FuseState.now(level);
			stick.set(YearEchoDataComponents.FUSE.get(), FuseState.igniteAt(now, null, SparklerItem.BURN_DURATION));
			helper.assertTrue(!recipe.matches(input, level), "Dyed burning sparkler");
			SparklerItem.extinguish(stick, now + 120);
			helper.assertTrue(!recipe.matches(input, level), "Dyed used sparkler");
		});
	}

	public static void lanternAndIncense(GameTestHelper helper) {
		checkSparklerRecipes(helper);
		var level = helper.getLevel();
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		var pos = helper.absolutePos(new BlockPos(0, 34, 0));
		var hand = InteractionHand.MAIN_HAND;
		player.setPos(pos.getCenter());
		level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
		level.removeBlock(pos.east(), false);
		for (var lantern : List.of(YearEchoBlocks.RED_LANTERN.get(), YearEchoBlocks.FESTIVAL_LANTERN.get())) {
			var lamp = new ItemStack(lantern);
			for (var face : Direction.values()) {
				var support = pos.relative(face.getOpposite());
				level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
				var context = new BlockPlaceContext(player, hand, lamp, new BlockHitResult(support.getCenter(), face, support, false));
				helper.assertTrue((lantern.getStateForPlacement(context) != null) == (face == Direction.DOWN), "Lamp face " + face);
			}
			level.removeBlock(pos.east(), false);
			level.setBlockAndUpdate(pos, lantern.getStateForPlacement(new BlockPlaceContext(player, hand, lamp,
					new BlockHitResult(pos.above().getCenter(), Direction.DOWN, pos.above(), false))));
			var state = level.getBlockState(pos);
			helper.assertTrue(state.getCollisionShape(level, pos).isEmpty() && FestivalFixture.light(state) == 11, "Lantern defaults");
			helper.assertTrue(level.getBlockEntity(pos) instanceof FestivalFixture.Display, "Missing lantern renderer host");
			IncenseItem.interact(level, pos, player, hand);
			helper.assertTrue(FestivalFixture.light(level.getBlockState(pos)) == 0, "Manual lamp switch");
			IncenseItem.interact(level, pos, player, hand);
			level.setBlockAndUpdate(pos.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
			helper.assertTrue(FestivalFixture.light(level.getBlockState(pos)) == 11, "Redstone lamp on");
			level.removeBlock(pos.east(), false);
			helper.assertTrue(FestivalFixture.light(level.getBlockState(pos)) == 0, "Redstone lamp off");
			level.removeBlock(pos.north(), false);
			helper.assertTrue(level.getBlockState(pos).is(lantern), "Side wall supported the lantern");
			level.removeBlock(pos.above(), false);
			helper.assertTrue(level.isEmptyBlock(pos), "Floating lamp after ceiling removal");
		}
		level.setBlockAndUpdate(pos, YearEchoBlocks.INCENSE_BURNER.get().defaultBlockState());
		player.setItemInHand(hand, new ItemStack(YearEchoItems.INCENSE.get(), 4));
		for (int count = 1; count <= 3; count++) {
			IncenseItem.interact(level, pos, player, hand);
			helper.assertTrue(level.getBlockState(pos).getValue(FestivalFixture.COUNT) == count, "Incense count " + count);
		}
		IncenseItem.interact(level, pos, player, hand);
		helper.assertTrue(player.getItemInHand(hand).getCount() == 1, "Burner consumed a fourth stick");
		player.setItemInHand(hand, new ItemStack(Items.TORCH));
		IncenseItem.interact(level, pos, player, hand);
		for (int count = 1; count <= 3; count++) {
			helper.assertTrue(FestivalFixture.light(level.getBlockState(pos).setValue(FestivalFixture.COUNT, count)) == 5 * count,
					"Lit burner brightness " + count);
		}
		level.removeBlock(pos, false);
		var incense = YearEchoItems.INCENSE.get();
		player.setItemInHand(hand, new ItemStack(incense));
		player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH));
		incense.use(level, player, hand);
		ItemStack litIncense = player.getItemInHand(hand).copy();
		helper.assertTrue(IncenseItem.isLit(litIncense) && !litIncense.isDamageableItem()
				&& !litIncense.has(YearEchoDataComponents.FUSE.get()), "Incense must have no burn timer or durability");
		player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(incense, 2));
		incense.use(level, player, InteractionHand.OFF_HAND);
		helper.assertTrue(IncenseItem.isLit(player.getOffhandItem()) && player.getOffhandItem().getCount() == 1
				&& IncenseItem.isLit(player.getItemInHand(hand)), "Incense failed to light one stick in the other hand");
		player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
		checkWorldIgnition(helper, player, litIncense, pos.above(4));
		checkClusters(helper, player, pos.above(14));
		player.setItemInHand(hand, litIncense.copy());
		player.setShiftKeyDown(true);
		var support = pos.below();
		for (var face : List.of(Direction.UP, Direction.EAST)) {
			var target = support.relative(face);
			level.removeBlock(target, false);
			var hit = new BlockHitResult(support.getCenter(), face, support, false);
			incense.useOn(new BlockPlaceContext(player, hand, player.getItemInHand(hand), hit));
			var placed = level.getBlockState(target);
			helper.assertTrue(placed.is(incense.getBlock()) && placed.getValue(BlockStateProperties.FACING) == face, "Incense face " + face);
			if (face == Direction.UP) {
				helper.assertTrue(IncenseItem.isSource(placed), "Lit incense lost its flame when placed");
			} else {
				helper.assertTrue(!IncenseItem.isSource(placed), "Unlit wall incense lit itself");
				player.setItemInHand(hand, litIncense.copy());
				helper.assertTrue(IncenseItem.interact(level, target, player, hand) && IncenseItem.isSource(level.getBlockState(target))
						&& IncenseItem.isLit(player.getItemInHand(hand)), "Hand incense failed to light placed incense");
			}
			player.setItemInHand(hand, new ItemStack(incense));
			helper.assertTrue(IncenseItem.interact(level, target, player, hand) && IncenseItem.isLit(player.getItemInHand(hand)),
					"Placed incense failed to light held incense");
			helper.assertTrue(!IncenseItem.interact(level, target, player, hand), "Relit burning incense");
			for (var item : List.of(YearEchoItems.FIRECRACKER_LARGE.get(), YearEchoItems.FIRECRACKER_TWO_STAGE.get(),
					YearEchoItems.FIRECRACKER_CHAIN.get(), YearEchoItems.FIREWORK_TUBE_LARGE.get(),
					YearEchoItems.FIREWORK_TUBE_NORMAL.get(), Items.FIREWORK_ROCKET)) {
				var prop = PropPlacement.createPreview(player, new ItemStack(item));
				prop.setPos(target.getCenter());
				helper.assertTrue(FuseIgnitionUtil.isTouchingFireHazard(level, prop), "Incense contact missed " + item);
			}
			checkIgnition(helper, player, target, litIncense);
			player.setItemInHand(hand, new ItemStack(incense));
		}
		helper.succeed();
	}

	private static void checkClusters(GameTestHelper helper, Player player, BlockPos origin) {
		var level = helper.getLevel();
		var hand = InteractionHand.MAIN_HAND;
		var support = origin.above();
		var hit = new BlockHitResult(support.getCenter(), Direction.DOWN, support, false);
		for (var cell : BlockPos.betweenClosed(origin.offset(-1, -2, -1), origin.offset(2, 0, 1))) {
			level.removeBlock(cell, false);
		}
		for (ClusterLantern lantern : List.of(YearEchoBlocks.MEDIUM_RED_LANTERN.get(), YearEchoBlocks.LARGE_RED_LANTERN.get(),
				YearEchoBlocks.MEDIUM_FESTIVAL_LANTERN.get(), YearEchoBlocks.LARGE_FESTIVAL_LANTERN.get())) {
			var stack = new ItemStack(lantern, 2);
			player.setItemInHand(hand, stack);
			var item = (BlockItem) stack.getItem();
			var corner = origin.offset(1, 1 - lantern.size, 1);
			var low = corner.offset(1 - lantern.size, 0, 1 - lantern.size);
			var high = origin.offset(1, 0, 1);
			level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
			level.setBlockAndUpdate(corner, Blocks.STONE.defaultBlockState());
			var blocked = new BlockPlaceContext(player, hand, stack, hit);
			helper.assertTrue(level.isEmptyBlock(origin) && level.getBlockState(corner).is(Blocks.STONE), "Invalid test space " + origin);
			helper.assertTrue(lantern.getStateForPlacement(blocked) == null, "Preview ignored obstruction " + lantern);
			item.place(blocked);
			helper.assertTrue(level.isEmptyBlock(origin), "Obstructed lantern placed " + level.getBlockState(origin));
			helper.assertTrue(stack.getCount() == 2, "Obstructed placement consumed item " + stack);
			level.removeBlock(corner, false);
			item.place(new BlockPlaceContext(player, hand, stack, hit));
			helper.assertTrue(stack.getCount() == 1 && level.getBlockEntity(origin) instanceof FestivalFixture.Display, "Missing cluster anchor");
			helper.assertTrue(!IncenseItem.interact(level, corner, player, hand), "Occupied hand toggled a lantern");
			player.setItemInHand(hand, ItemStack.EMPTY);
			helper.assertTrue(FestivalFixture.light(level.getBlockState(corner)) == (lantern.size == 2 ? 13 : 15), "Dark on placement");
			helper.assertTrue(IncenseItem.interact(level, corner, player, hand) && FestivalFixture.light(level.getBlockState(origin)) == 0,
					"Corner switch failed");
			helper.assertTrue(IncenseItem.interact(level, corner, player, hand), "Corner relight failed");
			for (var cell : BlockPos.betweenClosed(low, high)) {
				var state = level.getBlockState(cell);
				helper.assertTrue(state.is(lantern) && lantern.anchor(cell, state).equals(origin) && FestivalFixture.light(state) == (lantern.size == 2 ? 13 : 15),
						"Incorrect lantern cell " + cell);
				helper.assertTrue((level.getBlockEntity(cell) != null) == origin.equals(cell), "Duplicate renderer host");
			}
			IncenseItem.interact(level, origin, player, hand);
			level.setBlockAndUpdate(corner.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
			helper.assertTrue(FestivalFixture.light(level.getBlockState(origin)) == (lantern.size == 2 ? 13 : 15), "Corner power missed");
			level.removeBlock(corner.east(), false);
			helper.assertTrue(FestivalFixture.light(level.getBlockState(low)) == 0, "Stale cluster power");
			level.destroyBlock(corner, true);
			for (var cell : BlockPos.betweenClosed(low, high)) { helper.assertTrue(level.isEmptyBlock(cell), "Orphan part " + cell); }
			var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(origin).inflate(4), drop -> drop.getItem().is(item));
			helper.assertTrue(drops.size() == 1 && drops.get(0).getItem().getCount() == 1, "Expected a single lantern drop");
			player.setItemInHand(hand, stack);
			item.place(new BlockPlaceContext(player, hand, stack, hit));
			helper.assertTrue(level.getBlockState(corner).is(lantern), "Re-placement failed");
			level.removeBlock(support, false);
			for (var cell : BlockPos.betweenClosed(low, high)) { helper.assertTrue(level.isEmptyBlock(cell), "Floating part " + cell); }
		}
	}

	private static void checkWorldIgnition(GameTestHelper helper, Player player, ItemStack incense, BlockPos pos) {
		var level = helper.getLevel();
		var hand = InteractionHand.MAIN_HAND;
		level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
		var hit = new BlockHitResult(pos.getCenter(), Direction.UP, pos, false);
		for (var wire : List.of(YearEchoBlocks.GREEN_FUSE.get(), YearEchoBlocks.YELLOW_FUSE.get(), YearEchoBlocks.RED_FUSE.get(), YearEchoBlocks.WHITE_FUSE.get())) {
			level.setBlockAndUpdate(pos, wire.defaultBlockState());
			player.setItemInHand(hand, new ItemStack(YearEchoItems.INCENSE.get()));
			level.getBlockState(pos).useItemOn(player.getItemInHand(hand), level, player, hand, hit);
			helper.assertTrue(!level.getBlockState(pos).getValue(BlockStateProperties.LIT), "Unlit incense started wire");
			player.setItemInHand(hand, incense);
			level.getBlockState(pos).useItemOn(player.getItemInHand(hand), level, player, hand, hit);
			helper.assertTrue(level.getBlockState(pos).getValue(BlockStateProperties.LIT), "Incense did not start " + wire);
			level.removeBlock(pos, false);
		}
		for (var item : List.of(YearEchoItems.FIRECRACKER_NORMAL.get(), YearEchoItems.FIRECRACKER_LARGE.get(), YearEchoItems.FIREWORK_TUBE_NORMAL.get())) {
			var prop = PropPlacement.createPreview(player, new ItemStack(item));
			helper.assertTrue(prop != null, "Missing placed form " + item);
			prop.setPos(pos.getCenter());
			prop.interact(player, hand, pos.getCenter());
			boolean lit = prop instanceof ThrownFirecracker cracker ? cracker.isLit() : ((FireworkTubeEntity) prop).isIgnited();
			helper.assertTrue(lit, "Incense did not light placed " + item);
		}
		helper.assertTrue(IncenseItem.isLit(incense) && incense.getCount() == 1, "World interaction consumed incense");
	}

	private static void checkHeadArmor(GameTestHelper helper) {
		var position = helper.absolutePos(new BlockPos(0, 34, 0)).getCenter();
		var stand = new ArmorStand(helper.getLevel(), position.x, position.y, position.z);
		for (var item : List.of(YearEchoItems.IRON_BASIN.get(), Items.BUCKET)) {
			stand.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(item));
			stand.tick();
			helper.assertTrue(stand.getArmorValue() == 0, "Hand armor bonus " + item);
			stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(item));
			stand.tick();
			helper.assertTrue(stand.getArmorValue() == 1, "Expected one point of head armor " + item);
			stand.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
			stand.tick();
			helper.assertTrue(stand.getArmorValue() == 0, "Armor remained after removal " + item);
		}
		stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.WATER_BUCKET));
		stand.tick();
		helper.assertTrue(stand.getArmorValue() == 0, "Water bucket granted armor");
	}

	private static void checkIgnition(GameTestHelper helper, Player player, BlockPos target, ItemStack incense) {
		var level = helper.getLevel();
		var hand = InteractionHand.MAIN_HAND;
		long now = FuseState.now(level);
		player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
		for (var item : List.of(YearEchoItems.FIRECRACKER_NORMAL.get(), YearEchoItems.FIRECRACKER_MATCH.get(),
				YearEchoItems.FIRECRACKER_LARGE.get(), YearEchoItems.FIRECRACKER_CHAIN.get())) {
			ItemStack stack = new ItemStack(item, 3);
			player.setItemInHand(hand, stack);
			helper.assertTrue(FuseIgnitionUtil.canIgnite(stack, incense), "Hand incense rejected " + item);
			helper.assertTrue(IncenseItem.interact(level, target, player, hand), "Placed incense rejected " + item);
			var fuse = FuseStackUtil.fuse(stack);
			int ticks = FirecrackerItem.isMatchCracker(stack) ? 20 : 100;
			if (item == YearEchoItems.FIRECRACKER_CHAIN.get()) {
				ticks = 46;
			}
			helper.assertTrue(stack.getCount() == 3 && fuse != null && fuse.remaining(now) == ticks, "Stack ignition " + item);
		}
		for (var item : List.of(YearEchoItems.FIRECRACKER_SNAP.get(), YearEchoItems.FIREWORK_TUBE_LARGE.get(),
				YearEchoItems.FIREWORK_TUBE_NORMAL.get(), YearEchoItems.FIRECRACKER_TWO_STAGE.get(), Items.FIREWORK_ROCKET)) {
			ItemStack stack = new ItemStack(item);
			player.setItemInHand(hand, stack);
			helper.assertTrue(!FuseIgnitionUtil.canIgnite(stack, incense), "Hand incense accepted " + item);
			helper.assertTrue(!IncenseItem.interact(level, target, player, hand) && FuseStackUtil.fuse(stack) == null,
					"Placed incense accepted " + item);
		}
		var torch = new ItemStack(Items.TORCH);
		helper.assertTrue(!FuseIgnitionUtil.canIgnite(new ItemStack(YearEchoItems.FIRECRACKER_SNAP.get()), torch), "Lit snap cracker");
		var sparkler = YearEchoItems.FIREWORK_SPARKLER.get();
		for (var source : List.of(torch, incense, incense)) {
			player.setItemInHand(hand, new ItemStack(sparkler, 2));
			player.setItemInHand(InteractionHand.OFF_HAND, source);
			sparkler.use(level, player, hand);
			helper.assertTrue(player.getOffhandItem().getCount() == 1 && IncenseItem.isLit(incense), "Consumed reusable igniter");
			var lit = player.getItemInHand(hand);
			helper.assertTrue(SparklerItem.isLit(lit) && lit.getCount() == 1 && SparklerItem.remaining(lit, now) == 300,
					"Single sparkler ignition " + source);
			helper.assertTrue(!IncenseItem.interact(level, target, player, hand), "Relit burning sparkler");
			SparklerItem.extinguish(lit, now + 120);
			helper.assertTrue(!SparklerItem.isLit(lit) && SparklerItem.remaining(lit, now + 500) == 180, "Lost saved burn time");
			helper.assertTrue(!FirecrackerWaterproof.canCoat(lit), "Waxable sparkler");
			player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
			helper.assertTrue(IncenseItem.interact(level, target, player, hand), "Placed incense refused sparkler");
			var resumed = player.getItemInHand(hand);
			helper.assertTrue(SparklerItem.isLit(resumed) && SparklerItem.remaining(resumed, now) == 180, "Sparkler restarted from full duration");
		}
		helper.assertTrue(IncenseItem.isSource(level.getBlockState(target)), "Repeated ignition extinguished incense");
	}

	public static void newPhysicalForms(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		var shooter = new ArmorStand(helper.getLevel(), 0, 0, 0);
		var release = helper.absolutePos(new BlockPos(0, 28, 0)).getCenter();
		var center = BlockPos.containing(release);
		for (var empty : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(3, 2, 1))) {
			helper.getLevel().setBlockAndUpdate(empty, Blocks.AIR.defaultBlockState());
		}
		shooter.setPos(release);
		helper.assertTrue(helper.getLevel().addFreshEntity(shooter) && helper.getLevel().getEntity(shooter.getId()) == shooter,
				"Missing launch test entity");
		var thrown = (ThrownFirecracker) PropPlacement.createPreview(player, new ItemStack(YearEchoItems.FIRECRACKER_NORMAL.get()));
		thrown.setPos(release.add(0, 0.8, 0));
		thrown.shootFromRotation(shooter, 0, 0, 0, 0.01F, 0);
		helper.assertTrue(thrown.ignoresLaunchContact(shooter) && !thrown.ignoresLaunchContact(player), "Incorrect launch exclusion");
		thrown.tick();
		helper.assertTrue(thrown.ignoresLaunchContact(shooter), "Throw collision enabled while overlapping: " + thrown.position() + " / " + release);
		thrown.setPos(release.add(2, 0.8, 0));
		thrown.tick();
		thrown.setPos(release.add(0, 0.8, 0));
		helper.assertTrue(!thrown.ignoresLaunchContact(shooter), "Return collision still suppressed");
		shooter.discard();
		checkSnapThrows(helper, player, release);
		checkHeadArmor(helper);
		FestivalInteractionChecks.verify(helper);
		checkBasinImpulse(helper, player, center);
		ItemStack lighter = new ItemStack(YearEchoItems.LIGHTER.get());
		helper.assertTrue(!(lighter.getItem() instanceof BlockItem) && FuseIgnitionUtil.isIgniter(lighter), "Lighter is a tool only");
		ItemStack large = new ItemStack(YearEchoItems.FIRECRACKER_LARGE.get());
		helper.assertTrue(!(large.getItem() instanceof FirecrackerItem) && PropPlacement.isPlaceable(large), "Large cracker throw path");
		var prop = (ThrownFirecracker) PropPlacement.createPreview(player, large);
		helper.assertTrue(prop.isLarge() && prop.getItem().is(large.getItem()), "Large cracker identity");
		helper.assertTrue(FirecrackerExplosion.DAMAGE_LARGE_CRACKER == 2 * FirecrackerExplosion.DAMAGE_STANDARD, "Damage ratio");
		ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
		helper.assertTrue(!PropPlacement.canPlace(player, rocket), "Normal vanilla rocket use intercepted");
		player.setShiftKeyDown(true);
		helper.assertTrue(PropPlacement.canPlace(player, rocket), "Sneak placement unavailable");
		var carrier = (FireworkTubeEntity) PropPlacement.createPreview(player, rocket);
		helper.assertTrue(carrier.isRocket() && carrier.getPickResult().is(Items.FIREWORK_ROCKET), "Wrong rocket recovered");
		carrier.setPos(helper.absolutePos(new BlockPos(0, 32, 0)).getCenter());
		carrier.detonateNow(helper.getLevel(), null);
		helper.assertTrue(carrier.isRemoved(), "Vanilla burst left the carrier alive");
		var star = new FireworkExplosion(FireworkExplosion.Shape.STAR, IntList.of(0xFFE049), IntList.of(0xF03A31), true, true);
		var payload = new Fireworks(2, List.of(star));
		rocket.set(DataComponents.FIREWORKS, payload);
		var decorated = (FireworkTubeEntity) PropPlacement.createPreview(player, rocket);
		helper.assertTrue(payload.equals(decorated.getFireworks()), "Rocket lost flight duration or custom star");
		decorated.setPos(helper.absolutePos(new BlockPos(0, 60, 0)).getCenter());
		decorated.detonateNow(helper.getLevel(), null);
		helper.assertTrue(decorated.isRemoved(), "Custom star burst left the carrier alive");
		PotChecks.run(helper, helper.absolutePos(new BlockPos(0, 48, 0)));
		// Turning a mounted rocket towards the player can put it in the next chunk.
		PropPhysicsGameTests.inTickingArea(helper, new BlockPos(0, 40, 0), 3, 3, () -> {
			SalvoChecks.run(helper, player, center.above(12));
			PotChecks.checkScheduledInsert(helper, player, center.above(20));
		});
	}

	private static void checkSnapThrows(GameTestHelper helper, Player player, Vec3 origin) {
		var level = helper.getLevel();
		var snap = YearEchoItems.FIRECRACKER_SNAP.get();
		var stack = new ItemStack(snap, 3);
		player.setPos(origin);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		for (int remaining = 2; remaining >= 1; remaining--) {
			snap.use(level, player, InteractionHand.MAIN_HAND);
			helper.assertTrue(player.isUsingItem() && stack.getCount() == remaining + 1, "Snap consumed before release");
			int held = remaining == 2 ? 0 : 20;
			stack.releaseUsing(level, player, stack.getUseDuration(player) - held);
			player.stopUsingItem();
			helper.assertTrue(!player.getCooldowns().isOnCooldown(stack), "Snap cracker added a cooldown");
			helper.assertTrue(stack.getCount() == remaining, "Snap cracker consumption");
		}
		var projectiles = level.getEntitiesOfClass(ThrownSnapCracker.class, new AABB(BlockPos.containing(origin)).inflate(3),
				projectile -> projectile.getOwner() == player);
		helper.assertTrue(projectiles.size() == 2, "Consecutive snap throws failed");
		helper.assertTrue(projectiles.stream().anyMatch(shot -> Math.abs(shot.getDeltaMovement().length() - 1.5) < 0.08),
				"Tap did not launch a snap cracker");
		helper.assertTrue(projectiles.stream().anyMatch(shot -> shot.getDeltaMovement().length() > 2.0),
				"Charging did not increase snap range");
		for (var projectile : projectiles) {
			projectile.discard();
		}
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
	}

	private static void checkBasinImpulse(GameTestHelper helper, Player player, BlockPos center) {
		for (var item : List.of(YearEchoItems.IRON_BASIN.get(), Items.BUCKET)) {
			var stack = new ItemStack(item);
			var origin = center.getCenter();
			var open = launchBasin(player, stack, origin);
			helper.assertTrue(open.y > 3 * open.horizontalDistance(), "Impulse from underneath should lift the basin");
			for (var side : Direction.Plane.HORIZONTAL) {
				helper.getLevel().setBlockAndUpdate(center.relative(side), Blocks.STONE.defaultBlockState());
			}
			var enclosed = launchBasin(player, stack, origin);
			helper.assertTrue(enclosed.y > open.y, "Surrounding walls did not increase lift");
			for (var side : Direction.Plane.HORIZONTAL) {
				helper.getLevel().removeBlock(center.relative(side), false);
			}
		}
	}

	private static Vec3 launchBasin(Player player, ItemStack stack, Vec3 origin) {
		var basin = (FlyingBasinEntity) PropPlacement.createPreview(player, stack);
		basin.setPos(origin.add(0, 0.5, 0));
		basin.launchFromBlast(origin, null, 3.0F);
		return basin.getDeltaMovement();
	}
}
