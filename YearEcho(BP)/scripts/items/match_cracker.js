import { GameMode, ItemStack, system, world } from "@minecraft/server";
import { registerEntityChainTarget } from "../blocks/chain.js";
import { burstAt } from "../lib/burst.js";
import { consumeIgniter, LIGHTER } from "../lib/lighter.js";
import { IGNITED } from "../lib/prop_placement.js";
import { grant } from "../lib/achievements/index.js";

const MATCH_CRACKER = "yearecho:match_cracker";
const FUSE_PARTICLE = "yearecho:sparkler_star";
const BURST_PARTICLE = "yearecho:match_cracker_burst";
const POP_SOUND = "firework.blast";

// 对齐 Java 分支：擦炮引信 1 秒（20 tick），轻响档 1.0 伤害 / 2.5 格半径 / 0.28 击退 / 0.08 抬升
const FUSE_TICKS = 20;
const FUSE_HEIGHT = 0.32;
const BURST_RADIUS = 2.5;
const BURST_DAMAGE = 1.0;
const BURST_KNOCKBACK = 0.28;
const BURST_MIN_LIFT = 0.08;
const POP_SOUND_VOLUME = 0.85;
const POP_SOUND_PITCH = 2.1;

// 抛出时沿视线的初速，近似 Java 蓄力投掷
const THROW_FORWARD = 0.55;
const THROW_LIFT = 0.18;

const IGNITERS = new Set([
  "minecraft:torch",
  "minecraft:soul_torch",
  "minecraft:flint_and_steel",
  "minecraft:fire_charge",
  LIGHTER,
]);

// 实体本身带 minecraft:physics，放置后由引擎负责下落，不需要脚本补重力

world.afterEvents.playerInteractWithEntity.subscribe((event) => {
  const target = event.target;
  if (target.typeId !== MATCH_CRACKER) return;
  if (target.getDynamicProperty(IGNITED) === true) return;

  const held = event.beforeItemStack;
  if (held && IGNITERS.has(held.typeId)) {
    if (igniteEntity(target.dimension, target)) {
      consumeIgniter(event.player, held.typeId);
      grant(event.player, "first_spark");
      grant(event.player, "match_cracker");
    }
    return;
  }
  if (held) return;

  // 擦炮不用点火物：空手右键直接擦燃；潜行空手回收
  if (event.player.isSneaking) {
    recover(target);
    return;
  }
  if (igniteEntity(target.dimension, target)) {
    grant(event.player, "first_spark");
    grant(event.player, "match_cracker");
  }
});

world.afterEvents.entityHitEntity.subscribe((event) => {
  const target = event.hitEntity;
  if (target.typeId !== MATCH_CRACKER || target.getDynamicProperty(IGNITED) === true) return;
  recover(target);
});

// 对空右键：擦燃一枚并沿视线丢出（Java 是在手里擦燃后再蓄力投掷）
world.afterEvents.itemUse.subscribe((event) => {
  if (event.itemStack.typeId !== MATCH_CRACKER) return;
  const player = event.source;
  // 对着方块右键时交给 entity_placer 放置，不重复抛出
  let hit;
  try {
    hit = player.getBlockFromViewDirection({ maxDistance: 6 });
  } catch {
    return;
  }
  if (hit) return;
  throwLit(player);
});

function throwLit(player) {
  const inventory = player.getComponent("minecraft:inventory")?.container;
  if (!inventory) return;
  const slot = inventory.getSlot(player.selectedSlotIndex);
  const item = slot?.getItem();
  if (item?.typeId !== MATCH_CRACKER) return;

  if (player.getGameMode() !== GameMode.Creative) {
    if (item.amount > 1) {
      item.amount -= 1;
      slot.setItem(item);
    } else {
      slot.setItem(undefined);
    }
  }

  const eye = player.getHeadLocation();
  const dir = player.getViewDirection();
  const position = {
    x: eye.x + dir.x * 0.4,
    y: eye.y - 0.2 + dir.y * 0.4,
    z: eye.z + dir.z * 0.4,
  };
  const entity = player.dimension.spawnEntity(MATCH_CRACKER, position);
  entity.applyImpulse({ x: dir.x * THROW_FORWARD, y: dir.y * THROW_FORWARD + THROW_LIFT, z: dir.z * THROW_FORWARD });
  igniteEntity(player.dimension, entity);
  grant(player, "first_spark");
  grant(player, "match_cracker");
}

export function igniteEntity(dimension, entity) {
  if (!entity.isValid || entity.getDynamicProperty(IGNITED) === true) return false;
  entity.setDynamicProperty(IGNITED, true);
  dimension.playSound("fire.ignite", entity.location);
  burn(dimension, entity);
  return true;
}

function burn(dimension, entity) {
  let remaining = FUSE_TICKS;
  const runId = system.runInterval(() => {
    if (!entity.isValid) {
      system.clearRun(runId);
      return;
    }
    const at = entity.location;
    if (remaining > 0) {
      dimension.spawnParticle(FUSE_PARTICLE, { x: at.x, y: at.y + FUSE_HEIGHT, z: at.z });
      remaining -= 1;
      return;
    }
    system.clearRun(runId);
    burst(dimension, entity, at);
  }, 1);
}

function burst(dimension, entity, location) {
  const at = { x: location.x, y: location.y + 0.2, z: location.z };
  if (entity?.isValid) entity.remove();

  // JE: FIRECRACKER_SNAP，与摔炮共用同一音效
  dimension.playSound(POP_SOUND, at, { volume: POP_SOUND_VOLUME, pitch: POP_SOUND_PITCH });
  dimension.spawnParticle(BURST_PARTICLE, at);
  // 轻响档：伤害上限 1.0、半径 2.5 格、击退 0.28、最低抬升 0.08
  burstAt(dimension, at, {
    radius: BURST_RADIUS,
    maxDamage: BURST_DAMAGE,
    knockback: BURST_KNOCKBACK,
    minLift: BURST_MIN_LIFT,
  });
}

function recover(entity) {
  const dimension = entity.dimension;
  const at = { x: entity.location.x, y: entity.location.y, z: entity.location.z };
  entity.remove();
  dimension.spawnItem(new ItemStack(MATCH_CRACKER), at);
}

registerEntityChainTarget(MATCH_CRACKER, {
  ignite: (dimension, entity) => igniteEntity(dimension, entity),
  detonate: (dimension, entity) => {
    if (!entity.isValid) return;
    burst(dimension, entity, { x: entity.location.x, y: entity.location.y, z: entity.location.z });
  },
});
