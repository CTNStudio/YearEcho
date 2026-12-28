package top.ctnstudio.yearecho.world.blockentity.festival;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;
import top.ctnstudio.yearecho.common.recipe.HearthRecipe;
import top.ctnstudio.yearecho.registry.HearthRecipes;
import top.ctnstudio.yearecho.registry.YearEchoBlockEntityTypes;
import top.ctnstudio.yearecho.world.block.festival.RuralHearthBlock;

public class RuralHearthEntity extends BlockEntity {
	private final List<ItemStack> batch = new ArrayList<>();
	private boolean finished;
	private int progress;
	private String active = "";

	public RuralHearthEntity(BlockPos pos, BlockState state) {
		super(YearEchoBlockEntityTypes.RURAL_HEARTH.get(), pos, state);
	}

	public boolean interact(Player player, InteractionHand hand) {
		if (level == null || isRemoved() || !player.mayBuild()) return false;

		var held = player.getItemInHand(hand);
		boolean ignite = held.is(Items.FLINT_AND_STEEL);
		if (!ignite && !getBlockState().getValue(RuralHearthBlock.LID) && exchange(player, held)) return true;
		if (!ignite && !held.isEmpty()) return false;

		var state = getBlockState();
		boolean lid = !ignite && !player.isShiftKeyDown();
		if (!lid && state.getValue(BlockStateProperties.LIT) == ignite) return true;
		if (level.isClientSide()) return true;

		var next = state.cycle(lid ? RuralHearthBlock.LID : BlockStateProperties.LIT);
		if (!level.setBlockAndUpdate(worldPosition, next)) return true;

		if (ignite) {
			held.hurtAndBreak(1, player, owner -> owner.broadcastBreakEvent(hand));
		}
		var sound = lid ? SoundEvents.STONE_BUTTON_CLICK_ON : ignite ? SoundEvents.FLINTANDSTEEL_USE : SoundEvents.FIRE_EXTINGUISH;
		level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, 0.7F, 1.0F);
		return true;
	}

	private boolean exchange(Player player, ItemStack held) {
		if (!held.isEmpty()) {
			if (!level.isClientSide() && !finished && batch.size() < 7) {
				batch.add(held.split(1));
				reset();
			}
			return true;
		}

		if (batch.isEmpty()) return false;
		if (player.isShiftKeyDown() ? getBlockState().getValue(BlockStateProperties.LIT) : !finished) return false;
		if (level instanceof ServerLevel) {
			var taken = batch.remove(0);
			finished = finished && !batch.isEmpty();
			reset();
			player.getInventory().placeItemBackInInventory(taken);
		}
		return true;
	}

	private void reset() {
		active = "";
		progress = 0;
		setChanged();
		if (level != null) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
		}
	}

	public void cook(BlockState state) {
		if (!(level instanceof ServerLevel server) || finished || batch.isEmpty()
				|| !state.getValue(BlockStateProperties.LIT) || !state.getValue(RuralHearthBlock.LID)) return;
		var recipe = find(server, HearthRecipes.COMMON.get());
		if (recipe == null) {
			recipe = find(server, HearthRecipes.LOCAL.get());
		}
		if (recipe == null) {
			if (progress != 0) {
				reset();
			}
			return;
		}
		var formula = recipe.formula();
		String key = formula.toString();
		if (!active.equals(key)) {
			active = key;
			progress = 0;
		}
		setChanged();
		if (++progress < formula.time()) return;

		finish(formula);
	}

	private void finish(HearthRecipe.Formula formula) {
		var output = new ArrayList<ItemStack>();
		output.add(formula.output());
		for (var item : batch) {
			var remainder = item.getCraftingRemainingItem();
			if (!remainder.isEmpty()) {
				output.add(remainder);
			}
		}
		batch.clear();
		batch.addAll(output);
		finished = true;
		reset();
	}

	@Nullable
	private HearthRecipe find(ServerLevel server, RecipeType<HearthRecipe> type) {
		return server.getRecipeManager().getAllRecipesFor(type).stream()
				.filter(entry -> entry.formula().accepts(batch))
				.min(Comparator.comparing(entry -> entry.getId().toString()))
				.orElse(null);
	}

	public void dropContents() {
		if (!(level instanceof ServerLevel server)) return;
		for (var item : batch) {
			Containers.dropItemStack(server, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
					worldPosition.getZ() + 0.5, item);
		}
		batch.clear();
	}

	@Override
	protected void saveAdditional(CompoundTag tag) {
		super.saveAdditional(tag);
		tag.putBoolean("Finished", finished);
		tag.putString("Active", active);
		tag.putInt("Progress", progress);
		for (int i = 0; i < batch.size(); i++) {
			tag.put("Slot" + i, batch.get(i).save(new CompoundTag()));
		}
	}

	@Override
	public void load(CompoundTag tag) {
		super.load(tag);
		finished = tag.getBoolean("Finished");
		active = tag.getString("Active");
		progress = tag.getInt("Progress");
		batch.clear();
		for (int i = 0; i < 8; i++) {
			var item = ItemStack.of(tag.getCompound("Slot" + i));
			if (!item.isEmpty()) {
				batch.add(item);
			}
		}
		if (batch.isEmpty()) {
			finished = false;
		}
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
