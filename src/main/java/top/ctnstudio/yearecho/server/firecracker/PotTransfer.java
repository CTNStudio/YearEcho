package top.ctnstudio.yearecho.server.firecracker;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.Containers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import top.ctnstudio.yearecho.common.gameplay.firecracker.fuse.FuseState;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.registry.YearEchoItemTags;
import top.ctnstudio.yearecho.util.server.firecracker.FuseStackUtil;

public final class PotTransfer {
	private static final String CONTENTS = "yearecho:pot_contents";

	// In 1.20.1 decorated pots have no inventory. The block entity owns the saved slot.
	public static boolean hasStoredItem(CompoundTag blockData) {
		return blockData.getCompound("ForgeData").contains(CONTENTS);
	}

	public static ItemStack stored(DecoratedPotBlockEntity pot) {
		var data = pot.getPersistentData();
		return data.contains(CONTENTS) ? ItemStack.of(data.getCompound(CONTENTS)) : ItemStack.EMPTY;
	}

	static SimpleContainer inventory(DecoratedPotBlockEntity pot) {
		var slot = new SimpleContainer(1);
		slot.setItem(0, stored(pot));
		slot.addListener(inventory -> {
			var stack = inventory.getItem(0);
			if (stack.isEmpty()) {
				pot.getPersistentData().remove(CONTENTS);
			} else {
				pot.getPersistentData().put(CONTENTS, stack.save(new CompoundTag()));
			}
			pot.setChanged();
			if (pot.getLevel() instanceof ServerLevel level) {
				FirecrackerScheduler.containerChanged(level, pot.getBlockPos(), pot);
			}
		});
		return slot;
	}

	public static void release(ServerLevel level, BlockPos pos) {
		if (!(level.getBlockEntity(pos) instanceof DecoratedPotBlockEntity pot)) return;
		var slot = inventory(pot);
		if (!slot.isEmpty()) {
			Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), slot.removeItem(0, slot.getMaxStackSize()));
		}
	}

	public static boolean atMouth(ServerLevel level, Vec3 foot, ItemStack stack, @Nullable Entity owner) {
		BlockPos pos = BlockPos.containing(foot.add(0, -0.01, 0));
		if (Math.abs(foot.y - pos.getY() - 1) > 0.01 || Math.abs(foot.x - pos.getX() - 0.5) > 0.25
				|| Math.abs(foot.z - pos.getZ() - 0.5) > 0.25) {
			return false;
		}
		return insert(level, pos, stack, owner);
	}

	public static void dropped(ServerLevel level, ItemEntity item) {
		if (item.isRemoved() || !item.onGround() || !item.getItem().is(YearEchoItemTags.FIRECRACKERS)) {
			return;
		}
		if (atMouth(level, item.position(), item.getItem(), item.getOwner())) {
			item.discard();
		}
	}

	public static void place(ServerLevel level, BlockPos pos, Player player, ItemStack held) {
		if (!insert(level, pos, held.copyWithCount(1), player)) {
			return;
		}
		if (!player.getAbilities().instabuild || YearEchoDataComponents.FUSE.has(held)) {
			held.shrink(1);
		}
	}

	private static boolean insert(ServerLevel level, BlockPos pos, ItemStack stack, @Nullable Entity owner) {
		if (stack.isEmpty() || !stack.is(YearEchoItemTags.FIRECRACKERS) || !level.hasChunkAt(pos)
				|| !(level.getBlockEntity(pos) instanceof DecoratedPotBlockEntity pot)) {
			return false;
		}
		if (owner instanceof Player player && (!player.mayBuild() || !level.mayInteract(player, pos))) {
			return false;
		}
		var slot = inventory(pot);
		ItemStack stored = slot.getItem(0);
		if (!stored.isEmpty() && !ItemStack.isSameItemSameTags(stored, stack)) {
			return false;
		}
		int count = stored.getCount() + stack.getCount();
		if (count > stack.getMaxStackSize()) {
			return false;
		}
		ItemStack deposit = stack.copyWithCount(count);
		FuseState fuse = FuseStackUtil.explosiveFuse(deposit);
		if (stored.isEmpty() && fuse != null) {
			YearEchoDataComponents.FUSE.set(deposit, fuse.withNewId().withEnvironmentExposed(false));
		}
		slot.setItem(0, deposit);
		level.playSound(null, pos, SoundEvents.DECORATED_POT_HIT, SoundSource.BLOCKS, 1.0F, 0.7F + 0.5F * count / stack.getMaxStackSize());
		level.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 7, 0, 0, 0, 0);
		level.gameEvent(owner, GameEvent.BLOCK_CHANGE, pos);
		return true;
	}
}
