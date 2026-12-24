package top.ctnstudio.yearecho.world.blockentity.granular;

import top.ctnstudio.yearecho.common.gameplay.granular.GrainSnapshot;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import top.ctnstudio.yearecho.registry.YearEchoBlockEntityTypes;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** Identity and contents of a placed dustpan. */
public class GrainCell extends BlockEntity {
	private static final Map<Level,Set<BlockPos>> CLIENT_PANS = new WeakHashMap<>();

	private GrainSnapshot cargo = GrainSnapshot.EMPTY;
	private boolean taken;
	private int key;

	public GrainCell(BlockPos pos, BlockState state) {
		super(YearEchoBlockEntityTypes.GRAIN_CELL.get(), pos, state);
		key = (pos.hashCode() & 0x7fffff) + 1;
	}

	public static Set<BlockPos> pans(Level level) {
		return CLIENT_PANS.getOrDefault(level, Set.of());
	}

	public GrainSnapshot cargo() { return cargo; }

	public void cargo(GrainSnapshot cargo) {
		if (this.cargo.equals(cargo)) return;
		this.cargo = cargo;
		identify(key);
	}

	public int key() { return key; }

	public boolean taken() { return taken; }

	public boolean takePan(ServerLevel server) {
		if (taken || isRemoved()) return false;
		taken = true;
		if (server.removeBlock(worldPosition, false)) return true;
		taken = false;
		return false;
	}

	public void identify(int id) {
		if (id > 0) { key = id; }
		setChanged();
		if (level instanceof ServerLevel server) { server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS); }
	}

	@Override
	public void onLoad() {
		super.onLoad();
		if (level instanceof ServerLevel server) { server.scheduleTick(worldPosition, getBlockState().getBlock(), 3); }
		else {
			if (level != null && level.isClientSide) { CLIENT_PANS.computeIfAbsent(level, ignored -> new HashSet<>()).add(worldPosition); }
		}
	}

	@Override
	public void setRemoved() {
		if (level != null && level.isClientSide && CLIENT_PANS.containsKey(level)) { CLIENT_PANS.get(level).remove(worldPosition); }
		super.setRemoved();
	}

	@Override
	protected void saveAdditional(CompoundTag tag) {
		super.saveAdditional(tag);
		if (!cargo.empty()) { tag.put("PanLoad", cargo.save()); }
		tag.putInt("Key", key);
	}

	@Override
	public void load(CompoundTag tag) {
		super.load(tag);
		cargo = tag.contains("PanLoad") ? GrainSnapshot.load(tag.getCompound("PanLoad"), true)
				: GrainSnapshot.legacyPan(tag.getCompound("Contents"));
		if (tag.getInt("Key") > 0) { key = tag.getInt("Key"); }
	}

	@Override
	public CompoundTag getUpdateTag() {
		return saveWithoutMetadata();
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
