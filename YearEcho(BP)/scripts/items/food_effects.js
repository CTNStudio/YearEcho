import { world } from "@minecraft/server";
import { grant } from "../lib/achievements/index.js";

const DUMPLING = "yearecho:dumpling";
const GUIDE_FEAST = "yearecho:guide_feast";
const FEAST_ITEMS = new Set([
  DUMPLING,
  "yearecho:tangyuan",
  "yearecho:yuanxiao",
  "yearecho:laba_garlic",
]);

// 对齐宣传：吃饺子可能随机吃到铜钱（幸运）、糖果（速度）或红枣（再生）
world.afterEvents.itemCompleteUse.subscribe((event) => {
  const player = event.source;
  const id = event.itemStack?.typeId;
  if (!player?.isValid || !id) return;

  if (FEAST_ITEMS.has(id)) {
    player.setDynamicProperty(GUIDE_FEAST, true);
    grant(player, "feast");
  }
  if (id !== DUMPLING) return;

  const roll = Math.floor(Math.random() * 3);
  if (roll === 0) {
    player.addEffect("luck", 600, { amplifier: 0 });
    player.onScreenDisplay.setActionBar({ translate: "yearecho.dumpling.coin" });
    grant(player, "dumpling_coin");
  } else if (roll === 1) {
    player.addEffect("speed", 600, { amplifier: 0 });
    player.onScreenDisplay.setActionBar({ translate: "yearecho.dumpling.candy" });
  } else {
    player.addEffect("regeneration", 200, { amplifier: 0 });
    player.onScreenDisplay.setActionBar({ translate: "yearecho.dumpling.date" });
  }
});
