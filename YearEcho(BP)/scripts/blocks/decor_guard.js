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

// 放置事件里的 face 是支撑方块被点击的那一面，支撑方块在放置格的相反方向
const SUPPORT_OFFSET = {
  Up: { x: 0, y: -1, z: 0 },
  Down: { x: 0, y: 1, z: 0 },
  North: { x: 0, y: 0, z: 1 },
  South: { x: 0, y: 0, z: -1 },
  East: { x: -1, y: 0, z: 0 },
  West: { x: 1, y: 0, z: 0 },
};

world.beforeEvents.playerPlaceBlock.subscribe((event) => {
  const offset = SUPPORT_OFFSET[event.face];
  if (!offset) return;

  const location = event.block.location;
  const support = event.block.dimension.getBlock({
    x: location.x + offset.x,
    y: location.y + offset.y,
    z: location.z + offset.z,
  });
  if (support && DECOR.has(support.typeId)) event.cancel = true;
});
