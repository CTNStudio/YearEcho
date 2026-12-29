import { system } from "@minecraft/server";
import { burstAt } from "./burst.js";
import { solidBlockAt } from "./prop_placement.js";

// 引信倒计时 → 沿筒轴竖直加速升空 → 碰撞或飞满时限后绽放
export function startFirework(dimension, entity, config) {
  const {
    fuseTicks,
    maxFlightTicks,
    launchSpeed,
    acceleration,
    maxSpeed,
    mouthLength,
    fuseParticle,
    trailParticle,
    launchSound,
    onBurst,
  } = config;

  let fuse = fuseTicks;
  let flight = 0;
  let speed = launchSpeed;
  let position = { x: entity.location.x, y: entity.location.y, z: entity.location.z };

  const runId = system.runInterval(() => {
    if (!entity.isValid) {
      system.clearRun(runId);
      return;
    }

    if (fuse > 0) {
      fuse -= 1;
      dimension.spawnParticle(fuseParticle, { x: position.x, y: position.y + mouthLength, z: position.z });
      if (fuse === 0) dimension.playSound("firework.launch", position, launchSound);
      return;
    }

    speed = Math.min(speed + acceleration, maxSpeed);
    const next = { x: position.x, y: position.y + speed, z: position.z };
    flight += 1;
    if (flight >= maxFlightTicks) {
      system.clearRun(runId);
      onBurst(dimension, next);
      return;
    }
    if (solidBlockAt(dimension, next.x, next.y, next.z)) {
      system.clearRun(runId);
      onBurst(dimension, position);
      return;
    }
    entity.teleport(next, { keepVelocity: false });
    position = next;
    dimension.spawnParticle(trailParticle, next);
  }, 1);
  return runId;
}

// 礼花筒/窜天猴单发：竖直升空，撞方块或飞满时限后绽放
export function launchFireworkShot(dimension, origin, config) {
  const {
    maxFlightTicks = 36,
    launchSpeed = 0.72,
    acceleration = 0.035,
    maxSpeed = 1.25,
    trailParticle = "yearecho:firework_trail",
    burstParticle = "yearecho:firework_burst",
    launchSound = { volume: 1, pitch: 1 },
    radius = 3,
    maxDamage = 4,
    knockback = 0.32,
    minLift = 0.1,
    onBurst,
  } = config;

  dimension.playSound("firework.launch", origin, launchSound);

  let position = { x: origin.x, y: origin.y, z: origin.z };
  let speed = launchSpeed;
  let flight = 0;

  const runId = system.runInterval(() => {
    speed = Math.min(speed + acceleration, maxSpeed);
    const next = { x: position.x, y: position.y + speed, z: position.z };
    flight += 1;

    if (flight >= maxFlightTicks || solidBlockAt(dimension, next.x, next.y, next.z)) {
      system.clearRun(runId);
      const at = flight >= maxFlightTicks ? next : position;
      if (onBurst) onBurst(dimension, at);
      else burstShot(dimension, at, { burstParticle, radius, maxDamage, knockback, minLift });
      return;
    }
    dimension.spawnParticle(trailParticle, next);
    position = next;
  }, 1);
  return runId;
}

function burstShot(dimension, at, { burstParticle, radius, maxDamage, knockback, minLift }) {
  dimension.playSound("firework.large_blast", at, { volume: 4, pitch: 0.95 + Math.random() * 0.1 });
  dimension.playSound("firework.twinkle", at, { volume: 3, pitch: 1.1 });
  dimension.spawnParticle(burstParticle, at);
  burstAt(dimension, at, { radius, maxDamage, knockback, minLift });
}
