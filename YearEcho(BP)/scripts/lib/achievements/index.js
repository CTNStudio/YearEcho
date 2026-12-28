import { world } from "@minecraft/server";

const TOAST_PREFIX = "bob.toast;";
const TAG_PREFIX = "yearecho:ach_";

// 成就列表：sound 为 null/省略时静默，只有重点成就才播 ui.achievement.challenge_complete
const DEFINITIONS = [
  { id: "first_spark", title: "yearecho.ach.first_spark.title", subtitle: "yearecho.ach.first_spark.desc", icon: "textures/items/lighter", sound: "random.orb" },
  { id: "match_cracker", title: "yearecho.ach.match_cracker.title", subtitle: "yearecho.ach.match_cracker.desc", icon: "textures/items/match_cracker", sound: "random.orb" },
  { id: "chain_24", title: "yearecho.ach.chain_24.title", subtitle: "yearecho.ach.chain_24.desc", icon: "textures/items/firecracker_string", sound: "random.levelup" },
  { id: "large_cracker", title: "yearecho.ach.large_cracker.title", subtitle: "yearecho.ach.large_cracker.desc", icon: "textures/items/firecracker_large", sound: "random.levelup" },
  { id: "long_tube", title: "yearecho.ach.long_tube.title", subtitle: "yearecho.ach.long_tube.desc", icon: "textures/items/firework_tube_long", sound: "random.levelup" },
  { id: "sky_monkey", title: "yearecho.ach.sky_monkey.title", subtitle: "yearecho.ach.sky_monkey.desc", icon: "textures/items/sky_monkey", sound: "random.orb" },
  { id: "big_firework", title: "yearecho.ach.big_firework.title", subtitle: "yearecho.ach.big_firework.desc", icon: "textures/items/big_firework", sound: "ui.achievement.challenge_complete" },
  { id: "decorate", title: "yearecho.ach.decorate.title", subtitle: "yearecho.ach.decorate.desc", icon: "textures/items/fu", sound: "random.levelup" },
  { id: "door_god", title: "yearecho.ach.door_god.title", subtitle: "yearecho.ach.door_god.desc", icon: "textures/items/qin_qiong_print", sound: "random.levelup" },
  { id: "feast", title: "yearecho.ach.feast.title", subtitle: "yearecho.ach.feast.desc", icon: "textures/items/poon_choi", sound: "random.levelup" },
  { id: "dumpling_coin", title: "yearecho.ach.dumpling_coin.title", subtitle: "yearecho.ach.dumpling_coin.desc", icon: "textures/items/copper_coin", sound: "random.orb" },
  { id: "red_envelope", title: "yearecho.ach.red_envelope.title", subtitle: "yearecho.ach.red_envelope.desc", icon: "textures/items/red_envelope", sound: "random.orb" },
  { id: "iron_basin", title: "yearecho.ach.iron_basin.title", subtitle: "yearecho.ach.iron_basin.desc", icon: "textures/items/iron_basin", sound: "random.orb" },
  { id: "festival_complete", title: "yearecho.ach.festival_complete.title", subtitle: "yearecho.ach.festival_complete.desc", icon: "textures/items/festival_guide", sound: "ui.achievement.challenge_complete" },
];

export class AchievementRegistry {
  constructor() {
    this.entries = new Map();
    this.started = false;
  }

  register(definition) {
    if (!definition || typeof definition.id !== "string" || !definition.id) return this;
    this.entries.set(definition.id, {
      id: definition.id,
      title: definition.title ?? definition.id,
      subtitle: definition.subtitle ?? "",
      icon: definition.icon,
      sound: definition.sound ?? null,
    });
    return this;
  }

  start() {
    this.started = true;
    return this;
  }

  get(id) {
    return this.entries.get(id);
  }

  getAll() {
    return [...this.entries.values()];
  }

  has(player, id) {
    try {
      return !!player?.isValid && player.hasTag(tagOf(id));
    } catch {
      return false;
    }
  }

  grant(player, id, options = {}) {
    try {
      if (!player?.isValid) return false;
      const definition = this.entries.get(id);
      if (!definition) {
        console.warn(`[Achievement] 未注册的成就：${id}`);
        return false;
      }
      const tag = tagOf(id);
      const already = player.hasTag(tag);
      if (already && options.repeat !== true) return false;
      if (!already) player.addTag(tag);

      // 通过聊天消息触发自定义 HUD Toast（ui/hud_screen.json 按 id 匹配）
      player.sendMessage(TOAST_PREFIX + "yearecho.ach." + definition.id);

      // 音效由每个成就自己决定：options.sound 可覆盖，null/false 表示静默
      const sound = options.sound !== undefined ? options.sound : definition.sound;
      if (sound) {
        try {
          player.playSound(sound);
        } catch {
        }
      }
      return true;
    } catch (error) {
      console.error("[Achievement] grant failed:", error);
      return false;
    }
  }
}

function tagOf(id) {
  return TAG_PREFIX + String(id ?? "").replace(/[^a-zA-Z0-9_]/g, "_");
}

export const achievements = new AchievementRegistry();
for (const definition of DEFINITIONS) achievements.register(definition);
achievements.start();

export function grant(player, id, options) {
  return achievements.grant(player, id, options);
}
