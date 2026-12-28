import { ItemStack, system, world } from "@minecraft/server";
import { registerEntityChainTarget } from "../blocks/chain.js";
import { burstAt } from "../lib/burst.js";
import { consumeIgniter, LIGHTER } from "../lib/lighter.js";
import { IGNITED, solidBlockAt, startFalling } from "../lib/prop_placement.js";
import { grant } from "../lib/achievements/index.js";

const LONG_TUBE = "yearecho:firework_tube_long";
const FUSE_PARTICLE = "yearecho:sparkler_star";
const TRAIL_PARTICLE = "yearecho:firework_trail";
const BURST_PARTICLE = "yearecho:firework_burst";

// 模型 4x18x4，引信口与发射点都在 y=18/16
const MOUTH_HEIGHT = 18 / 16;
// 对齐 Java LongFireworkTubeItem / FireworkTubeEntity：引信 16 tick，6 发，间隔 20 tick
const FUSE_TICKS = 16;
const SHOT_COUNT = 6;
const SHOT_INTERVAL = 20;

// 每发都是标准礼花弹，升空参数沿用普通烟花筒
const LAUNCH_SPEED = 0.72;
const ACCELERATION = 0.035;
const MAX_SPEED = 1.25;
const MAX_FLIGHT_TICKS = 36;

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
  if (entity.typeId !== LONG_TUBE || event.cause === "Loaded") return;
  startFalling(entity.dimension, entity);
});

world.afterEvents.playerInteractWithEntity.subscribe((event) => {
  const target = event.target;
  if (target.typeId !== LONG_TUBE) return;
  if (target.getDynamicProperty(IGNITED) === true) return;

  const held = event.beforeItemStack;
  if (held && IGNITERS.has(held.typeId)) {
    if (igniteEntity(target.dimension, target)) {
      consumeIgniter(event.player, held.typeId);
      grant(event.player, "first_spark");
      grant(event.player, "long_tube");
    }
    return;
  }
  if (!held && event.player.isSneaking) recover(target);
});

world.afterEvents.entityHitEntity.subscribe((event) => {
  const target = event.hitEntity;
  if (target.typeId !== LONG_TUBE || target.getDynamicProperty(IGNITED) === true) return;
  recover(target);
});

export function igniteEntity(dimension, entity, fuseTicks = FUSE_TICKS) {
  if (!entity.isValid || entity.getDynamicProperty(IGNITED) === true) return false;
  entity.setDynamicProperty(IGNITED, true);
  dimension.playSound("fire.ignite", entity.location);
  fireSalvo(dimension, entity, fuseTicks);
  return true;
}

function fireSalvo(dimension, entity, fuseTicks) {
  let fuse = fuseTicks;
  let fired = 0;
  let wait = 0;

  const runId = system.runInterval(() => {
    if (!entity.isValid) {
      system.clearRun(runId);
      return;
    }
    const location = entity.location;
    const mouth = { x: location.x, y: location.y + MOUTH_HEIGHT, z: location.z };

    if (fuse > 0) {
      dimension.spawnParticle(FUSE_PARTICLE, mouth);
      fuse -= 1;
      if (fuse > 0) return;
    }
    if (wait > 0) {
      wait -= 1;
      return;
    }
    if (fired >= SHOT_COUNT) {
      system.clearRun(runId);
      if (entity.isValid) entity.remove();
      return;
    }

    fireShot(dimension, mouth);
    fired += 1;
    if (fired >= SHOT_COUNT) {
      system.clearRun(runId);
      if (entity.isValid) entity.remove();
      return;
    }
    wait = SHOT_INTERVAL - 1;
  }, 1);
}

// 单发升空：脚本推动火星轨迹，到顶点或撞到方块后绽放
function fireShot(dimension, origin) {
  dimension.playSound("firework.launch", origin, { volume: 1, pitch: 1 });

  let position = { x: origin.x, y: origin.y, z: origin.z };
  let speed = LAUNCH_SPEED;
  let flight = 0;

  const runId = system.runInterval(() => {
    speed = Math.min(speed + ACCELERATION, MAX_SPEED);
    const next = { x: position.x, y: position.y + speed, z: position.z };
    flight += 1;

    if (flight >= MAX_FLIGHT_TICKS) {
      system.clearRun(runId);
      burst(dimension, next);
      return;
    }
    if (solidBlockAt(dimension, next.x, next.y, next.z)) {
      system.clearRun(runId);
      burst(dimension, position);
      return;
    }
    dimension.spawnParticle(TRAIL_PARTICLE, next);
    position = next;
  }, 1);
}

function burst(dimension, at) {
  // 与普通烟花筒一致：FIREWORK_ROCKET_LARGE_BLAST + TWINKLE，重响档 4.0 伤害
  dimension.playSound("firework.large_blast", at, { volume: 4, pitch: 0.95 + Math.random() * 0.1 });
  dimension.playSound("firework.twinkle", at, { volume: 3, pitch: 1.1 });
  dimension.spawnParticle(BURST_PARTICLE, at);
  burstAt(dimension, at, { radius: 3, maxDamage: 4, knockback: 0.32, minLift: 0.10 });
}

function recover(entity) {
  const dimension = entity.dimension;
  const at = { x: entity.location.x, y: entity.location.y, z: entity.location.z };
  entity.remove();
  dimension.spawnItem(new ItemStack(LONG_TUBE), at);
}

registerEntityChainTarget(LONG_TUBE, {
  ignite: (dimension, entity) => igniteEntity(dimension, entity),
  // 连锁直爆：引信压到 1 tick，立刻开始连发
  detonate: (dimension, entity) => igniteEntity(dimension, entity, 1),
});
