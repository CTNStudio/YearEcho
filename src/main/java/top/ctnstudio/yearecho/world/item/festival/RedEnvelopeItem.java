package top.ctnstudio.yearecho.world.item.festival;

import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import top.ctnstudio.yearecho.common.advancement.FestivalAchievements;
import top.ctnstudio.yearecho.common.gameplay.festival.EnvelopeRewards;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.world.menu.DecorationDialogMenu;
import top.ctnstudio.yearecho.world.menu.RedEnvelopeMenu;

public class RedEnvelopeItem extends Item {
	static final String AUTHOR = "yearecho_sender";
	static final String NAME = "yearecho_signature";
	static final String WISH = "yearecho_wish";

	public RedEnvelopeItem(Properties properties) {
		super(properties.component(DataComponents.TOOLTIP_DISPLAY,
				TooltipDisplay.DEFAULT.withHidden(DataComponents.CONTAINER, true)));
	}

	@Override
	public boolean canFitInsideContainerItems() {
		return false;
	}

	public static boolean accepts(ItemStack gift) {
		return validGift(gift) && !isContainer(gift);
	}

	private static boolean validGift(ItemStack gift) {
		return !gift.isEmpty() && gift.getCount() <= gift.getMaxStackSize()
				&& !(gift.getItem() instanceof RedEnvelopeItem) && gift.canFitInsideContainerItems()
				&& !gift.has(DataComponents.BUNDLE_CONTENTS);
	}

	private static boolean isContainer(ItemStack gift) {
		// In 26.1 the default container moved from the ender chest to the decorated pot.
		if (gift.is(Items.ENDER_CHEST)) return true;

		var contents = gift.get(DataComponents.CONTAINER);
		return contents != null && !(gift.is(Items.DECORATED_POT) && ItemContainerContents.EMPTY.equals(contents));
	}

	public static boolean sealed(ItemStack stack) {
		return stack.is(YearEchoItems.RED_ENVELOPE.get()) && (stack.has(DataComponents.CONTAINER)
				|| stack.has(YearEchoDataComponents.ENVELOPE_GIFTS.get()));
	}

	public static ItemStack gift(ItemStack stack) {
		List<ItemStack> contents = gifts(stack);
		return contents.isEmpty() ? ItemStack.EMPTY : contents.get(0);
	}

