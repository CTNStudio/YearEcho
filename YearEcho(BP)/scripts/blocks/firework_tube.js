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

const FUSE_PARTICLE = "yearecho:sparkler_star";

const IGNITERS = new Set([
  "minecraft:torch",
  "minecraft:soul_torch",
  "minecraft:flint_and_steel",
  "minecraft:fire_charge",
  LIGHTER,
]);

// 发射口在筒口平面上按圆周排布；礼花 5 口、大礼花 9 口、长筒礼花单口
function ring(count, radius, y) {
  const points = [];
  for (let i = 0; i < count; i++) {
    const angle = (Math.PI * 2 * i) / count;
    points.push([Math.cos(angle) * radius, y, Math.sin(angle) * radius]);
  }
  return points;
}

const TUBES = new Map([
  ["yearecho:festival_firework", {
    shots: 4,
    fuse: 16,
    interval: 5,
    mouthY: 9 / 16,
    points: ring(5, 0.13, 9 / 16),
    damage: 4,
    volume: 3,
    pitch: 1,
    achievement: "first_spark",
  }],
  ["yearecho:big_firework", {
    shots: 8,
    fuse: 16,
    interval: 5,
    mouthY: 15 / 16,
    points: ring(9, 0.26, 15 / 16),
    damage: 5,
    volume: 3.5,
    pitch: 0.85,
    achievement: "big_firework",
  }],
  ["yearecho:firework_tube_long", {
    shots: 6,
    fuse: 16,
    interval: 5,
    mouthY: 18 / 16,
    points: [[0, 18 / 16, 0]],
    damage: 4,
    volume: 1,
    pitch: 1,
    achievement: "long_tube",
  }],
]);

function shuffledIndices(length) {
  const indices = [];
  for (let i = 0; i < length; i++) indices.push(i);
  for (let i = length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [indices[i], indices[j]] = [indices[j], indices[i]];
  }
  return indices;
}

world.beforeEvents.playerInteractWithBlock.subscribe((event) => {
  const typeId = event.block.typeId;
  const spec = TUBES.get(typeId);
  if (!spec) return;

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
    grant(player, spec.achievement);
  });
});

export function igniteAt(dimension, location) {
  const block = getBlockSafe(dimension, location);
  if (!block) return false;
  const spec = TUBES.get(block.typeId);
  if (!spec) return false;
  if (block.permutation.getState("yearecho:lit") === true) return false;
  if (block.permutation.getState("yearecho:empty") === true) return false;

  const typeId = block.typeId;
  block.setPermutation(block.permutation.withState("yearecho:lit", true));
  dimension.playSound("fire.ignite", { x: location.x + 0.5, y: location.y + 0.5, z: location.z + 0.5 });
  startSalvo(dimension, location, typeId, spec);
  return true;
}

function startSalvo(dimension, location, typeId, spec) {
  const order = shuffledIndices(spec.points.length);
  let fuse = spec.fuse;
  let fired = 0;
  let wait = 0;

  const finish = () => {
    const block = getBlockSafe(dimension, location);
    if (block && block.typeId === typeId) {
      block.setPermutation(block.permutation.withState("yearecho:lit", false).withState("yearecho:empty", true));
    }
  };

  const runId = system.runInterval(() => {
    const block = getBlockSafe(dimension, location);
    if (!block || block.typeId !== typeId) {
      system.clearRun(runId);
      return;
    }

    if (fuse > 0) {
      dimension.spawnParticle(FUSE_PARTICLE, {
        x: location.x + 0.5,
        y: location.y + spec.mouthY,
        z: location.z + 0.5,
      });
      fuse -= 1;
      if (fuse > 0) return;
      wait = 0;
    }

    if (wait > 0) {
      wait -= 1;
      return;
    }
    if (fired >= spec.shots) {
      system.clearRun(runId);
      finish();
      return;
    }

    const point = spec.points[order[fired % order.length]];
    launchFireworkShot(dimension, {
      x: location.x + 0.5 + point[0],
      y: location.y + point[1],
      z: location.z + 0.5 + point[2],
    }, {
      maxDamage: spec.damage,
      launchSound: { volume: spec.volume, pitch: spec.pitch },
    });
    fired += 1;
    if (fired >= spec.shots) {
      system.clearRun(runId);
      finish();
      return;
    }
    wait = spec.interval - 1;
  }, 1);
}

for (const typeId of TUBES.keys()) {
  registerChainTarget(typeId, {
    ignite: (dimension, location) => igniteAt(dimension, location),
    detonate: (dimension, location) => igniteAt(dimension, location),
  });
}
