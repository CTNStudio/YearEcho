package top.ctnstudio.yearecho.world.item.festival;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import top.ctnstudio.yearecho.common.gameplay.festival.EnvelopeRewards;
import top.ctnstudio.yearecho.server.firecracker.PotTransfer;
import top.ctnstudio.yearecho.world.menu.RedEnvelopeMenu;
import top.ctnstudio.yearecho.registry.YearEchoItems;

import java.util.List;
import java.util.Set;

public class RedEnvelopeItem extends Item {
	private static final String GIFT = "yearecho_gift";
	private static final String WISH = "yearecho_wish";
	// These blocks have a container component even when empty in 1.21.1.
	private static final Set<Item> CONTAINERS = Set.of(Items.CHISELED_BOOKSHELF, Items.CHEST, Items.ENDER_CHEST,
			Items.TRAPPED_CHEST, Items.BARREL, Items.FURNACE, Items.SMOKER, Items.BLAST_FURNACE, Items.HOPPER,
			Items.DISPENSER, Items.DROPPER, Items.BREWING_STAND, Items.CAMPFIRE, Items.SOUL_CAMPFIRE);

	public RedEnvelopeItem(Properties properties) {
		super(properties);
	}

	@Override
	public boolean canFitInsideContainerItems() {
		return false;
	}

	public static boolean accepts(ItemStack gift) {
		return validGift(gift) && !CONTAINERS.contains(gift.getItem()) && !storesItems(gift);
	}

	private static boolean validGift(ItemStack gift) {
		return !gift.isEmpty() && gift.getCount() <= gift.getMaxStackSize()
				&& !(gift.getItem() instanceof RedEnvelopeItem) && gift.getItem().canFitInsideContainerItems()
				&& !gift.is(Items.BUNDLE);
	}

	private static boolean storesItems(ItemStack gift) {
		var data = BlockItem.getBlockEntityData(gift);
		return data != null && (data.contains("Items") || data.contains("item")
				|| PotTransfer.hasStoredItem(data));
	}

	@Override
	public int getMaxStackSize(ItemStack stack) {
		return sealed(stack) ? 1 : super.getMaxStackSize(stack);
	}

	public static boolean sealed(ItemStack stack) {
		return stack.getTagElement(GIFT) != null;
	}

	public static ItemStack gift(ItemStack stack) {
		var gift = contents(stack);
		return accepts(gift) ? gift : ItemStack.EMPTY;
	}

	private static ItemStack contents(ItemStack stack) {
		if (!stack.is(YearEchoItems.RED_ENVELOPE.get())) return ItemStack.EMPTY;
		CompoundTag contents = stack.getTagElement(GIFT);
		if (contents == null) return ItemStack.EMPTY;
		return ItemStack.of(contents);
	}

	public static ItemStack seal(ItemStack blank, ItemStack gift, String wish) {
		ItemStack sealed = blank.copyWithCount(1);
		sealed.getOrCreateTag().put(GIFT, gift.save(new CompoundTag()));
		sealed.getOrCreateTag().putString(WISH, wish);
		return sealed;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!(player instanceof ServerPlayer server) || player.isSpectator()) {
			return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
		}

		boolean luckyMoney = stack.is(YearEchoItems.LUCKY_MONEY.get());
		if (!luckyMoney && !sealed(stack)) {
			server.openMenu(new SimpleMenuProvider((id, inventory, owner) ->
					new RedEnvelopeMenu(id, inventory, hand), stack.getHoverName()));
			return InteractionResultHolder.success(stack);
		}

		var rewards = luckyMoney ? EnvelopeRewards.roll(server, EnvelopeRewards.LUCKY_MONEY) : unseal(server, stack);
		if (rewards.isEmpty()) return InteractionResultHolder.fail(stack);

		server.awardStat(Stats.ITEM_USED.get(this));
		if (luckyMoney && server.getAbilities().instabuild) {
			rewards.forEach(server.getInventory()::placeItemBackInInventory);
			return InteractionResultHolder.success(stack);
		}
		// Forge 会恢复创造模式返回栈的数量，另行同步已封红包的拆包结果。
		if (server.isCreative()) {
			if (stack.getCount() == 1) {
				server.setItemInHand(hand, rewards.get(0));
			} else {
				server.setItemInHand(hand, stack.copyWithCount(stack.getCount() - 1));
				server.getInventory().placeItemBackInInventory(rewards.get(0));
			}
			server.inventoryMenu.sendAllDataToRemote();
			return InteractionResultHolder.success(stack);
		}
		if (stack.getCount() == 1) {
			var first = rewards.get(0);
			if (rewards.size() > 1) {
				// 先占用腾出的手持格，后续奖励才能与第一份合并。
				server.setItemInHand(hand, first);
				rewards.subList(1, rewards.size()).forEach(server.getInventory()::placeItemBackInInventory);
			}
			return InteractionResultHolder.success(first);
		}
		stack.shrink(1);
		rewards.forEach(server.getInventory()::placeItemBackInInventory);
		return InteractionResultHolder.success(stack);
	}

	private static List<ItemStack> unseal(ServerPlayer player, ItemStack stack) {
		// Earlier saves can hold containers. Let players recover them only by opening the envelope.
		var gift = contents(stack);
		if (!validGift(gift)) return List.of();

		String wish = stack.getOrCreateTag().getString(WISH);
		if (!wish.isBlank()) {
			player.sendSystemMessage(Component.translatable("message.yearecho.envelope.wish", wish));
		}
		return List.of(gift);
	}
}
