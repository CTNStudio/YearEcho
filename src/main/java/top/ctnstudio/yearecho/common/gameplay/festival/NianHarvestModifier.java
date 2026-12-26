package top.ctnstudio.yearecho.common.gameplay.festival;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.NotNull;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.world.entity.festival.NianBeast;

public class NianHarvestModifier extends LootModifier {
	public static final DeferredRegister<Codec<? extends IGlobalLootModifier>> SERIALIZERS =
			DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, YearEcho.MOD_ID);
	private static final RegistryObject<Codec<NianHarvestModifier>> TYPE = SERIALIZERS.register("nian_harvest",
			() -> RecordCodecBuilder.create(instance -> codecStart(instance).apply(instance, NianHarvestModifier::new)));

	private NianHarvestModifier(LootItemCondition[] conditions) {
		super(conditions);
	}

	@Override
	public Codec<? extends IGlobalLootModifier> codec() {
		return TYPE.get();
	}

	@Override
	protected @NotNull ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> drops, LootContext context) {
		var state = context.getParamOrNull(LootContextParams.BLOCK_STATE);
		if (state == null || !(context.getParamOrNull(LootContextParams.THIS_ENTITY) instanceof ServerPlayer player)
				|| player.isCreative()) return drops;

		boolean wart = state.is(Blocks.NETHER_WART) && state.getValue(NetherWartBlock.AGE) == NetherWartBlock.MAX_AGE;
		if (!wart && (!(state.getBlock() instanceof CropBlock crop) || !crop.isMaxAge(state))) return drops;

		// Forge 的破坏事件早于实际收获。仅在作物移除后结算，查询原地作物掉落时不增产。
		var level = context.getLevel();
		var origin = context.getParamOrNull(LootContextParams.ORIGIN);
		if (origin == null || !state.getBlock().getLootTable().equals(context.getQueriedLootTableId())) return drops;

		var pos = BlockPos.containing(origin);
		if (!level.hasChunkAt(pos) || level.getBlockState(pos) == state
				|| level.getEntitiesOfClass(NianBeast.class, new AABB(pos).inflate(48), beast -> beast.snowingAt(pos)).isEmpty()) {
			return drops;
		}

		int count = bonus(level.getRandom(), wart);
		if (count > 0) {
			var seed = state.is(Blocks.WHEAT) ? Items.WHEAT_SEEDS
					: state.is(Blocks.BEETROOTS) ? Items.BEETROOT_SEEDS : state.getBlock().asItem();
			drops.add(new ItemStack(seed, count));
		}
		return drops;
	}

	private static int bonus(RandomSource random, boolean wart) {
		if (wart) return random.nextInt(3);

		int count = 0;
		for (int i = 0; i < 2; i++) {
			if (random.nextFloat() < 0.5714286F) {
				count++;
			}
		}
		return count;
	}
}
