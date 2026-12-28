package top.ctnstudio.yearecho.client.render.blockentity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.core.Direction;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.client.render.geo.SimpleGeoModel;
import top.ctnstudio.yearecho.world.block.festival.FeastBlock;
import top.ctnstudio.yearecho.world.block.festival.WholeFishBlock;
import top.ctnstudio.yearecho.world.blockentity.festival.WholeFishBlockEntity;

public class WholeFishBlockEntityRenderer extends GeoBlockRenderer<WholeFishBlockEntity> {
	public WholeFishBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
		super(new FishModel());
	}

	@Override
	protected void rotateBlock(Direction facing, PoseStack poses) {
		int rotation = getAnimatable().getBlockState().getValue(WholeFishBlock.ROTATION);
		poses.mulPose(Axis.YP.rotationDegrees(-45F * rotation));
	}

	private static class FishModel extends SimpleGeoModel<WholeFishBlockEntity> {
		private FishModel() {
			super(YearEcho.id("geo/block/whole_fish_4.geo.json"), YearEcho.id("textures/block/food/whole_fish.png"), EMPTY_ANIMATION);
		}

		@Override
		public ResourceLocation getModelResource(WholeFishBlockEntity fish) {
			int servings = fish.getBlockState().getValue(FeastBlock.SERVINGS);
			return YearEcho.id("geo/block/whole_fish_" + servings + ".geo.json");
		}
	}
}
