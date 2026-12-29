package top.ctnstudio.yearecho.world.item.festival;

import net.minecraft.world.level.block.state.properties.BooleanProperty;
import java.util.function.BooleanSupplier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import top.ctnstudio.yearecho.common.advancement.FestivalAchievements;
import top.ctnstudio.yearecho.common.decoration.LanternRiddle;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.world.block.decoration.ClusterLantern;
import top.ctnstudio.yearecho.world.block.decoration.FestivalFixture;
import top.ctnstudio.yearecho.world.menu.DecorationDialogMenu;

public class LanternRiddleItem extends Item {
	public static final BooleanProperty HANGING = BooleanProperty.create("has_riddle");
	private static final String RIDDLE = "yearecho_riddle";

	public LanternRiddleItem(Properties properties) {
		super(properties);
	}

	private static String encoded(CompoundTag data) {
		return data.getStringOr(RIDDLE, "");
	}

	private static String read(ItemStack stack) {
		return encoded(stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag());
	}

	private static void save(ItemStack stack, String value) {
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(RIDDLE, value));
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player instanceof ServerPlayer server && !player.isSpectator()) {
			String original = read(stack);
			BooleanSupplier valid = () -> server.getItemInHand(hand) == stack && !stack.isEmpty() && read(stack).equals(original);
			LanternRiddle riddle = LanternRiddle.read(original);
			if (riddle == null) {
				DecorationDialogMenu.edit(server, valid, draft -> {
					LanternRiddle written = LanternRiddle.write(server.getUUID(), draft);
					if (written == null) return false;
					save(stack, written.encode());
					return true;
				});
			} else {
				guess(server, riddle, valid);
			}
		}
		return InteractionResult.SUCCESS;
	}

	/** 普通空手仍然控制开关，潜行空手读取挂题。 */
	public static boolean interactAtLantern(BlockState state, Player player, ItemStack held, BlockPos pos) {
		if (!state.hasProperty(FestivalFixture.POWERED) || !(state.getBlock() instanceof FestivalFixture)) return false;
		boolean hang = held.getItem() instanceof LanternRiddleItem;
		if (!hang && (!held.isEmpty() || !player.isShiftKeyDown())) return false;

		BlockPos anchor = state.getBlock() instanceof ClusterLantern cluster ? cluster.anchor(pos, state) : pos;
		if (!(player.level().getBlockEntity(anchor) instanceof FestivalFixture.Display display)) return false;
		if (!(player instanceof ServerPlayer server) || player.isSpectator()) return true;
		String value = encoded(display.getPersistentData());
		if (hang) {
			LanternRiddle paper = LanternRiddle.read(read(held));
			if (paper == null || !value.isEmpty() || !player.mayBuild() || !player.level().mayInteract(player, anchor)) return true;
			BlockState root = display.getBlockState();
			if (!root.hasProperty(HANGING) || !player.level().setBlock(anchor, root.setValue(HANGING, true), Block.UPDATE_CLIENTS)) {
				return true;
			}
			display.getPersistentData().putString(RIDDLE, paper.encode());
			display.setChanged();
			held.shrink(1);
			if (state.getValue(FestivalFixture.LIT) && paper.author().equals(server.getUUID())) {
				FestivalAchievements.award(server, 37);
			}
		} else {
			LanternRiddle paper = LanternRiddle.read(value);
			if (paper != null) {
				guess(server, paper, () -> !display.isRemoved() && server.level() == display.getLevel()
						&& player.distanceToSqr(pos.getCenter()) <= 64 && encoded(display.getPersistentData()).equals(value));
			}
		}
		return true;
	}

	/** 多格灯仅由锚点保管一张题纸。 */
	public static void drop(FestivalFixture.Display display) {
		Level level = display.getLevel();
		if (level == null || level.isClientSide()) return;
		String value = encoded(display.getPersistentData());
		if (value.isEmpty()) return;
		display.getPersistentData().remove(RIDDLE);
		ItemStack paper = new ItemStack(YearEchoItems.LANTERN_RIDDLE.get());
		save(paper, value);
		Block.popResource(level, display.getBlockPos(), paper);
	}

	private static void guess(ServerPlayer player, LanternRiddle paper, BooleanSupplier valid) {
		String solved = RIDDLE + "_" + paper.id();
		CompoundTag data = player.getPersistentData();
		CompoundTag saved = data.getCompoundOrEmpty(Player.PERSISTED_NBT_TAG);
		if (saved.contains(solved)) {
			player.sendSystemMessage(Component.translatable("message.yearecho.riddle.solved"));
		}
		DecorationDialogMenu.open(player, "guess", valid, choice -> {
			if (choice != paper.answer()) return false;
			CompoundTag current = data.getCompoundOrEmpty(Player.PERSISTED_NBT_TAG);
			current.putBoolean(solved, true);
			data.put(Player.PERSISTED_NBT_TAG, current);
			player.sendSystemMessage(Component.translatable("message.yearecho.riddle.correct", paper.options().get(choice)));
			return true;
		}, paper.clue(), paper.options().get(0), paper.options().get(1), paper.options().get(2), paper.options().get(3));
	}
}
