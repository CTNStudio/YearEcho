package top.ctnstudio.yearecho.world.block.festival;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;
import top.ctnstudio.yearecho.registry.YearEchoItems;

public class SweetBowlBlock extends ServingBlock {
	private static final VoxelShape BOWL = box(3, 0, 3, 13, 6, 13);

	private static final IntegerProperty COUNT = IntegerProperty.create("servings", 1, 3);

	public SweetBowlBlock(Properties properties) {
		super(properties);
	}

	@Override
	public IntegerProperty portions() {
		return COUNT;
	}

	@Override
	public int capacity() {
		return 3;
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return BOWL;
	}

	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (hand != InteractionHand.MAIN_HAND || player.isSpectator() || !player.getMainHandItem().isEmpty() || level.getBlockState(pos) != state) {
			return InteractionResult.PASS;
		}
		if (!level.mayInteract(player, pos)) return InteractionResult.PASS;
		if (level.isClientSide()) return InteractionResult.SUCCESS;
		var bowl = YearEchoBlocks.PORCELAIN_BOWL.get();
		int count = state.getValue(portions());
		var next = count == 1 ? bowl.defaultBlockState() : state.setValue(portions(), count - 1);
		if (!level.setBlockAndUpdate(pos, next)) return InteractionResult.PASS;
		var food = this == YearEchoBlocks.YUANXIAO_BOWL.get() ? YearEchoItems.YUANXIAO.get() : YearEchoItems.TANGYUAN.get();
		// 碗中逐颗食用，忽略单品返回的容器，末份只留下原位瓷碗。
		new ItemStack(food).finishUsingItem(level, player);
		return InteractionResult.CONSUME;
	}

	public static final class Tangyuan extends SweetBowlBlock {
		private static final IntegerProperty COUNT = IntegerProperty.create("servings", 1, 6);

		public Tangyuan(Properties properties) {
			super(properties);
		}

		@Override
		public IntegerProperty portions() {
			return COUNT;
		}

		@Override
		public int capacity() {
			return 6;
		}
	}
}
