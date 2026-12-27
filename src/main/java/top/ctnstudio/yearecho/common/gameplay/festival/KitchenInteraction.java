package top.ctnstudio.yearecho.common.gameplay.festival;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.world.blockentity.festival.RuralHearthEntity;

public class KitchenInteraction {
	public static boolean use(PlayerInteractEvent.RightClickBlock event) {
		Player player = event.getEntity();
		if (player.isSpectator()) return false;

		var level = event.getLevel();
		var pos = event.getPos();
		var state = level.getBlockState(pos);
		var stack = event.getItemStack();
		if (state.is(YearEchoBlocks.RURAL_HEARTH.get()) && level.getBlockEntity(pos) instanceof RuralHearthEntity hearth) {
			return hearth.interact(player, event.getHand());
		}
		if (stack.isEmpty() && state.is(YearEchoBlocks.LABA_PORRIDGE.get())) {
			return eatPorridge(level, pos, player);
		}
		if (event.getFace() != Direction.UP || !player.isShiftKeyDown() || !player.mayBuild()) return false;
		if (stack.is(Items.BOWL)) {
			return place(level, pos, player, stack, YearEchoBlocks.WOODEN_BOWL.get().defaultBlockState());
		}
		if (stack.is(YearEchoItems.LABA_PORRIDGE.get())) {
			return place(level, pos, player, stack, YearEchoBlocks.LABA_PORRIDGE.get().defaultBlockState());
		}
		return false;
	}

	private static boolean place(Level level, BlockPos base, Player player, ItemStack stack, BlockState state) {
		BlockPos pos = base.above();
		if (!level.isInWorldBounds(pos) || !level.isEmptyBlock(pos) || !state.canSurvive(level, pos)) return false;
		if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos, Direction.UP, stack)
				|| !level.isUnobstructed(state, pos, CollisionContext.of(player))) return false;
		if (level.isClientSide()) return true;
		if (!level.setBlockAndUpdate(pos, state)) return false;

		if (!player.getAbilities().instabuild) {
			stack.shrink(1);
		}
		level.gameEvent(player, GameEvent.BLOCK_PLACE, pos);
		level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.7F, 1.1F);
		return true;
	}

	private static boolean eatPorridge(Level level, BlockPos pos, Player player) {
		if (!level.mayInteract(player, pos)) return false;
		if (level.isClientSide()) return true;
		if (!level.getBlockState(pos).is(YearEchoBlocks.LABA_PORRIDGE.get())) return false;
		if (!level.setBlockAndUpdate(pos, YearEchoBlocks.PORCELAIN_BOWL.get().defaultBlockState())) return false;

		new ItemStack(YearEchoItems.LABA_PORRIDGE.get()).finishUsingItem(level, player);
		level.gameEvent(player, GameEvent.EAT, pos);
		level.playSound(null, pos, SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, 0.5F, 1.1F);
		return true;
	}
}
