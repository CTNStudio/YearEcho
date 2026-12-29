package top.ctnstudio.yearecho.gametest;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import top.ctnstudio.yearecho.common.decoration.PaperPayload;
import top.ctnstudio.yearecho.common.decoration.PaperEdit;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import top.ctnstudio.yearecho.world.block.decoration.WindowCutout;
import java.util.Arrays;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;


import top.ctnstudio.yearecho.world.block.decoration.DoorPrintBlock;
import top.ctnstudio.yearecho.common.decoration.Ink;
import top.ctnstudio.yearecho.world.block.decoration.PaperBlock;
import top.ctnstudio.yearecho.world.blockentity.decoration.PaperEntity;
import top.ctnstudio.yearecho.world.item.decoration.PaperItem;
import top.ctnstudio.yearecho.common.decoration.PaperRun;
import top.ctnstudio.yearecho.registry.YearEchoItems;

import java.util.Collections;
import java.util.List;


public final class PaperGameTests {
	private static BlockPlaceContext placement(Player player, BlockPos pos, Direction face, ItemStack stack) {
		BlockPos support = pos.relative(face.getOpposite());
		return new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack,
				new BlockHitResult(support.getCenter(), face, support, false));
	}

	private static void breakPaper(Level level, BlockPos pos, Player player) {
		var state = level.getBlockState(pos);
		var entity = level.getBlockEntity(pos);
		level.removeBlock(pos, false);
		state.getBlock().playerDestroy(level, player, pos, state, entity, ItemStack.EMPTY);
	}

	public static void linkedPaper(GameTestHelper helper) {
		var level = helper.getLevel();
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BlockPos start = helper.absolutePos(new BlockPos(0, 24, 0));
		player.setPos(start.getCenter());
		var item = (PaperItem) YearEchoItems.VERTICAL_COUPLET.get();
		for (int index = 0; index <= Ink.MAX_LENGTH; index++) {
			BlockPos pos = start.below(index);
			level.setBlockAndUpdate(pos.north(), Blocks.STONE.defaultBlockState());
			level.removeBlock(pos, false);
			item.place(placement(player, pos, Direction.SOUTH, new ItemStack(item)));
			helper.assertTrue(level.getBlockState(pos).is(item.getBlock()) == (index < Ink.MAX_LENGTH), "Length limit at " + index);
		}
		for (int index = 0; index < Ink.MAX_LENGTH; index++) {
			var state = level.getBlockState(start.below(index));
			helper.assertTrue(state.getValue(PaperBlock.PART) == (index == 0 ? 0 : index == 14 ? 2 : 1), "Wrong part at " + index);
		}
		BlockPos middle = start.below(6);
		player.setPos(middle.getCenter());
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(YearEchoItems.WRITING_BRUSH.get()));
		byte[] pixels = new byte[Ink.PIXELS];
		Arrays.fill(pixels, 32 * Ink.SIZE + 12, 32 * Ink.SIZE + 58, (byte) 255);
		String ink = Ink.encode(pixels);
		PaperRun run = PaperRun.find(level, middle);
		helper.assertTrue(run != null && run.tiles.size() == 15 && run.start.equals(start), "Canvas extent");
		String data = String.join(".", Collections.nCopies(15, ink));
		checkEditSession(helper, player, middle, run, data);
		edit(player, middle, run.revision(), data + ".");
		edit(player, middle, run.revision(), data.substring(0, data.lastIndexOf('.') + 1) + "z:AA");
		player.setPos(middle.getCenter().add(9, 0, 0));
		edit(player, middle, run.revision(), data);
		player.setPos(middle.getCenter());
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		edit(player, middle, run.revision(), data);
		helper.assertTrue(PaperRun.find(level, middle).tiles.equals(run.tiles), "Rejected edits must not write partial ink");
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(YearEchoItems.WRITING_BRUSH.get()));
		edit(player, middle, run.revision(), data);
		edit(player, middle, run.revision(), ".".repeat(14));
		helper.assertTrue(PaperRun.find(level, middle).tiles.get(0).equals(ink), "Write or stale edit protection failed");
		ItemStack picked = new ItemStack(item);
		helper.assertTrue(PaperRun.copyArtwork((PaperEntity) level.getBlockEntity(middle), picked)
				&& PaperItem.read(picked).equals(data), "Ctrl pick must copy the entire work, not just the center");
		breakPaper(level, middle, player);
		for (int index = 0; index < 15; index++) { helper.assertTrue(level.isEmptyBlock(start.below(index)), "Partial teardown"); }
		List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(start.getCenter(), start.below(15).getCenter()).inflate(2));
		helper.assertTrue(drops.size() == 1 && PaperItem.read(drops.get(0).getItem()).equals(data), "Expected one painted drop");
		ItemStack artwork = drops.get(0).getItem().copy();
		level.setBlockAndUpdate(middle, Blocks.STONE.defaultBlockState());
		item.place(placement(player, start, Direction.SOUTH, artwork));
		helper.assertTrue(level.isEmptyBlock(start) && !artwork.isEmpty(), "Obstructed placement consumed or placed part of a work");
		level.removeBlock(middle, false);
		item.place(placement(player, start, Direction.SOUTH, artwork));
		helper.assertTrue(PaperRun.find(level, middle).tiles.get(14).equals(ink), "Lost ink on placement");
		DecorationChecks.reload(helper.getLevel(), middle);
		PaperRun restored = PaperRun.find(level, middle);
		helper.assertTrue(restored != null && restored.tiles.get(6).equals(ink), "Middle tile lost ink on reload");
		edit(player, middle, restored.revision(), ".".repeat(14));
		helper.assertTrue(PaperRun.find(level, middle).tiles.equals(run.tiles), "Clear must preserve the entire blank strip");
		player.setShiftKeyDown(true);
		breakPaper(level, middle, player);
		helper.assertTrue(level.isEmptyBlock(start) && level.isEmptyBlock(start.below(14)), "Blank strip split while sneaking");
		List<ItemEntity> blank = level.getEntitiesOfClass(ItemEntity.class, new AABB(start.getCenter(), start.below(15).getCenter()).inflate(2),
				entity -> PaperItem.read(entity.getItem()).equals(".".repeat(14)));
		helper.assertTrue(blank.size() == 1, "Blank strip length lost");
		player.setShiftKeyDown(false);
		item.place(placement(player, start, Direction.SOUTH, blank.get(0).getItem().copy()));
		helper.assertTrue(PaperRun.find(level, middle).tiles.size() == 15, "Blank strip did not restore");
		windowFaces(helper, player);
		DecorationChecks.verify(helper);
		helper.succeed();
	}

	public static void doorPrints(GameTestHelper helper) {
		var level = helper.getLevel();
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BlockPos relative = new BlockPos(0, 20, 0);
		BlockPos lower = helper.absolutePos(relative);
		BlockPos upper = lower.above();
		BlockPos back = lower.south();
		for (BlockPos pos : List.of(lower, upper, upper.above(), back.above(2))) { level.removeBlock(pos, false); }
		level.setBlockAndUpdate(lower.below(), Blocks.STONE.defaultBlockState());
		var print = (PaperItem) YearEchoItems.QIN_QIONG_PRINT.get();
		level.setBlockAndUpdate(back, Blocks.STONE.defaultBlockState());
		level.setBlockAndUpdate(back.above(), Blocks.STONE.defaultBlockState());
		ItemStack stack = new ItemStack(print);
		print.place(placement(player, back.above(2), Direction.UP, stack));
		helper.assertTrue(!stack.isEmpty() && level.isEmptyBlock(back.above(2)), "Print placed on floor");
		level.setBlockAndUpdate(upper, Blocks.STONE.defaultBlockState());
		print.place(placement(player, lower, Direction.NORTH, stack));
		helper.assertTrue(level.isEmptyBlock(lower) && !stack.isEmpty(), "Blocked print partially placed");
		level.removeBlock(upper, false);
		print.place(placement(player, upper, Direction.NORTH, stack));
		for (BlockPos pos : List.of(lower, upper)) {
			var state = level.getBlockState(pos);
			helper.assertTrue(state.is(print.getBlock()) && !state.getValue(PaperBlock.SPECIAL) && !state.getValue(DoorPrintBlock.FLIPPED)
					&& state.getValue(DoorBlock.HALF) == (pos.equals(lower) ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER), "Wall alignment");
			helper.assertTrue(state.getShape(level, pos).bounds().equals(new AABB(0.25, 0.25, 0.875, 0.75, 0.75, 1)), "Print outline");
			helper.assertTrue(PaperRun.find(level, pos) == null, "Print opened as a canvas");
		}
		helper.useBlock(relative.above(), player);
		helper.assertTrue(level.getBlockState(lower).getValue(DoorPrintBlock.FLIPPED)
				&& level.getBlockState(upper).getValue(DoorPrintBlock.FLIPPED), "Upper flip split the print");
		breakPaper(level, upper, player);
		helper.assertTrue(level.isEmptyBlock(lower) && level.isEmptyBlock(upper), "Upper break left lower half");
		var area = new AABB(lower.getCenter(), upper.getCenter()).inflate(2);
		var drops = level.getEntitiesOfClass(ItemEntity.class, area, entity -> entity.getItem().is(print));
		helper.assertTrue(drops.size() == 1 && drops.get(0).getItem().getCount() == 1, "Upper break must drop one print");
		drops.get(0).discard();
		print.place(placement(player, lower, Direction.NORTH, new ItemStack(print)));
		breakPaper(level, lower, player);
		drops = level.getEntitiesOfClass(ItemEntity.class, area, entity -> entity.getItem().is(print));
		helper.assertTrue(level.isEmptyBlock(upper) && drops.size() == 1 && drops.get(0).getItem().getCount() == 1, "Lower break must drop one print");
		drops.get(0).discard();
		print.place(placement(player, lower, Direction.NORTH, new ItemStack(print)));
		Player creative = helper.makeMockPlayer(GameType.CREATIVE);
		print.getBlock().playerWillDestroy(level, upper, level.getBlockState(upper), creative);
		level.removeBlock(upper, false);
		helper.assertTrue(level.isEmptyBlock(lower) && level.getEntitiesOfClass(ItemEntity.class, area, entity -> entity.getItem().is(print)).isEmpty(),
				"Creative upper break dropped a print");
		level.setBlockAndUpdate(back.below(), Blocks.STONE.defaultBlockState());
		BlockState door = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
		level.setBlock(back, door, 18);
		level.setBlock(back.above(), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 18);
		level.setBlockAndUpdate(back.above(2), Blocks.STONE.defaultBlockState());
		print.place(placement(player, upper, Direction.NORTH, new ItemStack(print)));
		helper.assertTrue(level.isEmptyBlock(lower), "Paired guardian accepted on single door");
		PaperItem second = (PaperItem) YearEchoItems.ZHONG_KUI_PRINT.get();
		second.place(placement(player, upper, Direction.NORTH, new ItemStack(second)));
		helper.assertTrue(level.getBlockState(lower).is(second.getBlock()) && level.getBlockState(upper).getValue(PaperBlock.SPECIAL), "Upper door alignment");
		var paper = (PaperEntity) level.getBlockEntity(upper);
		var closed = paper.surface();
		level.setBlockAndUpdate(back, door.setValue(DoorBlock.OPEN, true));
		helper.useBlock(relative, player);
		helper.assertTrue(paper.surface().normal != closed.normal && paper.surface().flipped, "Moving door did not follow lower flip");
		level.removeBlock(back.above(), false);
		helper.assertTrue(level.isEmptyBlock(lower) && level.isEmptyBlock(upper), "Unsupported print survived");
		drops = level.getEntitiesOfClass(ItemEntity.class, area, entity -> entity.getItem().is(second));
		helper.assertTrue(drops.size() == 1 && drops.get(0).getItem().getCount() == 1, "Support removal must drop one print");
		helper.succeed();
	}

	public static void paperFaces(GameTestHelper helper) {
		var level = helper.getLevel();
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BlockPos relativeCenter = new BlockPos(0, 22, 0);
		BlockPos center = helper.absolutePos(relativeCenter);
		level.setBlockAndUpdate(center, Blocks.STONE.defaultBlockState());
		var fu = (PaperItem) YearEchoItems.FU.get();
		var banner = (PaperItem) YearEchoItems.COUPLET_BANNER.get();
		helper.assertTrue(fu.getDescriptionId().equals(fu.getBlock().getDescriptionId()), "Fu item translation must use its block name");
		for (Direction face : Direction.values()) {
			BlockPos pos = center.relative(face);
			level.removeBlock(pos, false);
			fu.place(placement(player, pos, face, new ItemStack(fu)));
			var state = level.getBlockState(pos);
			helper.assertTrue(state.is(fu.getBlock()) && PaperBlock.face(state) == face, "Face " + face);
			helper.assertTrue(state.getCollisionShape(level, pos).isEmpty() && !state.getShape(level, pos).isEmpty(), "Paper collision");
			var bounds = state.getShape(level, pos).bounds();
			helper.assertTrue(bounds.getXsize() * bounds.getYsize() * bounds.getZsize() == 0.03125, "Expected 8x8x2 outline");
			player.setShiftKeyDown(true);
			for (int turn = 0; turn < 4; turn += 2) {
				helper.assertTrue(level.getBlockState(pos).getValue(PaperBlock.TURN) == turn,
						"Expected rotation " + turn + " on " + face + ", got " + level.getBlockState(pos));
				helper.useBlock(relativeCenter.relative(face), player);
			}
			player.setShiftKeyDown(false);
			level.removeBlock(pos, false);
			var diamond = (PaperItem) YearEchoItems.DIAMOND_PAINTING.get();
			diamond.place(placement(player, pos, face, new ItemStack(diamond)));
			helper.assertTrue(level.getBlockState(pos).getShape(level, pos).bounds().equals(bounds), "Diamond outline " + face);
			level.removeBlock(pos, false);
		}
		banner.place(placement(player, center.above(), Direction.UP, new ItemStack(banner)));
		helper.assertTrue(level.isEmptyBlock(center.above()), "Horizontal paper on floor");
		for (int index = 0; index < 3; index++) {
			BlockPos pos = center.east(index).south();
			level.setBlockAndUpdate(pos.north(), Blocks.STONE.defaultBlockState());
			level.removeBlock(pos, false);
			banner.place(placement(player, pos, Direction.SOUTH, new ItemStack(banner)));
		}
		for (int index = 0; index < 3; index++) {
			helper.assertTrue(level.getBlockState(center.east(index).south()).getValue(PaperBlock.PART) == index, "Banner order");
		}
		BlockPos door = center.above();
		var panel = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
		level.setBlock(door, panel, 18);
		level.setBlock(door.above(), panel.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 18);
		BlockPos outer = door.south();
		level.removeBlock(outer, false);
		player.setShiftKeyDown(true);
		fu.place(placement(player, outer, Direction.SOUTH, new ItemStack(fu)));
		player.setShiftKeyDown(false);
		helper.assertTrue(level.getBlockState(outer).getValue(PaperBlock.TURN) == 2, "Sneaking should invert Fu on placement");
		fu.place(placement(player, outer.above(), Direction.SOUTH, new ItemStack(fu)));
		helper.assertTrue(level.isEmptyBlock(outer.above()), "Second decoration on the same door face");
		helper.assertTrue(level.getBlockState(outer).is(fu.getBlock()) && !level.getBlockState(outer).getValue(PaperBlock.SPECIAL),
				"Flush side of the door should retain the static model");
		BlockPos pos = door.north();
		level.removeBlock(pos, false);
		fu.place(placement(player, pos, Direction.NORTH, new ItemStack(fu)));
		var paper = (PaperEntity) level.getBlockEntity(pos);
		helper.assertTrue(paper != null && paper.getBlockState().getValue(PaperBlock.SPECIAL), "Door surface not detected");
		var closed = paper.surface();
		helper.assertTrue(closed.center.z > 1.7 && closed.center.z < 1.82, "Ink must sit on the recessed panel");
		var fixedOutline = paper.getBlockState().getShape(level, pos).bounds();
		level.setBlockAndUpdate(door, panel.setValue(DoorBlock.OPEN, true));
		helper.assertTrue(paper.surface().normal != closed.normal, "Door did not update surface");
		var other = (PaperEntity) level.getBlockEntity(outer);
		helper.assertTrue(other.surface().normal == paper.surface().normal.getOpposite(), "Door faces swapped or merged");
		helper.assertTrue(other.surface().normal == Direction.EAST && other.surface().center.x > 3.0 / 16, "Paper swung outside door");
		helper.assertTrue(paper.getBlockState().getShape(level, pos).bounds().equals(fixedOutline), "Door selection moved");
		helper.assertTrue(level.getBlockState(outer).getValue(PaperBlock.SPECIAL), "Opened door still uses static model");
		level.setBlockAndUpdate(door, panel);
		helper.assertTrue(!level.getBlockState(outer).getValue(PaperBlock.SPECIAL), "Closed door kept the offset");
		BlockPos hatch = center.above(6);
		for (var half : Half.values()) {
			Direction side = half == Half.BOTTOM ? Direction.DOWN : Direction.UP;
			var trap = Blocks.OAK_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, half)
					.setValue(TrapDoorBlock.FACING, Direction.NORTH);
			level.setBlockAndUpdate(hatch, trap);
			var tile = hatch.relative(side);
			level.removeBlock(tile, false);
			fu.place(placement(player, tile, side, new ItemStack(fu)));
			var before = level.getBlockState(tile).getShape(level, tile).bounds();
			level.setBlockAndUpdate(hatch, trap.setValue(TrapDoorBlock.OPEN, true));
			var attached = (PaperEntity) level.getBlockEntity(tile);
			helper.assertTrue(attached != null && attached.surface().normal == Direction.NORTH, "Trapdoor attachment lost");
			helper.assertTrue(level.getBlockState(tile).getShape(level, tile).bounds().equals(before), "Trapdoor selection moved");
			level.removeBlock(tile, false);
		}
		helper.succeed();
	}

	private static PaperPayload transmit(PaperPayload packet) {
		FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
		try {
			PaperPayload.CODEC.encode(buffer, packet);
			PaperPayload received = PaperPayload.CODEC.decode(buffer);
			if (!received.equals(packet) || buffer.isReadable()) throw new AssertionError("Paper packet changed in transit");
			return received;
		} finally {
			buffer.release();
		}
	}

	private static void edit(Player player, BlockPos pos, int revision, String data) {
		PaperPayload session = PaperPayload.open(player.level(), pos, revision);
		transmit(session).handle(player);
		transmit(session.save(data)).handle(player);
	}

	private static void checkEditSession(GameTestHelper helper, Player player, BlockPos pos, PaperRun run, String data) {
		Level level = player.level();
		PaperPayload first = PaperPayload.open(level, pos, run.revision());
		first.save(data).handle(player);
		first.handle(player);
		transmit(first.cancel()).handle(player);
		first.save(data).handle(player);
		helper.assertTrue(PaperRun.find(level, pos).tiles.equals(run.tiles), "Missing or canceled session wrote artwork");

		PaperPayload opened = PaperPayload.open(level, pos, run.revision());
		opened.handle(player);
		PaperPayload late = opened.save(data);
		new PaperPayload(pos, run.revision(), Level.NETHER.identifier(), late.session(), late.action(), data).handle(player);
		helper.assertTrue(PaperRun.find(level, pos).tiles.equals(run.tiles), "Packet changed its opening dimension");

		PaperPayload wrongWorld = PaperPayload.open(level, pos, run.revision());
		new PaperPayload(pos, run.revision(), Level.NETHER.identifier(), wrongWorld.session(), wrongWorld.action(), "").handle(player);
		wrongWorld.save(data).handle(player);
		helper.assertTrue(PaperRun.find(level, pos).tiles.equals(run.tiles), "Wrong dimension opened an editor");

		PaperPayload noBrush = PaperPayload.open(level, pos, run.revision());
		noBrush.handle(player);
		ItemStack brush = player.getMainHandItem();
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		noBrush.save(data).handle(player);
		player.setItemInHand(InteractionHand.MAIN_HAND, brush);
		noBrush.save(data).handle(player);
		helper.assertTrue(PaperRun.find(level, pos).tiles.equals(run.tiles), "Brush check missing on commit");

		PaperPayload leaving = PaperPayload.open(level, pos, run.revision());
		leaving.handle(player);
		PaperEdit.invalidate(player);
		leaving.handle(player);
		leaving.save(data).handle(player);
		helper.assertTrue(PaperRun.find(level, pos).tiles.equals(run.tiles), "Edit survived returning to the same dimension");

		PaperPayload replaced = PaperPayload.open(level, pos, run.revision());
		replaced.handle(player);
		DecorationChecks.reload(helper.getLevel(), run.start);
		replaced.save(data).handle(player);
		helper.assertTrue(PaperRun.find(level, pos).tiles.equals(run.tiles), "An identical replacement accepted old ink");

		PaperPayload away = PaperPayload.open(level, pos, run.revision());
		away.handle(player);
		player.setPos(pos.getCenter().add(9, 0, 0));
		away.save(data).handle(player);
		player.setPos(pos.getCenter());
		away.save(data).handle(player);
		helper.assertTrue(PaperRun.find(level, pos).tiles.equals(run.tiles), "Expired distance check revived");

		PaperPayload newest = PaperPayload.open(level, pos, run.revision());
		newest.handle(player);
		opened.handle(player);
		opened.cancel().handle(player);
		late.handle(player);
		helper.assertTrue(PaperRun.find(level, pos).tiles.equals(run.tiles), "Late edit overwrote current draft");
		newest.save(data).handle(player);
		helper.assertTrue(PaperRun.find(level, pos).tiles.equals(Ink.tiles(data)), "Late cancel removed newer session");
		edit(player, pos, PaperRun.find(level, pos).revision(), ".".repeat(run.tiles.size() - 1));
		newest.save(data).handle(player);
		helper.assertTrue(PaperRun.find(level, pos).tiles.equals(run.tiles), "Consumed edit replayed after reset");
	}

	private static void windowFaces(GameTestHelper helper, Player player) {
		Level level = helper.getLevel();
		BlockPos support = helper.absolutePos(new BlockPos(0, 27, 0));
		BlockPos pos = support.north();
		WindowCutout.Placement item = (WindowCutout.Placement) YearEchoItems.PAPER_CUT.get();
		ItemStack paper = new ItemStack(item);
		helper.assertTrue(!WindowCutout.Placement.madeBy(paper, player), "Legacy paper acquired an author");
		WindowCutout.Placement.prepare(paper);
		item.onCraftedBy(paper, player);
		level.setBlockAndUpdate(support.below(), Blocks.STONE.defaultBlockState());
		BlockState door = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
		level.setBlock(support, door, 18);
		level.setBlock(support.above(), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 18);
		level.removeBlock(pos, false);
		item.place(placement(player, pos, Direction.NORTH, paper));
		PaperEntity attached = (PaperEntity) DecorationChecks.reload(helper.getLevel(), pos);
		helper.assertTrue(attached != null && level.getBlockState(pos).getRenderShape() == RenderShape.INVISIBLE
				&& PaperRun.find(level, pos) == null, "Door cutout needs only the moving surface");
		Direction closed = attached.surface().normal;
		level.setBlockAndUpdate(support, door.setValue(DoorBlock.OPEN, true));
		helper.assertTrue(attached.surface().normal != closed, "Window cutout stayed behind on door open");
		level.setBlockAndUpdate(support, door);
		helper.assertTrue(attached.surface().normal == closed, "Window cutout stayed behind on door close");
		breakPaper(level, pos, player);
		ItemStack recovered = windowDrop(helper, player, pos);
		for (Block material : List.of(Blocks.STONE, Blocks.GLASS_PANE, Blocks.GLASS)) {
			level.setBlockAndUpdate(support, material.defaultBlockState());
			item.place(placement(player, pos, Direction.NORTH, recovered));
			DecorationChecks.reload(helper.getLevel(), pos);
			BlockState state = level.getBlockState(pos);
			helper.assertTrue(state.is(item.getBlock()) && state.getRenderShape() == RenderShape.MODEL
					&& !state.getValue(PaperBlock.SPECIAL), "Static cutout has a duplicate surface");
			level.removeBlock(support, false);
			helper.assertTrue(level.isEmptyBlock(pos), "Cutout remained without support");
			recovered = windowDrop(helper, player, pos);
		}
	}

	private static ItemStack windowDrop(GameTestHelper helper, Player player, BlockPos pos) {
		List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2),
				entity -> entity.getItem().is(YearEchoItems.PAPER_CUT.get()));
		helper.assertTrue(drops.size() == 1 && drops.get(0).getItem().getCount() == 1
				&& WindowCutout.Placement.madeBy(drops.get(0).getItem(), player), "Cutout drop count or maker changed");
		ItemStack result = drops.get(0).getItem().copy();
		drops.get(0).discard();
		return result;
	}
}
