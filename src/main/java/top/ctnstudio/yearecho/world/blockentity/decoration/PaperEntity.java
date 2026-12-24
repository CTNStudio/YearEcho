package top.ctnstudio.yearecho.world.blockentity.decoration;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;
import top.ctnstudio.yearecho.common.decoration.Ink;
import top.ctnstudio.yearecho.common.decoration.PaperRun;
import top.ctnstudio.yearecho.common.decoration.PaperSurface;
import top.ctnstudio.yearecho.registry.YearEchoBlockEntityTypes;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;

public class PaperEntity extends BlockEntity {
	private String ink = "";
	private @Nullable PaperSurface cachedSurface;

	public PaperEntity(BlockPos pos, BlockState state) {
		super(YearEchoBlockEntityTypes.PAPER.get(), pos, state);
	}

	public String ink() {
		return ink;
	}

	public void setInk(String value) {
		if (ink.equals(value) || !Ink.valid(value)) return;
		ink = value;
		setChanged();
		if (level != null && !level.isClientSide()) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
		}
	}

	public void invalidateSurface() {
		cachedSurface = null;
	}

	public PaperSurface surface() {
		if (cachedSurface == null || cachedSurface.state != getBlockState()) {
			cachedSurface = PaperSurface.resolve(level, worldPosition, getBlockState());
		}
		return cachedSurface;
	}

	@Override
	protected void collectImplicitComponents(DataComponentMap.Builder components) {
		super.collectImplicitComponents(components);
		var result = new ItemStack(getBlockState().getBlock());
		if (PaperRun.copyArtwork(this, result)) {
			components.set(YearEchoDataComponents.ARTWORK.get(), result.get(YearEchoDataComponents.ARTWORK.get()));
		}
	}

	@Override
	public void removeComponentsFromTag(ValueOutput output) {
		super.removeComponentsFromTag(output);
		output.discard("Ink");
	}

	@Override
	protected void saveAdditional(ValueOutput tag) {
		super.saveAdditional(tag);
		tag.putString("Ink", ink);
	}

	@Override
	protected void loadAdditional(ValueInput tag) {
		super.loadAdditional(tag);
		String value = tag.getStringOr("Ink", "");
		ink = Ink.valid(value) ? value : "";
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		return saveWithoutMetadata(registries);
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
