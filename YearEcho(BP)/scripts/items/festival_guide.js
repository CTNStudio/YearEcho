import { world } from "@minecraft/server";
import { grant } from "../lib/achievements/index.js";

const GUIDE = "yearecho:festival_guide";
const KEY_DECORATE = "yearecho:guide_decorate";
const KEY_FEAST = "yearecho:guide_feast";
const KEY_ENVELOPE = "yearecho:guide_envelope";

const DECOR_BLOCKS = new Set([
  "yearecho:fu",
  "yearecho:vertical_couplet",
  "yearecho:couplet_banner",
  "yearecho:diamond_painting",
  "yearecho:paper_cut",
  "yearecho:red_lantern",
  "yearecho:festival_lantern",
  "yearecho:qin_qiong_print",
  "yearecho:yuchi_gong_print",
  "yearecho:zhong_kui_print",
]);

world.afterEvents.playerPlaceBlock.subscribe((event) => {
  if (!DECOR_BLOCKS.has(event.block.typeId)) return;
  event.player?.setDynamicProperty(KEY_DECORATE, true);
  grant(event.player, "decorate");
});

// 简化版年俗指南：右键在聊天栏列出当前进度（装点房屋 / 年夜饭 / 拜年红包）
world.afterEvents.itemUse.subscribe((event) => {
  if (event.itemStack.typeId !== GUIDE) return;
  const player = event.source;
  if (!player?.isValid) return;

  player.sendMessage({ translate: "yearecho.guide.title" });
  const line = (key, doneKey, todoKey) => {
    player.sendMessage({ translate: player.getDynamicProperty(key) === true ? doneKey : todoKey });
  };
  line(KEY_DECORATE, "yearecho.guide.decorate.done", "yearecho.guide.decorate.todo");
  line(KEY_FEAST, "yearecho.guide.feast.done", "yearecho.guide.feast.todo");
  line(KEY_ENVELOPE, "yearecho.guide.envelope.done", "yearecho.guide.envelope.todo");

  if (
    player.getDynamicProperty(KEY_DECORATE) === true
    && player.getDynamicProperty(KEY_FEAST) === true
    && player.getDynamicProperty(KEY_ENVELOPE) === true
  ) {
    grant(player, "festival_complete");
  }
});
