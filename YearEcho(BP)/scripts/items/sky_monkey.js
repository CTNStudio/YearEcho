import { world } from "@minecraft/server";
import { grant } from "../lib/achievements/index.js";

const SKY_MONKEY = "yearecho:thrown_sky_monkey";
const BURST_PARTICLE = "yearecho:firework_burst";
const LAUNCH_SOUND = "firework.launch";
const BURST_SOUND = "firework.blast";

// 对齐 Java SkyMonkeyItem / NianEvents.impact：投出时播发射音，命中后放一簇礼花并消失
world.afterEvents.entitySpawn.subscribe((event) => {
  const entity = event.entity;
  if (entity.typeId !== SKY_MONKEY || event.cause === "Loaded") return;
  entity.dimension.playSound(LAUNCH_SOUND, entity.location, { volume: 1, pitch: 1.4 });
});

world.afterEvents.itemUse.subscribe((event) => {
  if (event.itemStack.typeId !== "yearecho:sky_monkey") return;
  grant(event.source, "sky_monkey");
});

function popOnImpact(event) {
  // 命中后实体可能已被引擎回收，typeId 仍可读，所以不先判 isValid
  const projectile = event.projectile;
  if (!projectile || projectile.typeId !== SKY_MONKEY) return;

  const { x, y, z } = event.location;
  const dimension = event.dimension;
  dimension.playSound(BURST_SOUND, { x, y, z }, { volume: 1, pitch: 1.3 });
  dimension.spawnParticle(BURST_PARTICLE, { x, y, z });

  if (projectile.isValid) {
    projectile.remove();
  }
}

world.afterEvents.projectileHitBlock.subscribe(popOnImpact);
world.afterEvents.projectileHitEntity.subscribe(popOnImpact);
