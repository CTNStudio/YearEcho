package top.ctnstudio.yearecho.data;

import top.ctnstudio.yearecho.registry.YearEchoEntityTypes;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.data.advancements.AdvancementProvider;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import top.ctnstudio.yearecho.data.client.lang.PortEnUsLanguageProvider;
import top.ctnstudio.yearecho.data.client.lang.PortZhCnLanguageProvider;
import top.ctnstudio.yearecho.data.client.model.GeoParticleAtlas;
import top.ctnstudio.yearecho.data.client.model.ModModelProvider;
import top.ctnstudio.yearecho.data.client.model.PaperModels;
import top.ctnstudio.yearecho.data.server.advancement.ModAdvancementProvider;
import top.ctnstudio.yearecho.common.gameplay.festival.EnvelopeRewards;
import top.ctnstudio.yearecho.data.server.loot.ModBlockLoot;
import top.ctnstudio.yearecho.data.server.recipe.ModRecipeProvider;
import top.ctnstudio.yearecho.data.server.tag.ModBlockTagsProvider;
import top.ctnstudio.yearecho.data.server.tag.ModEntityTypeTagsProvider;
import top.ctnstudio.yearecho.data.server.tag.ModItemTagsProvider;

import java.util.List;
import java.util.Set;

public final class ModDataGenerators {
	public static void gatherClient(GatherDataEvent.Client event) {
		var output = event.getGenerator().getPackOutput();

		event.addProvider(new ModModelProvider(output));
		event.addProvider(new GeoParticleAtlas(output));
		event.addProvider(new PaperModels(output));
		event.addProvider(new PortEnUsLanguageProvider(output));
		event.addProvider(new PortZhCnLanguageProvider(output));
	}

	public static void gatherServer(GatherDataEvent.Server event) {
		var output = event.getGenerator().getPackOutput();
		var registries = event.getLookupProvider();

		event.addProvider(new ModEntityTypeTagsProvider(output, registries));
		event.addProvider(new ModBlockTagsProvider(output, registries));
		event.addProvider(new ModItemTagsProvider(output, registries));
		event.addProvider(new ModRecipeProvider.Runner(output, registries));
		event.addProvider(new AdvancementProvider(output, registries, List.of(new ModAdvancementProvider())));
		event.addProvider(new LootTableProvider(output, Set.of(),
				List.of(new LootTableProvider.SubProviderEntry(ModBlockLoot::new, LootContextParamSets.BLOCK),
						new LootTableProvider.SubProviderEntry(lookup -> tables -> {
							var coins = LootItem.lootTableItem(YearEchoItems.COPPER_COIN.get())
									.apply(SetItemCountFunction.setCount(UniformGenerator.between(3, 6)));
							tables.accept(YearEchoEntityTypes.NIAN_BEAST.get().getDefaultLootTable().orElseThrow(),
									LootTable.lootTable().withPool(LootPool.lootPool().add(coins)));
						}, LootContextParamSets.ENTITY),
						envelopeRewards()),
				registries));
	}

	private static LootTableProvider.SubProviderEntry envelopeRewards() {
		return new LootTableProvider.SubProviderEntry(lookup -> tables -> {
			var coins = LootItem.lootTableItem(YearEchoItems.COPPER_COIN.get()).setWeight(9)
					.apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 5)));
			var sycee = LootItem.lootTableItem(YearEchoItems.GOLD_INGOT_SYCEE.get());
			tables.accept(EnvelopeRewards.LUCKY_MONEY, LootTable.lootTable()
					.withPool(LootPool.lootPool().add(coins).add(sycee)));

			var gift = LootItem.lootTableItem(YearEchoItems.COPPER_COIN.get())
					.apply(SetItemCountFunction.setCount(ConstantValue.exactly(3)));
			tables.accept(EnvelopeRewards.VISIT, LootTable.lootTable().withPool(LootPool.lootPool().add(gift)));
		}, LootContextParamSets.CHEST);
	}
}
