package top.ctnstudio.yearecho.events.client;

import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.neoforge.client.event.RegisterConditionalItemModelPropertyEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.color.item.ItemTintSource;
import com.mojang.serialization.MapCodec;
import top.ctnstudio.yearecho.common.firework.CrackerProgram;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.world.block.firecracker.FuseWireBlock;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

import java.util.List;

@EventBusSubscriber(modid = YearEcho.MOD_ID, value = Dist.CLIENT)
public final class FuseWireColorEvents {
	@SubscribeEvent
	public static void registerBlockColors(RegisterColorHandlersEvent.BlockTintSources event) {
		event.register(List.of(new BlockTintSource() {
			@Override
			public int color(BlockState state) {
				return state.getBlock() instanceof FuseWireBlock wire ? 0xFF000000 | wire.tier().colorRgb() : -1;
			}

			@Override
			public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
				return color(state);
			}
		}), YearEchoBlocks.GREEN_FUSE.get(), YearEchoBlocks.YELLOW_FUSE.get(), YearEchoBlocks.RED_FUSE.get(), YearEchoBlocks.WHITE_FUSE.get());
	}

	@SubscribeEvent
	public static void registerPaper(RegisterColorHandlersEvent.ItemTintSources event) {
		event.register(YearEcho.id("cracker_paper"), PaperTint.CODEC);
	}

	@SubscribeEvent
	public static void registerWrapped(RegisterConditionalItemModelPropertyEvent event) {
		event.register(YearEcho.id("wrapped"), Wrapped.CODEC);
	}

	public record Wrapped() implements ConditionalItemModelProperty {
		public static final MapCodec<Wrapped> CODEC = MapCodec.unit(new Wrapped());

		@Override
		public boolean get(ItemStack stack, ClientLevel level, LivingEntity entity, int seed, ItemDisplayContext context) {
			return CrackerProgram.tint(stack) != -1;
		}

		@Override
		public MapCodec<Wrapped> type() {
			return CODEC;
		}
	}

	public record PaperTint() implements ItemTintSource {
		public static final MapCodec<PaperTint> CODEC = MapCodec.unit(new PaperTint());

		@Override
		public int calculate(ItemStack stack, ClientLevel level, LivingEntity entity) {
			return CrackerProgram.tint(stack);
		}

		@Override
		public MapCodec<PaperTint> type() {
			return CODEC;
		}
	}
}
