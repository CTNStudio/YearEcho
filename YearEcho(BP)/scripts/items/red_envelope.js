import { GameMode, ItemStack, world } from "@minecraft/server";
import { grant } from "../lib/achievements/index.js";

const RED_ENVELOPE = "yearecho:red_envelope";
const COPPER_COIN = "yearecho:copper_coin";
const LUCKY_MONEY = "yearecho:lucky_money";
const GUIDE_ENVELOPE = "yearecho:guide_envelope";

// 简化版拜年红包：右键拆开，随机得到 1~3 枚铜钱，25% 额外得到压岁钱
world.afterEvents.itemUse.subscribe((event) => {
  if (event.itemStack.typeId !== RED_ENVELOPE) return;
  const player = event.source;
  if (!player?.isValid) return;
  const inventory = player.getComponent("minecraft:inventory")?.container;
  if (!inventory) return;
  const slot = inventory.getSlot(player.selectedSlotIndex);
  const held = slot?.getItem();
  if (held?.typeId !== RED_ENVELOPE) return;

  if (player.getGameMode() !== GameMode.Creative) {
    if (held.amount > 1) {
      held.amount -= 1;
      slot.setItem(held);
    } else {
      slot.setItem(undefined);
    }
  }

  give(player, inventory, new ItemStack(COPPER_COIN, 1 + Math.floor(Math.random() * 3)));
  if (Math.random() < 0.25) give(player, inventory, new ItemStack(LUCKY_MONEY, 1));

  player.setDynamicProperty(GUIDE_ENVELOPE, true);
  grant(player, "red_envelope");
  player.dimension.playSound("random.orb", player.location, { volume: 0.6, pitch: 1.2 });
});

function give(player, inventory, stack) {
  const rest = inventory.addItem(stack);
  if (rest) player.dimension.spawnItem(rest, player.location);
}
