package top.ctnstudio.yearecho.mixin.container;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.DecoratedPotBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import top.ctnstudio.yearecho.server.firecracker.PotTransfer;

@Mixin(DecoratedPotBlock.class)
public abstract class DecoratedPotMixin extends BaseEntityBlock {
	protected DecoratedPotMixin(Properties properties) {
		super(properties);
	}

	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
		if (level instanceof ServerLevel server && !state.is(replacement.getBlock())) {
			PotTransfer.release(server, pos);
		}
		super.onRemove(state, level, pos, replacement, moving);
	}
}
