package top.ctnstudio.yearecho.world.block.decoration;

import java.util.List;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import top.ctnstudio.yearecho.world.blockentity.decoration.PaperEntity;
import java.util.UUID;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import top.ctnstudio.yearecho.common.advancement.FestivalAchievements;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.Tags;
import org.jetbrains.annotations.Nullable;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

public class WindowCutout extends Block implements EntityBlock {
	private static final MapCodec<WindowCutout> CODEC = simpleCodec(WindowCutout::new);
	private static final BooleanProperty PANE = BooleanProperty.create("pane");

	public WindowCutout(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(PANE, false).setValue(PaperBlock.SPECIAL, false));
	}

	@Override
	protected MapCodec<WindowCutout> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(HORIZONTAL_FACING, PANE, PaperBlock.SPECIAL);
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction face = context.getClickedFace();
		if (!face.getAxis().isHorizontal()) return null;
		BlockState support = context.getLevel().getBlockState(context.getClickedPos().relative(face.getOpposite()));
		boolean pane = support.is(Tags.Blocks.GLASS_PANES);
		BlockState state = defaultBlockState().setValue(HORIZONTAL_FACING, face).setValue(PANE, pane)
				.setValue(PaperBlock.SPECIAL, support.getBlock() instanceof DoorBlock);
		return canSurvive(state, context.getLevel(), context.getClickedPos()) ? state : null;
	}

	@Override
	public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		Direction face = state.getValue(HORIZONTAL_FACING);
		BlockPos back = pos.relative(face.getOpposite());
		BlockState support = level.getBlockState(back);
		if (support.getBlock() instanceof DoorBlock) {
			BlockPos other = support.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
			BlockState adjacent = level.getBlockState(other);
			return support.getValue(DoorBlock.FACING).getAxis() == face.getAxis()
					&& !(adjacent.getBlock() instanceof PaperBlock && PaperBlock.face(adjacent) == face)
					&& !(adjacent.is(this) && adjacent.getValue(HORIZONTAL_FACING) == face);
		}
		return glass(support) || support.isFaceSturdy(level, back, face);
	}

	private static boolean glass(BlockState state) {
		return state.is(Tags.Blocks.GLASS_BLOCKS) || state.is(Tags.Blocks.GLASS_PANES);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new PaperEntity(pos, state);
	}

	@Override
	public RenderShape getRenderShape(BlockState state) {
		return state.getValue(PaperBlock.SPECIAL) ? RenderShape.INVISIBLE : RenderShape.MODEL;
	}

	@Override
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		List<ItemStack> drops = super.getDrops(state, params);
		BlockEntity paper = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
		if (paper == null) return drops;
		String maker = paper.getPersistentData().getStringOr(Placement.MAKER, "");
		if (!maker.isEmpty()) {
			for (ItemStack drop : drops) {
				if (drop.is(asItem())) {
					CustomData.update(DataComponents.CUSTOM_DATA, drop, tag -> tag.putString(Placement.MAKER, maker));
				}
			}
		}
		return drops;
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		String maker = Placement.read(stack, Placement.MAKER);
		if (!maker.isEmpty() && level.getBlockEntity(pos) instanceof PaperEntity paper) {
			paper.getPersistentData().putString(Placement.MAKER, maker);
			paper.setChanged();
		}
		if (!(placer instanceof ServerPlayer player) || !glass(level.getBlockState(pos.relative(
				state.getValue(HORIZONTAL_FACING).getOpposite())))) return;
		if (Placement.madeBy(stack, player)) {
			FestivalAchievements.award(player, 34);
		}
	}

	public static class Placement extends BlockItem {
		private static final String MAKER = "yearecho_cut_by";
		private static final String BATCH = "yearecho_cut_batch";

		public Placement(Block block, Properties properties) {
			super(block, properties);
		}

		/** 临时标识防止快捷合成先与无署名窗花合并。 */
		public static void prepare(ItemStack stack) {
			CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(BATCH, UUID.randomUUID().toString()));
		}

		private static String read(ItemStack stack, String key) {
			return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr(key, "");
		}

		public static boolean madeBy(ItemStack stack, Player player) {
			return stack.getItem() instanceof Placement && player.getUUID().toString().equals(read(stack, MAKER));
		}

		private static void sign(ItemStack stack, Player player) {
			CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
				tag.remove(BATCH);
				tag.putString(MAKER, player.getUUID().toString());
			});
		}

		@Override
		public void onCraftedBy(ItemStack stack, Player player) {
			super.onCraftedBy(stack, player);
			if (player.level().isClientSide()) return;
			// 工作台在检查背包容量前会对结果槽本体回调一次，这时还没有完成合成。
			if (!player.containerMenu.slots.isEmpty() && player.containerMenu.getSlot(0).getItem() == stack) return;
			String batch = read(stack, BATCH);
			if (batch.isEmpty()) return;
			sign(stack, player);
			Inventory inventory = player.getInventory();
			for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
				ItemStack moved = inventory.getItem(slot);
				if (moved.is(this) && batch.equals(read(moved, BATCH))) {
					sign(moved, player);
					inventory.setChanged();
					break;
				}
			}
		}
	}

	@Override
	public BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
	                              Direction direction, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
		if (direction != state.getValue(HORIZONTAL_FACING).getOpposite()) return state;
		if (!canSurvive(state, level, pos)) return Blocks.AIR.defaultBlockState();
		if (level.getBlockEntity(pos) instanceof PaperEntity paper) {
			paper.invalidateSurface();
		}
		return state.setValue(PANE, neighbor.is(Tags.Blocks.GLASS_PANES))
				.setValue(PaperBlock.SPECIAL, neighbor.getBlock() instanceof DoorBlock);
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return switch (state.getValue(HORIZONTAL_FACING)) {
			case NORTH -> box(0, 0, 14, 16, 16, 16);
			case SOUTH -> box(0, 0, 0, 16, 16, 2);
			case WEST -> box(14, 0, 0, 16, 16, 16);
			case EAST -> box(0, 0, 0, 2, 16, 16);
			default -> throw new IllegalStateException("Vertical window face");
		};
	}
}
