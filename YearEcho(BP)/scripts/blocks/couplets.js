import { GameMode, ItemStack, LocationInUnloadedChunkError, LocationOutOfWorldBoundariesError, system, world } from "@minecraft/server";
import { coupletLayout } from "./couplet_types.js";
import { isWallDecor } from "./decor_guard.js";

const FACE = "minecraft:block_face";
const PART = "yearecho:couplet_part";

// 面是从墙指向玩家的方向；正对墙面时的右手边与该方向垂直。
const WALLS = {
  north: { normal: [0, 0, -1], right: [-1, 0, 0] },
  south: { normal: [0, 0, 1], right: [1, 0, 0] },
  east: { normal: [1, 0, 0], right: [0, 0, -1] },
  west: { normal: [-1, 0, 0], right: [0, 0, 1] },
};
const DOWN = [0, -1, 0];

function adjacent(block, [dx, dy, dz], sign = 1) {
  const { x, y, z } = block.location;
  try {
    // undefined 表示暂未加载，不应因为跨区块而误拆。
    return block.dimension.getBlock({ x: x + sign * dx, y: y + sign * dy, z: z + sign * dz });
  } catch (error) {
    if (error instanceof LocationInUnloadedChunkError) return undefined;
    if (error instanceof LocationOutOfWorldBoundariesError) return null;
    throw error;
  }
}

function supportStatus(block, wall) {
  if (!wall) return false;
  const support = adjacent(block, wall.normal, -1);
  return support === undefined ? undefined : !!support && !support.isAir && !support.isLiquid && !isWallDecor(support.typeId);
}

function otherHalf(block, layout, wall, sign = 1) {
  return adjacent(block, layout === "vertical" ? DOWN : wall.right, sign);
}

function matches(block, type, face, part) {
  return block?.typeId === type && block.permutation.getState(FACE) === face && block.permutation.getState(PART) === part;
}

function drop(block, type) {
  const { x, y, z } = block.location;
  block.dimension.spawnItem(new ItemStack(type), { x: x + 0.5, y: y + 0.5, z: z + 0.5 });
}

function dropOnBreak(block, type) {
  if (world.gameRules.doTileDrops) drop(block, type);
}

system.beforeEvents.startup.subscribe(({ blockComponentRegistry }) => {
  blockComponentRegistry.registerCustomComponent("yearecho:couplet", {
    beforeOnPlayerPlace(event) {
      const layout = coupletLayout(event.permutationToPlace.type.id);
      const face = event.face.toLowerCase();
      const wall = WALLS[face];
      if (supportStatus(event.block, wall) !== true) {
        event.cancel = true;
        return;
      }
      if (layout === "single") {
        event.permutationToPlace = event.permutationToPlace.withState(FACE, face);
        return;
      }
      const extension = otherHalf(event.block, layout, wall);
      if (!extension?.isAir || supportStatus(extension, wall) !== true) {
        event.cancel = true;
        return;
      }
      event.permutationToPlace = event.permutationToPlace.withState(FACE, face).withState(PART, "anchor");
    },
    onTick({ block }) {
      const { typeId: type, permutation } = block;
      const layout = coupletLayout(type);
      const part = permutation.getState(PART);
      const face = permutation.getState(FACE);
      const wall = WALLS[face];
      if (part === "extension") {
        if (!wall) {
          block.setType("minecraft:air");
          return;
        }
        const anchor = otherHalf(block, layout, wall, -1);
        // 延伸段不负责掉落，避免两格同时失去支撑时重复掉落。
        if (anchor !== undefined && !matches(anchor, type, face, "anchor")) block.setType("minecraft:air");
        return;
      }

      const anchorSupport = supportStatus(block, wall);
      if (part !== "anchor" || !wall) {
        if (anchorSupport === false) {
          block.setType("minecraft:air");
          dropOnBreak(block, type);
        }
        return;
      }

      const extension = otherHalf(block, layout, wall);
      if (anchorSupport === undefined || extension === undefined) return;
      const paired = matches(extension, type, face, "extension");
      const extensionSupport = paired ? supportStatus(extension, wall) : false;
      if (extensionSupport === undefined || (anchorSupport && extensionSupport)) return;
      if (paired) extension.setType("minecraft:air");
      block.setType("minecraft:air");
      dropOnBreak(block, type);
    },
  });
});

world.afterEvents.playerPlaceBlock.subscribe(({ block, player }) => {
  const type = block.typeId;
  const layout = coupletLayout(type);
  if (!layout || layout === "single") return;
  const permutation = block.permutation;
  if (permutation.getState(PART) !== "anchor") return;
  const wall = WALLS[permutation.getState(FACE)];
  const extension = wall && otherHalf(block, layout, wall);
  // 提交前再检查一次，不覆盖抢先放下的方块；回退时返还已消耗的物品。
  if (!extension?.isAir || supportStatus(block, wall) !== true || supportStatus(extension, wall) !== true) {
    block.setType("minecraft:air");
    if (player.getGameMode() !== GameMode.Creative) drop(block, type);
    return;
  }
  extension.setPermutation(permutation.withState(PART, "extension"));
});

world.afterEvents.playerBreakBlock.subscribe(({ block, brokenBlockPermutation: permutation, player }) => {
  const type = permutation.type.id;
  const layout = coupletLayout(type);
  if (!layout || layout === "single") return;
  const part = permutation.getState(PART);
  const face = permutation.getState(FACE);
  const wall = WALLS[face];
  if (!wall || (part !== "anchor" && part !== "extension")) return;
  const isAnchor = part === "anchor";
  const partner = otherHalf(block, layout, wall, isAnchor ? 1 : -1);
  if (!matches(partner, type, face, isAnchor ? "extension" : "anchor")) return;
  partner.setType("minecraft:air");
  // 原生战利品只绑定主段；打掉延伸段时改由这里补发一次。
  if (!isAnchor && player.getGameMode() !== GameMode.Creative) dropOnBreak(block, type);
});
