import { world } from "@minecraft/server";

// 贴面的平面装饰是薄片，不能当成支撑面继续往上叠方块
const DECOR = new Set([
  "yearecho:fu",
  "yearecho:vertical_couplet",
  "yearecho:couplet_banner",
  "yearecho:diamond_painting",
  "yearecho:paper_cut",
  "yearecho:qin_qiong_print",
  "yearecho:yuchi_gong_print",
  "yearecho:zhong_kui_print",
]);

// 当前接口里没有 playerPlaceBlock，改用交互前事件拦截：
// 点击装饰方块时手里拿着物品（方块、火把等）就取消，避免在装饰上叠放
world.beforeEvents.playerInteractWithBlock.subscribe((event) => {
  if (!DECOR.has(event.block.typeId)) return;
  if (!event.itemStack) return;
  event.cancel = true;
});
