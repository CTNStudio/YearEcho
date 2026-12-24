package top.ctnstudio.yearecho.world.blockentity.festival;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import top.ctnstudio.yearecho.registry.YearEchoBlockEntityTypes;

public class PorcelainPlateBlockEntity extends BlockEntity {
	private ItemStack displayedItem = ItemStack.EMPTY;
	private float itemYaw;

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

	public ItemStack takeItem() {
		ItemStack item = displayedItem;
		display(ItemStack.EMPTY, 0);
		return item;
	}

	@Override
	protected void saveAdditional(CompoundTag tag) {
		super.saveAdditional(tag);
		tag.put("Item", displayedItem.save(new CompoundTag()));
		tag.putFloat("Yaw", itemYaw);
	}

	@Override
	public void load(CompoundTag tag) {
		super.load(tag);
		displayedItem = ItemStack.of(tag.getCompound("Item"));
		itemYaw = tag.getFloat("Yaw");
	}

	@Override
	public CompoundTag getUpdateTag() {
		return saveWithoutMetadata();
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