	/** 兼容单格旧包，损坏的多格包不允许部分领取。 */
	public static List<ItemStack> gifts(ItemStack stack) {
		if (!stack.is(YearEchoItems.RED_ENVELOPE.get()) || !sealed(stack)) return List.of();
		List<ItemStack> result = new ArrayList<>();
		ItemContainerContents contents = stack.getOrDefault(YearEchoDataComponents.ENVELOPE_GIFTS.get(),
				stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY));
		if (contents.getSlots() > RedEnvelopeMenu.SLOTS) return List.of();
		for (int slot = 0; slot < contents.getSlots(); slot++) {
			ItemStack item = contents.getStackInSlot(slot).copy();
			if (!accepts(item)) {
				if (contents.getSlots() == 1 && item.is(Items.ENDER_CHEST) && !item.has(DataComponents.CONTAINER)) {
					return List.of(item);
				}
				return List.of();
			}
			result.add(item);
		}
		return result;
	}

	public static ItemStack seal(ItemStack blank, ItemStack gift, String wish) {
		return pack(blank, List.of(gift), wish);
	}

	public static ItemStack seal(ItemStack blank, List<ItemStack> gifts, String wish, Player sender) {
		ItemStack sealed = pack(blank, gifts, wish);
		if (sealed.isEmpty()) return ItemStack.EMPTY;
		CustomData.update(YearEchoDataComponents.PRIVATE_PAPER.get(), sealed, tag -> {
			tag.putString(AUTHOR, sender.getUUID().toString());
			tag.putString(NAME, sender.getName().getString());
		});
		return sealed;
	}

	private static ItemStack pack(ItemStack blank, List<ItemStack> gifts, String wish) {
		if (gifts.isEmpty() || gifts.size() > RedEnvelopeMenu.SLOTS || !gifts.stream().allMatch(RedEnvelopeItem::accepts)) {
			return ItemStack.EMPTY;
		}
		ItemStack sealed = blank.copyWithCount(1);
		sealed.set(DataComponents.MAX_STACK_SIZE, 1);
		// 原版组件只作封口外观标记，物品流不携带任何一格礼物。
		sealed.set(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
		sealed.set(YearEchoDataComponents.ENVELOPE_GIFTS.get(), ItemContainerContents.fromItems(gifts));
		CustomData.update(YearEchoDataComponents.PRIVATE_PAPER.get(), sealed, tag -> tag.putString(WISH, wish));
		return sealed;
	}

	/** 赠送期间原件留在发起人手里，拒绝、离线或换手都不需要补偿发物。 */
	public static void offer(ServerPlayer sender, ServerPlayer recipient, InteractionHand hand) {
		ItemStack stack = sender.getItemInHand(hand);
		if (recipient.containerMenu != recipient.inventoryMenu || sender == recipient || !holding(sender, hand, stack)
				|| recipient.hasDisconnected() || !recipient.isAlive() || recipient.isSpectator()
				|| sender.level() != recipient.level() || sender.distanceToSqr(recipient) > 36
				|| !sender.hasLineOfSight(recipient) || gifts(stack).isEmpty()) return;
		DecorationDialogMenu.open(recipient, "offer", () -> holding(sender, hand, stack)
						&& sender.level() == recipient.level() && sender.distanceToSqr(recipient) <= 36
						&& sender.hasLineOfSight(recipient),
				choice -> choice == 0 && deliver(recipient, List.of(stack.copyWithCount(1)), stack),
				sender.getName().getString());
	}

	private static boolean holding(ServerPlayer player, InteractionHand hand, ItemStack stack) {
		return player.isAlive() && !player.isRemoved() && !player.hasDisconnected() && !player.isSpectator()
				&& player.getItemInHand(hand) == stack && !stack.isEmpty() && sealed(stack);
	}

	private void preview(ServerPlayer player, InteractionHand hand, ItemStack stack) {
		CompoundTag data = stack.getOrDefault(YearEchoDataComponents.PRIVATE_PAPER.get(), CustomData.EMPTY).copyTag();
		String author = data.getStringOr(AUTHOR, "");
		DecorationDialogMenu.open(player, "open", () -> holding(player, hand, stack), choice -> {
			if (choice != 0 || !deliver(player, gifts(stack), stack)) return false;
			player.awardStat(Stats.ITEM_USED.get(this));
			if (!author.isEmpty() && !author.equals(player.getUUID().toString())) {
				FestivalAchievements.award(player, 41);
			}
			return true;
		}, data.getStringOr(NAME, ""), data.getStringOr(WISH, ""));
	}

	/** 仅写回已模拟成功的背包格，避免覆盖无关物品引用。 */
	private static boolean deliver(ServerPlayer recipient, List<ItemStack> gifts, ItemStack source) {
		if (gifts.isEmpty()) return false;
		Inventory inventory = recipient.getInventory();
		SimpleContainer planned = new SimpleContainer(36);
		for (int slot = 0; slot < planned.getContainerSize(); slot++) {
			planned.setItem(slot, inventory.getItem(slot).copy());
		}
		for (ItemStack gift : gifts) {
			if (!planned.addItem(gift.copy()).isEmpty()) {
				recipient.sendSystemMessage(Component.translatable("message.yearecho.envelope.full"));
				return false;
			}
		}
		for (int slot = 0; slot < planned.getContainerSize(); slot++) {
			if (!ItemStack.matches(inventory.getItem(slot), planned.getItem(slot))) {
				inventory.setItem(slot, planned.getItem(slot));
			}
		}
		source.shrink(1);
		inventory.setChanged();
		return true;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!(player instanceof ServerPlayer server) || player.isSpectator()) {
			return InteractionResult.SUCCESS;
		}

		boolean luckyMoney = stack.is(YearEchoItems.LUCKY_MONEY.get());
		if (!luckyMoney && !sealed(stack)) {
			server.openMenu(new SimpleMenuProvider((id, inventory, owner) ->
					new RedEnvelopeMenu(id, inventory, hand), stack.getHoverName()));
			return InteractionResult.SUCCESS;
		}

		if (!luckyMoney) {
			preview(server, hand, stack);
			return InteractionResult.SUCCESS;
		}

		List<ItemStack> rewards = EnvelopeRewards.roll(server, EnvelopeRewards.LUCKY_MONEY);
		if (rewards.isEmpty()) return InteractionResult.FAIL;

		server.awardStat(Stats.ITEM_USED.get(this));
		if (server.getAbilities().instabuild) {
			rewards.forEach(server.getInventory()::placeItemBackInInventory);
			return InteractionResult.SUCCESS;
		}
		if (stack.getCount() == 1) {
			ItemStack first = rewards.get(0);
			if (rewards.size() > 1) {
				// 先占用腾出的手持格，后续奖励才能与第一份合并。
				server.setItemInHand(hand, first);
				rewards.subList(1, rewards.size()).forEach(server.getInventory()::placeItemBackInInventory);
			}
			return InteractionResult.SUCCESS.heldItemTransformedTo(first);
		}
		stack.shrink(1);
		rewards.forEach(server.getInventory()::placeItemBackInInventory);
		return InteractionResult.SUCCESS;
	}
}
