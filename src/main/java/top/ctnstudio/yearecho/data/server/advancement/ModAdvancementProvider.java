package top.ctnstudio.yearecho.data.server.advancement;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementRequirements;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.advancements.criterion.ImpossibleTrigger;
import net.minecraft.advancements.criterion.PlayerTrigger;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.advancements.AdvancementSubProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.common.advancement.FestivalCatalogue;
import top.ctnstudio.yearecho.common.advancement.FestivalCatalogue.Entry;
import top.ctnstudio.yearecho.common.advancement.FestivalCatalogue.Group;

import java.util.List;
import java.util.function.Consumer;

/** 保留旧档的判定项，另建六个无通知的展示页和 40 项独立成就。 */
public class ModAdvancementProvider implements AdvancementSubProvider {

	/** 保留历史语言生成器使用的标题键。 */
	public static String titleKey(String id) {
		return FestivalCatalogue.key(id, "title");
	}

	/** 保留历史语言生成器使用的说明键。 */
	public static String descriptionKey(String id) {
		return FestivalCatalogue.key(id, "description");
	}

	@Override
	public void generate(HolderLookup.@NotNull Provider registries, @NotNull Consumer<AdvancementHolder> saver) {
		generatePages(saver);
	}

	private static void generatePages(Consumer<AdvancementHolder> saver) {
		archive(saver);
		for (Group group : FestivalCatalogue.GROUPS) {
			List<Entry> entries = FestivalCatalogue.ENTRIES.stream().filter(entry -> entry.group().equals(group)).toList();
			AdvancementHolder page = Advancement.Builder.advancement()
					.display(entries.get(0).icon().get(), Component.translatable(titleKey(group.path())),
							Component.translatable(descriptionKey(group.path())),
							Identifier.withDefaultNamespace("block/red_terracotta"), AdvancementType.TASK, false, false, false)
					.addCriterion("visible", PlayerTrigger.TriggerInstance.tick())
					.save(saver, YearEcho.id(group.path()).toString());
			for (Entry entry : entries) {
				Advancement.Builder.advancement().parent(page)
						.display(entry.icon().get(), Component.translatable(titleKey(entry.path())),
								Component.translatable(descriptionKey(entry.path())), null, AdvancementType.TASK, true, true, false)
						.addCriterion(FestivalCatalogue.CRITERION, CriteriaTriggers.IMPOSSIBLE.createCriterion(new ImpossibleTrigger.TriggerInstance()))
						.save(saver, YearEcho.id(entry.path()).toString());
			}
		}
	}

	// 原版加载玩家进度会按当前判定项裁剪旧记录。保留原有 AND/OR 组合，但不再监听或展示。
	private static void archive(Consumer<AdvancementHolder> saver) {
		for (String id : List.of(
				"bamboo_scare_mobs", "basin_head", "basin_helmet_combat",
				"basin_impact_kill", "basin_rider_launch", "basin_self_hazard_warning",
				"basin_sky_high", "blast_fishing", "bow_shot",
				"brush_write_couplet", "chain_25_bursts", "chain_container_blast",
				"chest_prank", "civilized_firework_time", "door_god_ward",
				"five_in_one_tick", "flame_bow_auto_ignite", "fuse_chain",
				"green_new_year", "hand_blast_warning", "hopper_or_gui_chest_prank",
				"incense_ignite_firecracker", "last_moment_throw", "lava_basin_float",
				"long_fuse_32", "long_range_snap_hit", "nian_boss_clear",
				"no_harm_villager_pet", "open_air_safe_launch", "rain_snow_dud",
				"red_envelope_visit", "safe_viewing_distance", "sky_rider",
				"slime_glue_mob_detonate", "slime_glue_wall_ceiling", "snap_pop",
				"sparkler_night", "splash_water_extinguish", "string_and_bamboo",
				"three_incense_lit", "triple_two_stage", "upside_down_fu",
				"wan_hu_firework", "waxed_underwater_firework")) {
			archive(saver, id, List.of(List.of(id)));
		}
		archive(saver, "kitchen_god_blessing", List.of(
				List.of("offered_candy")));
		archive(saver, "laba_prep", List.of(
				List.of("crafted_porridge", "crafted_garlic"),
				List.of("crafted_porridge", "ate_garlic"),
				List.of("ate_porridge", "crafted_garlic"),
				List.of("ate_porridge", "ate_garlic")));
		archive(saver, "lantern_and_couplet", List.of(
				List.of("hang_lantern"),
				List.of("decorate_home")));
		archive(saver, "lantern_festival_finale", List.of(
				List.of("watch_lantern", "solve_riddle", "eat_yuanxiao")));
		archive(saver, "mischief", List.of(
				List.of("shatter_fragile", "chest_prank")));
		archive(saver, "reunion_dumpling_luck", List.of(
				List.of("share_feast"),
				List.of("dumpling_luck")));
		archive(saver, "root", List.of(
				List.of("has_firecracker", "has_snap_cracker", "has_sparkler", "has_festival_firework", "has_big_firework", "has_laba_porridge", "has_laba_garlic")));
	}

	private static void archive(Consumer<AdvancementHolder> saver, String name, List<List<String>> requirements) {
		Advancement.Builder builder = Advancement.Builder.advancement();
		for (String criterion : requirements.stream().flatMap(List::stream).distinct().toList()) {
			builder.addCriterion(criterion, CriteriaTriggers.IMPOSSIBLE.createCriterion(new ImpossibleTrigger.TriggerInstance()));
		}
		builder.requirements(new AdvancementRequirements(requirements)).save(saver, YearEcho.id(name).toString());
	}
}
