import { system, world } from "@minecraft/server";
import { registerChainTarget } from "./chain.js";
import { consumeIgniter, LIGHTER } from "../lib/lighter.js";
import { launchFireworkShot } from "../lib/firework.js";
import { grant } from "../lib/achievements/index.js";

function getBlockSafe(dimension, location) {
  try {
    return dimension.getBlock(location);
  } catch {
    return undefined;
  }
}

const SKY_MONKEY = "yearecho:sky_monkey";
const FUSE_PARTICLE = "yearecho:sparkler_star";
const BURST_PARTICLE = "yearecho:sky_monkey_burst";

// 点燃蓄力 0.5 秒（10 tick）后按烟花发射，标准烟花爆炸，粒子空间半径为普通礼花 1/3
const CHARGE_TICKS = 10;
const LAUNCH_HEIGHT = 13 / 16;

const IGNITERS = new Set([
  "minecraft:torch",
  "minecraft:soul_torch",
  "minecraft:flint_and_steel",
  "minecraft:fire_charge",
  LIGHTER,
]);

world.beforeEvents.playerInteractWithBlock.subscribe((event) => {
  if (event.block.typeId !== SKY_MONKEY) return;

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
    grant(player, "sky_monkey");
  });
});

export function igniteAt(dimension, location) {
  const block = getBlockSafe(dimension, location);
  if (!block || block.typeId !== SKY_MONKEY) return false;

  const origin = { x: location.x + 0.5, y: location.y, z: location.z + 0.5 };
  block.setType("minecraft:air");
  dimension.playSound("fire.ignite", origin);

  let charge = CHARGE_TICKS;
  const runId = system.runInterval(() => {
    if (charge > 0) {
      dimension.spawnParticle(FUSE_PARTICLE, { x: origin.x, y: origin.y + LAUNCH_HEIGHT, z: origin.z });
      charge -= 1;
      return;
    }
    system.clearRun(runId);
    launchFireworkShot(dimension, { x: origin.x, y: origin.y + LAUNCH_HEIGHT, z: origin.z }, {
      burstParticle: BURST_PARTICLE,
      maxDamage: 4,
      launchSound: { volume: 1, pitch: 1.4 },
    });
  }, 1);
  return true;
}

registerChainTarget(SKY_MONKEY, {
  ignite: (dimension, location) => igniteAt(dimension, location),
  detonate: (dimension, location) => igniteAt(dimension, location),
});
