import { ItemStack, system, world } from "@minecraft/server";
import { grant } from "../lib/achievements/index.js";

const HALF = "yearecho:half";
const FACE = "minecraft:block_face";
const PRINT_TYPES = new Set([
  "yearecho:qin_qiong_print",
  "yearecho:yuchi_gong_print",
  "yearecho:zhong_kui_print",
]);
const QIN = "yearecho:qin_qiong_print";
const YUCHI = "yearecho:yuchi_gong_print";
const ZHONG = "yearecho:zhong_kui_print";

// block_face 是支撑方块被点击的面，支撑方块位于该方向的相反一侧
const FACE_OFFSETS = {
  north: { x: 0, y: 0, z: -1 },
  south: { x: 0, y: 0, z: 1 },
  east: { x: 1, y: 0, z: 0 },
  west: { x: -1, y: 0, z: 0 },
  up: { x: 0, y: 1, z: 0 },
  down: { x: 0, y: -1, z: 0 },
};
const HORIZONTAL = [
  { x: 1, y: 0, z: 0 },
  { x: -1, y: 0, z: 0 },
  { x: 0, y: 0, z: 1 },
  { x: 0, y: 0, z: -1 },
];

function hasSupport(block) {
  const face = block.permutation.getState(FACE);
  const offset = FACE_OFFSETS[face];
  if (!offset) return false;
  const { x, y, z } = block.location;
  const support = block.dimension.getBlock({ x: x - offset.x, y: y - offset.y, z: z - offset.z });
  return !!support && !support.isAir && !support.isLiquid;
}

function removePair(block, dropItem) {
  const type = block.typeId;
  const half = block.permutation.getState(HALF);
  const { x, y, z } = block.location;
  const dimension = block.dimension;
  const center = { x: x + 0.5, y: y + 0.5, z: z + 0.5 };
  const partnerY = half === "lower" ? y + 1 : y - 1;
  const partner = dimension.getBlock({ x, y: partnerY, z });
  if (partner && partner.typeId === type) partner.setType("minecraft:air");
  block.setType("minecraft:air");
  if (dropItem) dimension.spawnItem(new ItemStack(type), center);
}

// 对齐 Java DoorPrintBlock：下半段放下时自动补上半段，拆掉任一半同时清掉另一半
world.afterEvents.playerPlaceBlock.subscribe((event) => {
  const block = event.block;
  const type = block.typeId;
  if (!PRINT_TYPES.has(type)) return;
  if (block.permutation.getState(HALF) !== "lower") return;
  const face = block.permutation.getState(FACE);
  if (face === "up" || face === "down") return;

  const above = block.above();
  if (!above) return;
  if (!above.isAir) {
    const dimension = block.dimension;
    const center = { x: block.location.x + 0.5, y: block.location.y + 0.5, z: block.location.z + 0.5 };
    block.setType("minecraft:air");
    dimension.spawnItem(new ItemStack(type), center);
    return;
  }
  above.setPermutation(block.permutation.withState(HALF, "upper"));
  grant(event.player, "door_god");
});

world.afterEvents.playerBreakBlock.subscribe((event) => {
  const perm = event.brokenBlockPermutation;
  const type = perm?.type?.id;
  const { x, y, z } = event.block.location;
  const dimension = event.block.dimension;

  // 拆掉门画本身：另一半一起消失（玩家只拿到破坏的这一块的掉落物）
  if (PRINT_TYPES.has(type)) {
    const half = perm.getState(HALF);
    const partner = dimension.getBlock({ x, y: half === "lower" ? y + 1 : y - 1, z });
    if (partner && partner.typeId === type) partner.setType("minecraft:air");
    return;
  }

  // 拆掉支撑方块：贴在它侧面的门画失去支撑，整幅脱落并掉落
  for (const dir of HORIZONTAL) {
    const neighbor = dimension.getBlock({ x: x + dir.x, y, z: z + dir.z });
    if (!neighbor || !PRINT_TYPES.has(neighbor.typeId)) continue;
    if (!hasSupport(neighbor)) removePair(neighbor, true);
  }
});

// 驱怪结界：附近有钟馗门画，或同时有秦琼 + 尉迟恭门画时，范围内敌对生物虚弱且减速
const WARD_INTERVAL = 40;
const WARD_RADIUS = 6;
const WARD_SCAN_XZ = 4;
const WARD_SCAN_DOWN = 1;
const WARD_SCAN_UP = 2;

system.runInterval(() => {
  for (const player of world.getPlayers()) {
    if (!player.isValid) continue;
    const dimension = player.dimension;
    const loc = player.location;
    const base = { x: Math.floor(loc.x), y: Math.floor(loc.y), z: Math.floor(loc.z) };
    let qin = false;
    let yuchi = false;
    let zhong = false;

    for (let dx = -WARD_SCAN_XZ; dx <= WARD_SCAN_XZ && !zhong; dx++) {
      for (let dz = -WARD_SCAN_XZ; dz <= WARD_SCAN_XZ && !zhong; dz++) {
        for (let dy = -WARD_SCAN_DOWN; dy <= WARD_SCAN_UP; dy++) {
          const block = dimension.getBlock({ x: base.x + dx, y: base.y + dy, z: base.z + dz });
          if (!block) continue;
          const type = block.typeId;
          if (type === ZHONG) { zhong = true; break; }
          if (type === QIN) qin = true;
          else if (type === YUCHI) yuchi = true;
        }
      }
    }
    if (!zhong && !(qin && yuchi)) continue;

    for (const mob of dimension.getEntities({ location: loc, maxDistance: WARD_RADIUS, families: ["monster"] })) {
      if (!mob.isValid) continue;
      mob.addEffect("weakness", 80, { amplifier: 1 });
      mob.addEffect("slowness", 80, { amplifier: 1 });
    }
  }
}, WARD_INTERVAL);
