import { system, world } from "@minecraft/server";
import { registerChainTarget } from "./chain.js";
import { burstAt } from "../lib/burst.js";
import { consumeIgniter, LIGHTER } from "../lib/lighter.js";
import { grant } from "../lib/achievements/index.js";

function getBlockSafe(dimension, location) {
  try {
    return dimension.getBlock(location);
  } catch {
    return undefined;
  }
}

const FIRECRACKER_STRING = "yearecho:firecracker_string";
const BURST_PARTICLE = "yearecho:firecracker_string_burst";

// 24 响（6 层 × 4 颗），每 2 tick 一响，2.4 秒放完；每响只轻推附近活体，无伤害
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

world.beforeEvents.playerInteractWithBlock.subscribe((event) => {
  if (event.block.typeId !== FIRECRACKER_STRING) return;

  const held = event.itemStack;
  if (!held || !IGNITERS.has(held.typeId)) return;

  event.cancel = true;
  const player = event.player;
  const dimension = event.block.dimension;
  const { x, y, z } = event.block.location;
  system.run(() => {
    if (!igniteAt(dimension, { x, y, z })) return;
    consumeIgniter(player, held.typeId);
    grant(player, "first_spark");
    grant(player, "chain_24");
  });
});

export function igniteAt(dimension, location) {
  const block = getBlockSafe(dimension, location);
  if (!block || block.typeId !== FIRECRACKER_STRING) return false;
  if (block.permutation.getState("yearecho:lit") === true) return false;

  block.setPermutation(block.permutation.withState("yearecho:lit", true));
  dimension.playSound("fire.ignite", { x: location.x + 0.5, y: location.y + 0.5, z: location.z + 0.5 });
  burn(dimension, location);
  return true;
}

function burn(dimension, location) {
  const origin = { x: location.x, y: location.y, z: location.z };
  let popped = 0;

  const runId = system.runInterval(() => {
    const block = getBlockSafe(dimension, location);
    if (!block || block.typeId !== FIRECRACKER_STRING) {
      system.clearRun(runId);
      return;
    }

    const point = POP_POINTS[popped];
    const finale = popped === POP_POINTS.length - 1;
    const at = {
      x: origin.x + point[0],
      y: origin.y + point[1],
      z: origin.z + point[2],
    };
    popped += 1;

    dimension.playSound("firework.blast", at, {
      volume: finale ? 1.65 : 1.15,
      pitch: finale ? 1.05 : 1.35 + Math.random() * 0.35,
    });
    if (finale) dimension.playSound("firework.twinkle", at, { volume: 0.9, pitch: 1.35 });
    dimension.spawnParticle(BURST_PARTICLE, at);

    // 挂鞭无伤害，只对附近活体施加轻微击退
    burstAt(dimension, at, { radius: 2.5, maxDamage: 0, knockback: 0.14, minLift: 0.04 });

    if (finale) {
      const last = getBlockSafe(dimension, location);
      if (last && last.typeId === FIRECRACKER_STRING) last.setType("minecraft:air");
      system.clearRun(runId);
    }
  }, POP_INTERVAL_TICKS);
}

registerChainTarget(FIRECRACKER_STRING, {
  ignite: (dimension, location) => igniteAt(dimension, location),
  detonate: (dimension, location) => igniteAt(dimension, location),
});
