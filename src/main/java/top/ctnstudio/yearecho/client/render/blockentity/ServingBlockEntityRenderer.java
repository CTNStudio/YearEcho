package top.ctnstudio.yearecho.client.render.blockentity;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.client.render.geo.SimpleGeoModel;
import top.ctnstudio.yearecho.world.block.festival.FeastBlock;
import top.ctnstudio.yearecho.world.blockentity.festival.ServingBlockEntity;

public class ServingBlockEntityRenderer extends GeoBlockRenderer<ServingBlockEntity> {
	public ServingBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
		super(new DishModel());
	}

	private static class DishModel extends SimpleGeoModel<ServingBlockEntity> {
		private DishModel() {
			super(YearEcho.id("geo/block/feast/rice_cake_5.geo.json"),
					YearEcho.id("textures/block/feast/rice_cake.png"), EMPTY_ANIMATION);
		}

		private static String name(BlockState block) {
			return BuiltInRegistries.BLOCK.getKey(block.getBlock()).getPath();
		}

		@Override
		public ResourceLocation getModelResource(ServingBlockEntity dish) {
			BlockState block = dish.getBlockState();
			int count = block.getValue(((FeastBlock) block.getBlock()).portions());
			return YearEcho.id("geo/block/feast/" + name(block) + "_" + count + ".geo.json");
		}

		@Override
		public ResourceLocation getTextureResource(ServingBlockEntity dish) {
			return YearEcho.id("textures/block/feast/" + name(dish.getBlockState()) + ".png");
		}

		@Override
		public RenderType getRenderType(ServingBlockEntity dish, ResourceLocation texture) {
			return RenderType.entityTranslucent(texture);
		}
	}
}
