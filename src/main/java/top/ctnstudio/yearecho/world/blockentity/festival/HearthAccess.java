package top.ctnstudio.yearecho.world.blockentity.festival;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.resource.Resource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import top.ctnstudio.yearecho.common.recipe.HearthBatch;
import top.ctnstudio.yearecho.registry.YearEchoBlockEntityTypes;

public abstract class HearthAccess<T extends Resource> extends SnapshotJournal<Integer> implements ResourceHandler<T> {
	final RuralHearthEntity hearth;

	private HearthAccess(RuralHearthEntity hearth) {
		this.hearth = hearth;
	}

	public static void register(RegisterCapabilitiesEvent event) {
		BlockEntityType<RuralHearthEntity> type = YearEchoBlockEntityTypes.RURAL_HEARTH.get();
		event.registerBlockEntity(Capabilities.Item.BLOCK, type, (hearth, side) -> new Ingredients(hearth));
		event.registerBlockEntity(Capabilities.Fluid.BLOCK, type, (hearth, side) -> new Water(hearth));
	}

	@Override
	public int extract(int index, T resource, int amount, TransactionContext transaction) {
		return 0;
	}

	private static final class Ingredients extends HearthAccess<ItemResource> {
		Ingredients(RuralHearthEntity hearth) {
			super(hearth);
		}

		@Override
		public int size() {
			return HearthBatch.LIMIT;
		}

		@Override
		public ItemResource getResource(int index) {
			return index < hearth.batch.size() ? ItemResource.of(hearth.batch.get(index)) : ItemResource.EMPTY;
		}

		@Override
		public long getAmountAsLong(int index) {
			return index < hearth.batch.size() ? 1 : 0;
		}

		@Override
		public long getCapacityAsLong(int index, ItemResource resource) {
			return 1;
		}

		@Override
		public boolean isValid(int index, ItemResource resource) {
			return index >= 0 && index < size() && !resource.isEmpty();
		}

		@Override
		public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
			if (amount <= 0 || !isValid(index, resource) || !hearth.canInsert() || index != hearth.batch.size()) return 0;
			updateSnapshots(transaction);
			hearth.batch.add(resource.toStack(1));
			return 1;
		}

		@Override
		protected Integer createSnapshot() {
			return hearth.batch.size();
		}

		@Override
		protected void revertToSnapshot(Integer size) {
			while (hearth.batch.size() > size) {
				hearth.batch.removeLast();
			}
		}

		@Override
		protected void onRootCommit(Integer originalState) {
			hearth.reset();
		}
	}

	private static final class Water extends HearthAccess<FluidResource> {
		private static final FluidResource WATER = FluidResource.of(Fluids.WATER);

		Water(RuralHearthEntity hearth) {
			super(hearth);
		}

		@Override
		public int size() {
			return 1;
		}

		@Override
		public FluidResource getResource(int index) {
			return hearth.water == 0 ? FluidResource.EMPTY : WATER;
		}

		@Override
		public long getAmountAsLong(int index) {
			return hearth.water;
		}

		@Override
		public long getCapacityAsLong(int index, FluidResource resource) {
			return HearthBatch.TANK;
		}

		@Override
		public boolean isValid(int index, FluidResource resource) {
			return index == 0 && WATER.equals(resource);
		}

		@Override
		public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
			if (!isValid(index, resource) || amount <= 0 || hearth.space() == 0) return 0;
			updateSnapshots(transaction);
			int added = Math.min(hearth.space(), amount);
			hearth.water += added;
			return added;
		}

		@Override
		protected Integer createSnapshot() {
			return hearth.water;
		}

		@Override
		protected void revertToSnapshot(Integer amount) {
			hearth.water = amount;
		}

		@Override
		protected void onRootCommit(Integer originalState) {
			hearth.setChanged();
		}
	}
}
