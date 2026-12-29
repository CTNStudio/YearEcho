package top.ctnstudio.yearecho.world.blockentity.festival;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import top.ctnstudio.yearecho.food.TableDish;
import top.ctnstudio.yearecho.registry.YearEchoBlockEntityTypes;

public class PorcelainPlateBlockEntity extends BlockEntity {
	private ItemStack displayedItem = ItemStack.EMPTY;
	private float itemYaw;
	private boolean served;

	public PorcelainPlateBlockEntity(BlockPos pos, BlockState state) {
		super(YearEchoBlockEntityTypes.PORCELAIN_PLATE.get(), pos, state);
	}

	public boolean isEmpty() {
		return displayedItem.isEmpty();
	}

	public ItemStack getDisplayedItem() {
		return displayedItem;
	}

	public float getItemYaw() {
		return itemYaw;
	}

	public void display(ItemStack item, float yaw) {
		displayedItem = item;
		itemYaw = yaw;
		setChanged();
		level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
	}

	public void placeDish(ItemStack stack, float yaw) {
		served = true;
		display(stack.copyWithCount(1), yaw);
	}

	public boolean isServed() {
		return served;
	}

	public boolean eat(Player player) {
		TableDish dish = TableDish.of(displayedItem.getItem());
		if (!served || dish == null || !player.getMainHandItem().isEmpty()) return false;
		if (player instanceof ServerPlayer diner) {
			ItemStack rest = dish.serve(displayedItem, diner);
			served = !rest.isEmpty();
			display(rest, itemYaw);
		}
		return true;
	}

	public ItemStack takeItem() {
		ItemStack item = displayedItem;
		display(ItemStack.EMPTY, 0);
		return item;
	}

	@Override
	protected void saveAdditional(ValueOutput tag) {
		super.saveAdditional(tag);
		tag.store("Item", ItemStack.OPTIONAL_CODEC, displayedItem);
		tag.putFloat("Yaw", itemYaw);
		tag.putBoolean("Served", served);
	}

	@Override
	protected void loadAdditional(ValueInput tag) {
		super.loadAdditional(tag);
		displayedItem = tag.read("Item", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
		served = tag.getBooleanOr("Served", false);
		itemYaw = tag.getFloatOr("Yaw", 0);
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		if (!isEmpty() && level instanceof ServerLevel server) {
			Containers.dropItemStack(server, pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, displayedItem);
		}
		super.preRemoveSideEffects(pos, state);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		// 追踪者只需外观和朝向。持久化内容可能嵌套红包、容器或混馅，不能复用完整存档。
		ItemStack visual = displayedItem.isEmpty() ? ItemStack.EMPTY : new ItemStack(displayedItem.getItem());
		TagValueOutput tag = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
		tag.store("Item", ItemStack.OPTIONAL_CODEC, visual);
		tag.putFloat("Yaw", itemYaw);
		tag.putBoolean("Served", served);
		return tag.buildResult();
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
