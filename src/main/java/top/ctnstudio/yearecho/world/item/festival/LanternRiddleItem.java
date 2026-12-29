package top.ctnstudio.yearecho.world.item.festival;

import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import java.util.function.BooleanSupplier;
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
	static final String RIDDLE = "yearecho_riddle";
	private static final String PAPER = "yearecho_riddle_paper";

	public LanternRiddleItem(Properties properties) {
		super(properties);
	}

	private static String encoded(CompoundTag data) {
		return data.getStringOr(RIDDLE, "");
	}

	public static boolean written(ItemStack stack) {
		return stack.getItem() instanceof LanternRiddleItem && stack.has(YearEchoDataComponents.PRIVATE_PAPER.get());
	}

	private static String read(ItemStack stack) {
		return encoded(stack.getOrDefault(YearEchoDataComponents.PRIVATE_PAPER.get(), CustomData.EMPTY).copyTag());
	}

	private static void save(ItemStack stack, String value) {
		CustomData.update(YearEchoDataComponents.PRIVATE_PAPER.get(), stack, tag -> tag.putString(RIDDLE, value));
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
		if (!(player instanceof ServerPlayer server) || player.isSpectator() || !server.isAlive()
				|| server.hasDisconnected() || display.isRemoved() || server.distanceToSqr(pos.getCenter()) > 64) return true;
		String value = encoded(display.getPersistentData());
		if (hang) {
			LanternRiddle paper = LanternRiddle.read(read(held));
			if (paper == null || !value.isEmpty() || !player.mayBuild() || !player.level().mayInteract(player, anchor)
					|| player.getMainHandItem() != held && player.getOffhandItem() != held) return true;
			BlockState root = display.getBlockState();
			Tag stored = ItemStack.CODEC.encodeStart(player.level().registryAccess().createSerializationContext(NbtOps.INSTANCE),
					held.copyWithCount(1)).result().orElse(null);
			if (stored == null) return true;
			if (!root.hasProperty(HANGING) || root.getValue(HANGING)
					|| !player.level().setBlock(anchor, root.setValue(HANGING, true), Block.UPDATE_CLIENTS)) {
				return true;
			}
			display.getPersistentData().put(PAPER, stored);
			display.getPersistentData().putString(RIDDLE, paper.encode());
			display.setChanged();
			held.shrink(1);
			if (root.getValue(FestivalFixture.LIT) && paper.author().equals(server.getUUID())) {
				FestivalAchievements.award(server, 37);
			}
		} else {
			LanternRiddle paper = LanternRiddle.read(value);
			if (paper != null) {
				guess(server, paper, () -> !display.isRemoved() && server.level() == display.getLevel()
						&& player.distanceToSqr(pos.getCenter()) <= 64 && server.level().hasChunkAt(anchor)
						&& server.level().getBlockEntity(anchor) == display && display.getBlockState().getValue(HANGING)
						&& encoded(display.getPersistentData()).equals(value));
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
		CompoundTag data = display.getPersistentData();
		// 旧存档只存谜题，新存档还保留原纸的自定义名称等物品数据。
		ItemStack paper = ItemStack.EMPTY;
		if (data.contains(PAPER)) {
			paper = ItemStack.CODEC.parse(level.registryAccess().createSerializationContext(NbtOps.INSTANCE),
					data.getCompoundOrEmpty(PAPER)).result().orElse(ItemStack.EMPTY);
		}
		if (!paper.is(YearEchoItems.LANTERN_RIDDLE.get()) || !value.equals(read(paper))) {
			paper = new ItemStack(YearEchoItems.LANTERN_RIDDLE.get());
			save(paper, value);
		}
		data.remove(PAPER);
		data.remove(RIDDLE);
		Block.popResource(level, display.getBlockPos(), paper.copyWithCount(1));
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
