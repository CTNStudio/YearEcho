import { ItemStack, system, world } from "@minecraft/server";
import { registerEntityChainTarget } from "../blocks/chain.js";
import { burstAt } from "../lib/burst.js";
import { consumeIgniter, LIGHTER } from "../lib/lighter.js";
import { IGNITED, startFalling } from "../lib/prop_placement.js";
import { grant } from "../lib/achievements/index.js";

const FIRECRACKER_STRING = "yearecho:firecracker_string";
const BURST_PARTICLE = "yearecho:firecracker_string_burst";

// 对齐 Java FirecrackerChainEntity：24 响（6 层 × 4 颗），每 2 tick 一响，末响加重并叠 twinkle
// 坐标来自 Java firework_locators.json 的 firecracker_chain.burst（相对实体原点，单位格）
const POP_POINTS = [
  [0.0645, 0.1005, 0.0],
  [0.0, 0.1005, -0.0645],
  [-0.0645, 0.1005, 0.0],
  [0.0, 0.1005, 0.0489],
  [-0.0484, 0.3036, -0.0468],
  [0.0429, 0.3036, 0.0445],
  [0.0429, 0.3036, -0.0468],
  [-0.0373, 0.3036, 0.0334],
  [-0.0039, 0.413, -0.0684],
  [-0.0039, 0.413, 0.0606],
  [0.0606, 0.413, -0.0039],
  [-0.0528, 0.413, -0.0039],
  [0.0429, 0.6161, -0.0523],
  [-0.0484, 0.6161, 0.039],
  [0.0429, 0.6161, 0.039],
  [-0.0373, 0.6161, -0.0412],
  [-0.0039, 0.7255, -0.0684],
  [-0.0039, 0.7255, 0.0606],
  [0.0606, 0.7255, -0.0039],
  [-0.0528, 0.7255, -0.0039],
  [0.0429, 0.9286, -0.0523],
  [-0.0484, 0.9286, 0.039],
  [0.0429, 0.9286, 0.039],
  [-0.0373, 0.9286, -0.0412],
];
const POP_INTERVAL_TICKS = 2;

const IGNITERS = new Set([
  "minecraft:torch",
  "minecraft:soul_torch",
  "minecraft:flint_and_steel",
  "minecraft:fire_charge",
  LIGHTER,
]);

// 物品用 minecraft:entity_placer 原生生成实体，这里只补没有支撑时的下落
world.afterEvents.entitySpawn.subscribe((event) => {
  const entity = event.entity;
  if (entity.typeId !== FIRECRACKER_STRING || event.cause === "Loaded") return;
  startFalling(entity.dimension, entity);
});

world.afterEvents.playerInteractWithEntity.subscribe((event) => {
  const target = event.target;
  if (target.typeId !== FIRECRACKER_STRING) return;
  if (target.getDynamicProperty(IGNITED) === true) return;

  const held = event.beforeItemStack;
  if (held && IGNITERS.has(held.typeId)) {
    if (igniteEntity(target.dimension, target)) {
      consumeIgniter(event.player, held.typeId);
      grant(event.player, "first_spark");
      grant(event.player, "chain_24");
    }
    return;
  }
  if (!held && event.player.isSneaking) recover(target);
});

world.afterEvents.entityHitEntity.subscribe((event) => {
  const target = event.hitEntity;
  if (target.typeId !== FIRECRACKER_STRING || target.getDynamicProperty(IGNITED) === true) return;
  recover(target);
});

export function igniteEntity(dimension, entity) {
  if (!entity.isValid || entity.getDynamicProperty(IGNITED) === true) return false;
  entity.setDynamicProperty(IGNITED, true);
  dimension.playSound("fire.ignite", entity.location);
  burn(dimension, entity);
  return true;
}

function burn(dimension, entity) {
  const origin = { x: entity.location.x, y: entity.location.y, z: entity.location.z };
  let popped = 0;
  let runId;

  const pop = () => {
    if (!entity.isValid) {
      if (runId !== undefined) system.clearRun(runId);
      return;
    }
    const point = POP_POINTS[popped];
    const finale = popped === POP_POINTS.length - 1;
    const at = {
      x: origin.x + point[0] + (Math.random() - 0.5) * 0.08,
      y: origin.y + point[1],
      z: origin.z + point[2] + (Math.random() - 0.5) * 0.08,
    };
    popped += 1;

    // JE: FIREWORK_ROCKET_BLAST，末响更响并叠一声 TWINKLE
    dimension.playSound("firework.blast", at, {
      volume: finale ? 1.65 : 1.15,
      pitch: finale ? 1.05 : 1.35 + Math.random() * 0.35,
    });
    if (finale) dimension.playSound("firework.twinkle", at, { volume: 0.9, pitch: 1.35 });
    dimension.spawnParticle(BURST_PARTICLE, at);

    // 挂鞭每响走微响档：半径 2.5、伤害上限 0.5、击退 0.14、最低抬升 0.04
    burstAt(dimension, at, { radius: 2.5, maxDamage: 0.5, knockback: 0.14, minLift: 0.04 });

    if (finale) {
      entity.remove();
      system.clearRun(runId);
    }
  };

  pop();
  runId = system.runInterval(pop, POP_INTERVAL_TICKS);
}

function recover(entity) {
  const dimension = entity.dimension;
  const at = { x: entity.location.x, y: entity.location.y, z: entity.location.z };
  entity.remove();
  dimension.spawnItem(new ItemStack(FIRECRACKER_STRING), at);
}

registerEntityChainTarget(FIRECRACKER_STRING, {
  ignite: (dimension, entity) => igniteEntity(dimension, entity),
  detonate: (dimension, entity) => igniteEntity(dimension, entity),
});
