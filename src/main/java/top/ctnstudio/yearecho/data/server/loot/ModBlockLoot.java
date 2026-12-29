package top.ctnstudio.yearecho.data.server.loot;

import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.LootPool;
import top.ctnstudio.yearecho.world.block.festival.FeastBlock;
import top.ctnstudio.yearecho.world.block.festival.GuzhengStandBlock;
import net.minecraft.advancements.criterion.StatePropertiesPredicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.SetComponentsFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;
import org.jetbrains.annotations.NotNull;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.util.firecracker.FirecrackerWaterproof;

import java.util.Set;

public final class ModBlockLoot extends BlockLootSubProvider {
	public ModBlockLoot(HolderLookup.Provider registries) {
		super(Set.of(YearEchoItems.FOOD_STEAMER.get(), YearEchoItems.FOOD_BASKET.get(),
				YearEchoItems.TEA_POT.get(), YearEchoItems.FOOD_CROCK.get(), YearEchoItems.FOOD_POT.get()),
				FeatureFlags.REGISTRY.allFlags(), registries);
	}

	@Override
	protected void generate() {
		add(YearEchoBlocks.DUSTPAN.get(), LootTable.lootTable());
		dropSelf(YearEchoBlocks.FIREWORK_RACK.get());
		dropSelf(YearEchoBlocks.FIREWORK_WORKBENCH.get());
		dropSelf(YearEchoBlocks.GREEN_FUSE.get());
		dropSelf(YearEchoBlocks.YELLOW_FUSE.get());
		dropSelf(YearEchoBlocks.RED_FUSE.get());
		dropSelf(YearEchoBlocks.WHITE_FUSE.get());
		dropSelf(YearEchoBlocks.RED_LANTERN.get());
		dropSelf(YearEchoBlocks.INCENSE_BURNER.get());
		dropSelf(YearEchoBlocks.INCENSE.get());
		dropSelf(YearEchoBlocks.PAPER_CUT.get());
		dropSelf(YearEchoBlocks.VERTICAL_COUPLET.get());
		dropSelf(YearEchoBlocks.COUPLET_BANNER.get());
		dropSelf(YearEchoBlocks.FU.get());
		dropSelf(YearEchoBlocks.DIAMOND_PAINTING.get());
		add(YearEchoBlocks.QIN_QIONG_PRINT.get(), this::createDoorTable);
		add(YearEchoBlocks.YUCHI_GONG_PRINT.get(), this::createDoorTable);
		add(YearEchoBlocks.ZHONG_KUI_PRINT.get(), this::createDoorTable);
		add(YearEchoBlocks.CAISHEN_PRINT.get(), this::createDoorTable);
		dropSelf(YearEchoBlocks.PICKLING_JAR.get());
		dropSelf(YearEchoBlocks.GRILL.get());
		dropSelf(YearEchoBlocks.DEEP_FRYER.get());
		dropSelf(YearEchoBlocks.WOK.get());
		dropSelf(YearEchoBlocks.CLAY_POT.get());
		dropSelf(YearEchoBlocks.PORCELAIN_BOWL.get());
		dropSelf(YearEchoBlocks.RURAL_HEARTH.get());
		dropOther(YearEchoBlocks.WOODEN_BOWL.get(), Items.BOWL);
		dropSelf(YearEchoBlocks.PORCELAIN_PLATE.get());
		add(YearEchoBlocks.WHOLE_FISH.get(), this::intactDish);
		add(YearEchoBlocks.POON_CHOI.get(), this::intactDish);
		add(YearEchoBlocks.RICE_CAKE.get(), this::intactDish);
		add(YearEchoBlocks.DRIED_RED_DATE.get(), this::intactDish);
		add(YearEchoBlocks.DUMPLING_PLATE.get(), this::intactDish);
		add(YearEchoBlocks.CIBA.get(), this::intactDish);
		add(YearEchoBlocks.LARGE_TANGYUAN_BOWL.get(), this::intactDish);
		add(YearEchoBlocks.PULUO.get(), this::intactDish);
		add(YearEchoBlocks.PITIER_MANGDA_SET.get(), this::intactDish);
		add(YearEchoBlocks.GEXI.get(), this::intactDish);
		add(YearEchoBlocks.LANMAN.get(), this::intactDish);
		add(YearEchoBlocks.QUQU_ER_SET.get(), this::intactDish);
		add(YearEchoBlocks.YOUXIANG_SET.get(), this::intactDish);
		add(YearEchoBlocks.SANZI_SET.get(), this::intactDish);
		add(YearEchoBlocks.BABAO_TEA_SET.get(), this::intactDish);
		add(YearEchoBlocks.XUEGUAN_SOUP.get(), this::intactDish);
		add(YearEchoBlocks.CHILI_BONE_SET.get(), this::intactDish);
		add(YearEchoBlocks.GUIFENG_SOUP.get(), this::intactDish);
		add(YearEchoBlocks.CHONG_TEA_SET.get(), this::intactDish);
		add(YearEchoBlocks.WANHUA_TEA_SET.get(), this::intactDish);
		add(YearEchoBlocks.MASHED_FISH.get(), this::intactDish);
		add(YearEchoBlocks.SOUR_FISH.get(), this::intactDish);
		add(YearEchoBlocks.STICKY_BEAN_BUN_SET.get(), this::intactDish);
		add(YearEchoBlocks.MAN_MEAT_SET.get(), this::intactDish);
		add(YearEchoBlocks.AIJIGE_BO_SET.get(), this::intactDish);
		dropSelf(YearEchoBlocks.FOOD_STEAMER.get());
		dropSelf(YearEchoBlocks.FOOD_BASKET.get());
		dropSelf(YearEchoBlocks.TEA_POT.get());
		dropSelf(YearEchoBlocks.FOOD_CROCK.get());
		dropSelf(YearEchoBlocks.FOOD_POT.get());
		add(YearEchoBlocks.SPRING_ROLL_PLATE.get(), this::intactDish);
		add(YearEchoBlocks.DUMPLINGS.get(), this::intactDish);
		dropSelf(YearEchoBlocks.SAUCE_DISH.get());
		add(YearEchoBlocks.SAUCE_DISH_WITH_SAUCE.get(), this::intactDish);
		add(YearEchoBlocks.SAUCE_DISH_WITH_VINEGAR.get(), this::intactDish);
		add(YearEchoBlocks.YUANXIAO_BOWL.get(), this::intactDish);
		add(YearEchoBlocks.TANGYUAN_BOWL.get(), this::intactDish);
		add(YearEchoBlocks.FRIED_RICE_CAKE.get(), this::intactDish);
		add(YearEchoBlocks.RICE_CAKE_WITH_SAUCE.get(), this::intactDish);
		add(YearEchoBlocks.FRIED_RICE_CAKE_WITH_SAUCE.get(), this::intactDish);
		add(YearEchoBlocks.KITCHEN_GOD_CANDY.get(), this::intactDish);
		add(YearEchoBlocks.LABA_GARLIC.get(), this::intactDish);
		add(YearEchoBlocks.LABA_PORRIDGE.get(), this::intactDish);
		dropSelf(YearEchoBlocks.KITCHEN_GOD_ALTAR.get());
		dropSelf(YearEchoBlocks.CAISHEN_STATUE.get());
		Block stand = YearEchoBlocks.GUZHENG_STAND.get();
		add(stand, createSingleItemTable(stand).withPool(LootPool.lootPool().add(LootItem.lootTableItem(YearEchoItems.GUZHENG.get()))
				.when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(stand)
						.setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(GuzhengStandBlock.HAS_GUZHENG, true)))));
		dropSelf(YearEchoBlocks.FESTIVAL_LANTERN.get());
		dropSelf(YearEchoBlocks.MEDIUM_RED_LANTERN.get());
		dropSelf(YearEchoBlocks.LARGE_RED_LANTERN.get());
		dropSelf(YearEchoBlocks.MEDIUM_FESTIVAL_LANTERN.get());
		dropSelf(YearEchoBlocks.LARGE_FESTIVAL_LANTERN.get());
	}

	private LootTable.Builder intactDish(Block block) {
		FeastBlock dish = (FeastBlock) block;
		return LootTable.lootTable().withPool(LootPool.lootPool().add(LootItem.lootTableItem(dish.asItem()))
				.when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(block)
						.setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(dish.portions(), dish.capacity()))));
	}

	@Override
	protected @NotNull Iterable<Block> getKnownBlocks() {
		return BuiltInRegistries.BLOCK.stream()
				.filter(block -> BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(YearEcho.MOD_ID))
				.toList();
	}
}
