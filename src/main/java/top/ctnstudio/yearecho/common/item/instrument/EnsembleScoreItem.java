package top.ctnstudio.yearecho.common.item.instrument;

import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import java.util.function.Consumer;
import top.ctnstudio.yearecho.common.music.EnsembleScore;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public final class EnsembleScoreItem extends Item {
	private static Consumer<InteractionHand> openEditor = hand -> {};

	public static void setEditor(Consumer<InteractionHand> editor) {
		openEditor = editor;
	}

	private final EnsembleScore preset;

	public EnsembleScoreItem(Properties properties) {
		this(properties, null);
	}

	public EnsembleScoreItem(Properties properties, EnsembleScore preset) {
		super(properties);
		this.preset = preset;
	}

	public static EnsembleScore read(ItemStack stack) {
		var data = stack.get(YearEchoDataComponents.ENSEMBLE_DATA.get());
		if (data == null && stack.getItem() instanceof EnsembleScoreItem item && item.preset != null) return item.preset;
		var score = EnsembleScore.read(data);
		return score == null ? EnsembleScore.read(null) : score;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level.isClientSide()) {
			openEditor.accept(hand);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltip, TooltipFlag flag) {
		var score = read(stack);
		tooltip.accept(Component.translatable("ensemble.yearecho.summary", score.tracks().size(), score.bpm()));
	}
}
