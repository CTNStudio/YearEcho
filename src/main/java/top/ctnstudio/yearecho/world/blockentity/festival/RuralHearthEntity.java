package top.ctnstudio.yearecho.world.blockentity.festival;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import top.ctnstudio.yearecho.registry.YearEchoBlockEntityTypes;
import top.ctnstudio.yearecho.world.block.festival.RuralHearthBlock;

public class RuralHearthEntity extends BlockEntity {
	public RuralHearthEntity(BlockPos pos, BlockState state) {
		super(YearEchoBlockEntityTypes.RURAL_HEARTH.get(), pos, state);
	}

	public boolean interact(Player player, InteractionHand hand) {
		if (level == null || isRemoved() || !player.mayBuild()) return false;

		var held = player.getItemInHand(hand);
		boolean ignite = held.is(Items.FLINT_AND_STEEL);
		if (!ignite && !held.isEmpty()) return false;

		var state = getBlockState();
		boolean lid = !ignite && !player.isShiftKeyDown();
		if (!lid && state.getValue(BlockStateProperties.LIT) == ignite) return true;
		if (level.isClientSide()) return true;

		var next = state.cycle(lid ? RuralHearthBlock.LID : BlockStateProperties.LIT);
		if (!level.setBlockAndUpdate(worldPosition, next)) return true;

		if (ignite) {
			held.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
		}
		var sound = lid ? SoundEvents.STONE_BUTTON_CLICK_ON : ignite ? SoundEvents.FLINTANDSTEEL_USE : SoundEvents.FIRE_EXTINGUISH;
		level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, 0.7F, 1.0F);
		return true;
	}
}
