import { ItemStack, system, world } from "@minecraft/server";
import { grant } from "../lib/achievements/index.js";

const HALF = "yearecho:half";
const PRINT_TYPES = new Set([
  "yearecho:qin_qiong_print",
  "yearecho:yuchi_gong_print",
  "yearecho:zhong_kui_print",
]);
const QIN = "yearecho:qin_qiong_print";
const YUCHI = "yearecho:yuchi_gong_print";
const ZHONG = "yearecho:zhong_kui_print";

// 对齐 Java DoorPrintBlock：下半段放下时自动补上半段，拆掉任一半同时清掉另一半
world.afterEvents.playerPlaceBlock.subscribe((event) => {
  const block = event.block;
  const type = block.typeId;
  if (!PRINT_TYPES.has(type)) return;
  if (block.permutation.getState(HALF) !== "lower") return;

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
  if (!PRINT_TYPES.has(type)) return;
  const half = perm.getState(HALF);
  const { x, y, z } = event.block.location;
  const partner = event.block.dimension.getBlock({ x, y: half === "lower" ? y + 1 : y - 1, z });
  if (partner && partner.typeId === type) partner.setType("minecraft:air");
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
