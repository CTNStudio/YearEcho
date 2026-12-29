package top.ctnstudio.yearecho.client.render.blockentity;

import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.registries.BuiltInRegistries;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import com.geckolib.renderer.GeoBlockRenderer;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.client.render.geo.SimpleGeoModel;
import top.ctnstudio.yearecho.world.blockentity.festival.ServingBlockEntity;

public class ServingBlockEntityRenderer<R extends BlockEntityRenderState & GeoRenderState>
		extends GeoBlockRenderer<ServingBlockEntity, R> {
	private static final DataTicket<BlockState> DISH = DataTicket.create("yearecho:serving", BlockState.class);

	public ServingBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
		super(context, new DishModel());
	}

	@Override
	public void captureDefaultRenderState(ServingBlockEntity dish, Void related, R state, float partialTick) {
		state.addGeckolibData(DISH, dish.getBlockState());
		super.captureDefaultRenderState(dish, related, state, partialTick);
	}

	@Override
	public RenderType getRenderType(R state, Identifier texture) {
		return RenderTypes.entityTranslucent(texture);
	}

	@Override
	public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots snapshots) {
		super.adjustModelBonesForRender(pass, snapshots);
		ServingBones.apply(pass.renderState().getGeckolibData(DISH), pass, snapshots);
	}

	private static class DishModel extends SimpleGeoModel<ServingBlockEntity> {
		private DishModel() {
			super(YearEcho.id("block/feast/rice_cake"),
					YearEcho.id("textures/block/feast/rice_cake.png"), EMPTY_ANIMATION);
		}

		private static String name(BlockState block) {
			return BuiltInRegistries.BLOCK.getKey(block.getBlock()).getPath();
		}

		@Override
		public Identifier getModelResource(GeoRenderState state) {
			BlockState block = state.getGeckolibData(DISH);
			return YearEcho.id("block/feast/" + ServingBones.geometry(name(block)));
		}

		@Override
		public Identifier getTextureResource(GeoRenderState state) {
			return YearEcho.id("textures/block/feast/" + name(state.getGeckolibData(DISH)) + ".png");
		}
	}
}
