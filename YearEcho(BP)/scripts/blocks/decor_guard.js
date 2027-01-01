import { world } from "@minecraft/server";
import { coupletLayout } from "./couplet_types.js";

// 贴面的平面装饰是薄片，不能当成支撑面继续往上叠方块
const WALL_DECOR = new Set([
  "yearecho:fu",
  "yearecho:paper_cut",
  "yearecho:qin_qiong_print",
  "yearecho:yuchi_gong_print",
  "yearecho:zhong_kui_print",
]);

export function isWallDecor(type) {
  return WALL_DECOR.has(type) || type.startsWith("yearecho:diamond_painting_") || !!coupletLayout(type);
}

// 放置前拦截尝试把纸饰当作支撑面的交互：
// 点击装饰方块时手里拿着物品（方块、火把等）就取消，避免在装饰上叠放
world.beforeEvents.playerInteractWithBlock.subscribe((event) => {
  if (!isWallDecor(event.block.typeId)) return;
  if (!event.itemStack) return;
  event.cancel = true;
});
