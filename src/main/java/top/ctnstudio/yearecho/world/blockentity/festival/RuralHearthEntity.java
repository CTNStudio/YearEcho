package top.ctnstudio.yearecho.world.blockentity.festival;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import top.ctnstudio.yearecho.common.advancement.FestivalAchievements;
import top.ctnstudio.yearecho.common.recipe.HearthBatch;
import top.ctnstudio.yearecho.food.DumplingPlate;
import top.ctnstudio.yearecho.food.DumplingStack;
import top.ctnstudio.yearecho.food.MealServing;
import top.ctnstudio.yearecho.registry.YearEchoBlockEntityTypes;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.world.block.festival.RuralHearthBlock;

public class RuralHearthEntity extends BlockEntity {
	int water;
	int fuel;
	private int outputs;
	final List<ItemStack> batch = new ArrayList<>();
	private boolean finished;
	private int progress;
	private String active = "";

	public RuralHearthEntity(BlockPos pos, BlockState state) {
		super(YearEchoBlockEntityTypes.RURAL_HEARTH.get(), pos, state);
	}

	public boolean interact(Player player, InteractionHand hand, boolean front) {
		if (level == null || isRemoved() || !player.mayBuild()) return false;
		if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer user)) return true;

		ItemStack held = player.getItemInHand(hand);
		BlockState state = getBlockState();
		if (held.is(Items.FLINT_AND_STEEL) || held.is(YearEchoItems.LIGHTER.get())) {
			ignite(player, hand, held, state);
			return true;
		}
		if (held.is(Items.WATER_BUCKET)) {
			if (water >= HearthBatch.TANK || finished) return true;
			water = HearthBatch.TANK;
			player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, new ItemStack(Items.BUCKET)));
			setChanged();
			return true;
		}
		int burnTicks = front ? burnTime(held) : 0;
		if (burnTicks > 0) {
			addFuel(player, held, burnTicks);
			return true;
		}
		if (finished) {
			serve(user, hand, held);
			return true;
		}
		if (!held.isEmpty()) {
			if (!canInsert()) return true;
			batch.add(DumplingStack.supports(held) ? DumplingStack.take(held, player) : held.split(1));
			reset();
			return true;
		}
		if (!player.isShiftKeyDown()) {
			toggle(server, state, player);
			return true;
		}
		if (state.getValue(RuralHearthBlock.LID) || batch.isEmpty()) return true;
		player.getInventory().placeItemBackInInventory(batch.remove(batch.size() - 1));
		reset();
		return true;
	}

	private static int burnTime(ItemStack item) {
		if (item.is(ItemTags.COALS)) return 1600;
		if (item.is(ItemTags.LOGS_THAT_BURN) || item.is(ItemTags.PLANKS)) return 300;
		return item.is(Items.STICK) ? 100 : 0;
	}

	private void addFuel(Player player, ItemStack held, int burnTicks) {
		if (fuel >= HearthBatch.FUEL) return;
		fuel = Math.min(HearthBatch.FUEL, fuel + burnTicks);
		if (!player.getAbilities().instabuild) {
			held.shrink(1);
		}
		setChanged();
	}

	private void ignite(Player player, InteractionHand hand, ItemStack held, BlockState state) {
		if (state.getValue(BlockStateProperties.LIT)) return;
		if (fuel == 0) {
			message(player, "fuel");
			return;
		}
		if (!level.setBlockAndUpdate(worldPosition, state.cycle(BlockStateProperties.LIT))) return;
		if (!player.getAbilities().instabuild) {
			held.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
		}
		level.playSound(null, worldPosition, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 0.7F, 1.0F);
	}

	private void toggle(ServerLevel server, BlockState state, Player player) {
		if (!server.setBlockAndUpdate(worldPosition, state.cycle(RuralHearthBlock.LID))) return;
		server.playSound(null, worldPosition, SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.7F, 1.0F);
		if (state.getValue(RuralHearthBlock.LID) || batch.isEmpty()) return;
		HearthCooking plan = HearthCooking.match(server, batch);
		if (plan == null) {
			message(player, "invalid");
			return;
		}
		if (water < plan.water()) {
			message(player, "water");
		}
	}

	private void serve(ServerPlayer player, InteractionHand hand, ItemStack held) {
		int remaining = batch.size();
		ItemStack result = batch.get(0);
		Item vessel = MealServing.vessel(result);
		if (result.is(YearEchoItems.DUMPLING.get()) && DumplingPlate.accepts(held)) {
			DumplingPlate.fill(player, hand, held, batch);
		} else {
			if (!servePortion(player, held, result, vessel)) return;
		}
		if (outputs > 0) {
			outputs = Math.max(0, outputs - (remaining - batch.size()));
			FestivalAchievements.award(player, 38);
		}
		finished = !batch.isEmpty();
		reset();
	}

	private boolean servePortion(ServerPlayer player, ItemStack held, ItemStack result, Item vessel) {
		if (vessel == Items.AIR) {
			if (!held.isEmpty()) return false;
			player.getInventory().placeItemBackInInventory(batch.remove(0));
			return true;
		}
		if (!held.is(vessel)) {
			message(player, "vessel", new ItemStack(vessel).getHoverName());
			return false;
		}
		if (result.is(YearEchoItems.KITCHEN_GOD_CANDY.get()) || !player.getAbilities().instabuild) {
			held.shrink(1);
		}
		player.getInventory().placeItemBackInInventory(result.split(1));
		if (result.isEmpty()) {
			batch.remove(0);
		}
		return true;
	}

	private static void message(Player player, String key, Object... args) {
		if (player instanceof ServerPlayer user) {
			user.sendOverlayMessage(Component.translatable("message.yearecho.hearth." + key, args));
		}
	}

	boolean canInsert() {
		return !isRemoved() && !finished && batch.size() < HearthBatch.LIMIT && !getBlockState().getValue(RuralHearthBlock.LID);
	}

	int space() {
		return isRemoved() || finished ? 0 : HearthBatch.TANK - water;
	}

	void reset() {
		active = "";
		progress = 0;
		setChanged();
	}

	public void cook(BlockState state) {
		if (!(level instanceof ServerLevel server)) return;
		boolean lit = state.getValue(BlockStateProperties.LIT);
		boolean burning = lit && fuel > 0;
		if (burning) {
			fuel--;
			setChanged();
		}
		if (lit && fuel == 0) {
			server.setBlockAndUpdate(worldPosition, state.setValue(BlockStateProperties.LIT, false));
			server.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.7F, 1.0F);
		}
		if (finished || batch.isEmpty() || !state.getValue(RuralHearthBlock.LID)) return;
		if (!burning) {
			if (progress > 0 && server.getGameTime() % 2 == 0) {
				progress = HearthBatch.advance(progress, true, false);
				setChanged();
			}
			return;
		}
		advance(server);
	}

	private void advance(ServerLevel server) {
		HearthCooking plan = HearthCooking.match(server, batch);
		if (plan == null) {
			if (!active.isEmpty()) {
				reset();
			}
			return;
		}
		if (!active.equals(plan.key())) {
			active = plan.key();
			progress = 0;
		}
		if (water < plan.water()) return;
		progress = HearthBatch.advance(progress, true, true);
		if (progress % 20 == 1) {
			server.sendParticles(ParticleTypes.CLOUD, worldPosition.getX() + 0.5, worldPosition.getY() + 1.2,
					worldPosition.getZ() + 0.5, 3, 0.18, 0.06, 0.18, 0.02);
			for (ServerPlayer player : server.players()) {
				if (worldPosition.closerToCenterThan(player.position(), 4)) {
					message(player, "seconds", (plan.ticks() - progress + 19) / 20);
				}
			}
		}
		if (progress < plan.ticks()) return;
		List<ItemStack> cooked = plan.finish(server, batch);
		water -= plan.water();
		batch.clear();
		batch.addAll(cooked);
		outputs = plan.batches();
		finished = true;
		reset();
		server.setBlockAndUpdate(worldPosition, getBlockState().setValue(RuralHearthBlock.LID, false));
	}

	public void dropContents() {
		if (!(level instanceof ServerLevel server)) return;
		for (ItemStack item : batch) {
			Containers.dropItemStack(server, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
					worldPosition.getZ() + 0.5, item);
		}
		batch.clear();
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		dropContents();
		super.preRemoveSideEffects(pos, state);
	}

	@Override
	protected void saveAdditional(ValueOutput tag) {
		super.saveAdditional(tag);
		tag.putInt("Water", water);
		tag.putInt("Fuel", fuel);
		tag.putInt("Outputs", outputs);
		tag.putBoolean("Finished", finished);
		tag.putString("Active", active);
		tag.putInt("Progress", progress);
		for (int i = 0; i < batch.size(); i++) {
			tag.store("Slot" + i, ItemStack.OPTIONAL_CODEC, batch.get(i));
		}
	}

	@Override
	protected void loadAdditional(ValueInput tag) {
		super.loadAdditional(tag);
		finished = tag.getBooleanOr("Finished", false);
		active = tag.getStringOr("Active", "");
		progress = tag.getIntOr("Progress", 0);
		water = Math.max(0, Math.min(HearthBatch.TANK, tag.getIntOr("Water", 0)));
		fuel = Math.max(0, Math.min(HearthBatch.FUEL, tag.getIntOr("Fuel", 0)));
		outputs = tag.getIntOr("Outputs", 0);
		batch.clear();
		for (int i = 0; i < (finished ? 2 : 1) * HearthBatch.LIMIT; i++) {
			ItemStack item = tag.read("Slot" + i, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
			if (!item.isEmpty()) {
				batch.add(item);
			}
		}
		if (batch.isEmpty()) {
			finished = false;
		}
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		return new CompoundTag();
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
