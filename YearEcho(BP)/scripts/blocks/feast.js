import { world } from "@minecraft/server";
import { grant } from "../lib/achievements/index.js";

const SERVINGS = "yearecho:servings";

// 4 份的合菜：吃完最后一份变成对应餐具或直接消失
const FEAST = new Map([
  ["yearecho:poon_choi", undefined],
  ["yearecho:rice_cake", undefined],
  ["yearecho:whole_fish", "yearecho:porcelain_plate"],
]);

// 单份碗装：吃完留下空碗
const SINGLE = new Map([
  ["yearecho:laba_porridge", "yearecho:porcelain_bowl"],
]);

// 对齐 Java FeastBlock：附近 5 格内玩家获得 10 秒生命恢复
const SHARE_RADIUS = 5;
const REGEN_TICKS = 200;

world.afterEvents.playerInteractWithBlock.subscribe((event) => {
  if (event.isFirstEvent === false) return;
  // Java FeastBlock.useWithoutItem：必须空手
  if (event.itemStack) return;

  const block = event.block;
  const id = block.typeId;
  const isFeast = FEAST.has(id);
  const isSingle = SINGLE.has(id);
  if (!isFeast && !isSingle) return;

  const player = event.player;
  if (!player.isValid) return;
  const dimension = block.dimension;
  const { x, y, z } = block.location;
  const center = { x: x + 0.5, y: y + 0.5, z: z + 0.5 };

  if (isSingle) {
    block.setType(SINGLE.get(id));
  } else {
    const raw = block.permutation.getState(SERVINGS);
    const servings = typeof raw === "number" ? raw : 4;
    if (servings > 1) {
      block.setPermutation(block.permutation.withState(SERVINGS, servings - 1));
    } else {
      const empty = FEAST.get(id);
      if (empty) block.setType(empty);
      else block.setType("minecraft:air");
    }
  }

  // 原版没有饱食度 API，用饱和效果近似 JE 的 player.getFoodData().eat(4, 0.6)
  player.setDynamicProperty("yearecho:guide_feast", true);
  grant(player, "feast");
  player.addEffect("saturation", 20, { amplifier: 4, showParticles: false });
  for (const guest of dimension.getPlayers({ location: center, maxDistance: SHARE_RADIUS })) {
    if (!guest.isValid) continue;
    guest.addEffect("regeneration", REGEN_TICKS, { amplifier: 0 });
  }
  dimension.playSound("random.burp", center, { volume: 0.45, pitch: 1.2 });
});
