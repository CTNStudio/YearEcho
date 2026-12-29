package top.ctnstudio.yearecho.registry;

import top.ctnstudio.yearecho.food.KitchenContents;
import top.ctnstudio.yearecho.api.firework.FireworkProgram;
import top.ctnstudio.yearecho.util.ModStreamCodecs;
import top.ctnstudio.yearecho.common.decoration.Ink;
import com.mojang.serialization.Codec;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.common.gameplay.firecracker.fuse.FuseState;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public class YearEchoDataComponents {
	public static final DeferredRegister<EntityDataSerializer<?>> SERIALIZERS =
			DeferredRegister.create(NeoForgeRegistries.Keys.ENTITY_DATA_SERIALIZERS, YearEcho.MOD_ID);
	public static final EntityDataSerializer<CompoundTag> SECTION_DATA =
			EntityDataSerializer.forValueType(ByteBufCodecs.COMPOUND_TAG);
	public static final EntityDataSerializer<Optional<UUID>> OPTIONAL_UUID =
			EntityDataSerializer.forValueType(ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC));

	static {
		SERIALIZERS.register("section_data", () -> SECTION_DATA);
		SERIALIZERS.register("optional_uuid", () -> OPTIONAL_UUID);
	}

	public static final DeferredRegister.DataComponents COMPONENTS =
			DeferredRegister.createDataComponents(Objects.requireNonNull(Registries.DATA_COMPONENT_TYPE), YearEcho.MOD_ID);

	// 服务端保留真实馅料。物品同步只发占位，不能通过物品组件预览盲馅。
	public static final DeferredHolder<DataComponentType<?>, DataComponentType<CustomData>> PRIVATE_PAPER =
			COMPONENTS.registerComponentType("private_paper", builder -> builder.persistent(CustomData.CODEC)
					.networkSynchronized(ByteBufCodecs.BOOL.map(ignored -> CustomData.EMPTY, contents -> false)));
	public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> ENVELOPE_GIFTS =
			COMPONENTS.registerComponentType("envelope_gifts", builder -> builder.persistent(ItemContainerContents.CODEC)
					.networkSynchronized(ByteBufCodecs.BOOL.map(ignored -> ItemContainerContents.EMPTY, contents -> false)));
	public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> DUMPLING_MAKER =
			COMPONENTS.registerComponentType("dumpling_maker", builder -> builder.persistent(Codec.STRING)
					.networkSynchronized(ByteBufCodecs.BOOL.map(ignored -> "", maker -> false)));
	public static final DeferredHolder<DataComponentType<?>, DataComponentType<KitchenContents>> DUMPLING_CONTENTS =
			COMPONENTS.registerComponentType("dumpling_contents", builder -> builder.persistent(
					ItemStack.CODEC.listOf().xmap(KitchenContents::new, KitchenContents::copies))
					.networkSynchronized(ByteBufCodecs.BOOL.map(ignored -> KitchenContents.EMPTY, contents -> false)));
	public static final DeferredHolder<DataComponentType<?>, DataComponentType<CompoundTag>> SCORE =
			COMPONENTS.registerComponentType("instrument_score", builder -> builder.persistent(CompoundTag.CODEC)
					.networkSynchronized(ByteBufCodecs.COMPOUND_TAG));
	public static final DeferredHolder<DataComponentType<?>, DataComponentType<CompoundTag>> ENSEMBLE_DATA =
			COMPONENTS.registerComponentType("ensemble_data", builder -> builder.persistent(CompoundTag.CODEC)
					.networkSynchronized(ByteBufCodecs.COMPOUND_TAG));
	public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> TUBE_LAUNCH =
			COMPONENTS.registerComponentType("tube_launch", builder -> builder.persistent(Codec.BOOL)
					.networkSynchronized(ByteBufCodecs.BOOL));
	public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> SHOW =
			COMPONENTS.registerComponentType("show", builder -> builder.persistent(Codec.STRING)
					.networkSynchronized(ByteBufCodecs.stringUtf8(FireworkProgram.MAX_LENGTH)));
	public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> ROCKET_CHAIR_FUEL =
			COMPONENTS.registerComponentType("rocket_chair_fuel", builder -> builder.persistent(Codec.floatRange(0, 100))
					.networkSynchronized(ByteBufCodecs.FLOAT));
	public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> FIRECRACKER_CHAIN_REMAINING =
			COMPONENTS.registerComponentType("firecracker_chain_remaining", builder -> builder.persistent(Codec.INT)
					.networkSynchronized(ByteBufCodecs.VAR_INT));
	public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> BIG_RED_FIRECRACKER_REMAINING =
			COMPONENTS.registerComponentType("big_red_firecracker_remaining", builder -> builder.persistent(Codec.INT)
					.networkSynchronized(ByteBufCodecs.VAR_INT));
	public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SALVO_INDEX =
			COMPONENTS.registerComponentType("salvo_index", builder -> builder.persistent(Codec.intRange(0, 8))
					.networkSynchronized(ByteBufCodecs.VAR_INT));

	public static final DeferredHolder<DataComponentType<?>, DataComponentType<FuseState>> FUSE =
			COMPONENTS.registerComponentType("fuse", builder -> builder
					.persistent(FuseState.CODEC)
					.networkSynchronized(ModStreamCodecs.FUSE_STREAM_CODEC));

	public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> ARTWORK =
			COMPONENTS.registerComponentType("artwork", builder -> builder
					.persistent(Codec.STRING.xmap(data -> Ink.current(data) ? data : "", data -> data))
					.networkSynchronized(ByteBufCodecs.stringUtf8(Ink.MAX_DATA)));

	public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SPARKLER_REMAINING =
			COMPONENTS.registerComponentType("sparkler_remaining", builder -> builder
					.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));
	public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> FUSE_REMAINING =
			COMPONENTS.registerComponentType("fuse_remaining", builder -> builder
					.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

	public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> INCENSE_LIT =
			COMPONENTS.registerComponentType("incense_lit", builder -> builder
					.persistent(Codec.BOOL)
					.networkSynchronized(ByteBufCodecs.BOOL));

	public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> STICKY =
			COMPONENTS.registerComponentType("sticky", builder -> builder
					.persistent(Codec.BOOL)
					.networkSynchronized(ByteBufCodecs.BOOL));
	public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> HONEYCOMB_WATERPROOF =
			COMPONENTS.registerComponentType("honeycomb_waterproof", builder -> builder
					.persistent(Codec.BOOL)
					.networkSynchronized(ByteBufCodecs.BOOL));
}
