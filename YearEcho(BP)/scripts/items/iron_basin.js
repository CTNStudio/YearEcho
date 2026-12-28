import { GameMode, ItemStack, world } from "@minecraft/server";
import { grant } from "../lib/achievements/index.js";

// 铁盆与铁桶共用一套放置/推动/回收逻辑，各自对应不同物品
const PROPS = new Map([
  ["yearecho:flying_basin", "yearecho:iron_basin"],
  ["yearecho:flying_bucket", "yearecho:iron_bucket"],
]);

world.afterEvents.entityHitEntity.subscribe(({ damagingEntity, hitEntity }) => {
  if (!hitEntity.isValid) return;
  const itemId = PROPS.get(hitEntity.typeId);
  if (!itemId) return;
  if (damagingEntity.typeId !== "minecraft:player") return;

  if (damagingEntity.isSneaking) {
    const { dimension, location } = hitEntity;
    hitEntity.remove();
    if (damagingEntity.getGameMode() !== GameMode.Creative) {
      dimension.spawnItem(new ItemStack(itemId), location);
    }
    return;
  }

  const direction = damagingEntity.getViewDirection();
  hitEntity.applyImpulse({ x: direction.x * 0.55, y: Math.max(0.12, direction.y * 0.55), z: direction.z * 0.55 });
  grant(damagingEntity, "iron_basin");
});
