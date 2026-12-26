package top.ctnstudio.yearecho.world.item.festival;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import top.ctnstudio.yearecho.common.gameplay.festival.EnvelopeRewards;
import top.ctnstudio.yearecho.world.menu.RedEnvelopeMenu;
import top.ctnstudio.yearecho.registry.YearEchoItems;

import java.util.List;

public class RedEnvelopeItem extends Item {
	private static final String WISH = "yearecho_wish";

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
		return stack.has(DataComponents.CONTAINER);
	}

	public static ItemStack gift(ItemStack stack) {
		var gift = contents(stack);
		return accepts(gift) ? gift : ItemStack.EMPTY;
	}

	private static ItemStack contents(ItemStack stack) {
		if (!stack.is(YearEchoItems.RED_ENVELOPE.get())) return ItemStack.EMPTY;
		var contents = stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
		if (contents.getSlots() != 1) return ItemStack.EMPTY;
		return contents.getStackInSlot(0).copy();
	}

	public static ItemStack seal(ItemStack blank, ItemStack gift, String wish) {
		ItemStack sealed = blank.copyWithCount(1);
		sealed.set(DataComponents.MAX_STACK_SIZE, 1);
		sealed.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(gift)));
		CustomData.update(DataComponents.CUSTOM_DATA, sealed, tag -> tag.putString(WISH, wish));
		return sealed;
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

		var rewards = luckyMoney ? EnvelopeRewards.roll(server, EnvelopeRewards.LUCKY_MONEY) : unseal(server, stack);
		if (rewards.isEmpty()) return InteractionResult.FAIL;

		server.awardStat(Stats.ITEM_USED.get(this));
		if (luckyMoney && server.getAbilities().instabuild) {
			rewards.forEach(server.getInventory()::placeItemBackInInventory);
			return InteractionResult.SUCCESS;
		}
		if (stack.getCount() == 1) {
			var first = rewards.get(0);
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

	private static List<ItemStack> unseal(ServerPlayer player, ItemStack stack) {
		// Earlier saves can hold containers. Let players recover them only by opening the envelope.
		var gift = contents(stack);
		if (!validGift(gift)) return List.of();
		if (isContainer(gift) && !(gift.is(Items.ENDER_CHEST) && !gift.has(DataComponents.CONTAINER))) return List.of();

		String wish = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr(WISH, "");
		if (!wish.isBlank()) {
			player.sendSystemMessage(Component.translatable("message.yearecho.envelope.wish", wish));
		}
		return List.of(gift);
	}
}
