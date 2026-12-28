import { GameMode, ItemStack, system, world } from "@minecraft/server";
import { registerEntityChainTarget } from "../blocks/chain.js";
import { burstAt } from "../lib/burst.js";
import { consumeIgniter, LIGHTER } from "../lib/lighter.js";
import { IGNITED } from "../lib/prop_placement.js";
import { grant } from "../lib/achievements/index.js";

const FIRECRACKER_LARGE = "yearecho:firecracker_large";
const FUSE_PARTICLE = "yearecho:sparkler_star";
const BURST_PARTICLE = "yearecho:firecracker_burst";
const POP_SOUND = "firework.large_blast";

// 对齐 Java ThrownFirecracker / FirecrackerExplosion.burstLargeCracker：
// 普通引信 5 秒（100 tick），重响档 6.0 伤害 / 半径 3 / 击退 0.32 / 抬升 0.10
const FUSE_TICKS = 100;
const FUSE_HEIGHT = 0.6;
const BURST_RADIUS = 3.0;
const BURST_DAMAGE = 6.0;
const BURST_KNOCKBACK = 0.32;
const BURST_MIN_LIFT = 0.10;

const THROW_FORWARD = 0.55;
const THROW_LIFT = 0.18;

const IGNITERS = new Set([
  "minecraft:torch",
  "minecraft:soul_torch",
  "minecraft:flint_and_steel",
  "minecraft:fire_charge",
  LIGHTER,
]);

world.afterEvents.playerInteractWithEntity.subscribe((event) => {
  const target = event.target;
  if (target.typeId !== FIRECRACKER_LARGE) return;
  if (target.getDynamicProperty(IGNITED) === true) return;

  const held = event.beforeItemStack;
  if (held && IGNITERS.has(held.typeId)) {
    if (igniteEntity(target.dimension, target)) {
      consumeIgniter(event.player, held.typeId);
      grant(event.player, "first_spark");
      grant(event.player, "large_cracker");
    }
    return;
  }
  if (!held && event.player.isSneaking) recover(target);
});

world.afterEvents.entityHitEntity.subscribe((event) => {
  const target = event.hitEntity;
  if (target.typeId !== FIRECRACKER_LARGE || target.getDynamicProperty(IGNITED) === true) return;
  recover(target);
});

// 对空右键：点燃并沿视线丢出（Java 是点燃后蓄力投掷）
world.afterEvents.itemUse.subscribe((event) => {
  if (event.itemStack.typeId !== FIRECRACKER_LARGE) return;
  const player = event.source;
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
  if (item?.typeId !== FIRECRACKER_LARGE) return;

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
  const entity = player.dimension.spawnEntity(FIRECRACKER_LARGE, position);
  entity.applyImpulse({ x: dir.x * THROW_FORWARD, y: dir.y * THROW_FORWARD + THROW_LIFT, z: dir.z * THROW_FORWARD });
  igniteEntity(player.dimension, entity);
  grant(player, "first_spark");
  grant(player, "large_cracker");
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
  const at = { x: location.x, y: location.y + 0.3, z: location.z };
  if (entity?.isValid) entity.remove();

  dimension.playSound(POP_SOUND, at, { volume: 1.5, pitch: 1.0 });
  dimension.spawnParticle(BURST_PARTICLE, at);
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
  dimension.spawnItem(new ItemStack(FIRECRACKER_LARGE), at);
}

registerEntityChainTarget(FIRECRACKER_LARGE, {
  ignite: (dimension, entity) => igniteEntity(dimension, entity),
  detonate: (dimension, entity) => {
    if (!entity.isValid) return;
    burst(dimension, entity, { x: entity.location.x, y: entity.location.y, z: entity.location.z });
  },
});
