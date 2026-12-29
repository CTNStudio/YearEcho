package top.ctnstudio.yearecho.client.render.blockentity;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;
import com.geckolib.renderer.GeoBlockRenderer;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.client.render.geo.SimpleGeoModel;
import top.ctnstudio.yearecho.world.block.festival.WholeFishBlock;
import top.ctnstudio.yearecho.world.blockentity.festival.WholeFishBlockEntity;

public class WholeFishBlockEntityRenderer<R extends BlockEntityRenderState & GeoRenderState>
		extends GeoBlockRenderer<WholeFishBlockEntity, R> {
	private static final DataTicket<BlockState> FISH = DataTicket.create("yearecho:whole_fish", BlockState.class);

	public WholeFishBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
		super(context, new FishModel());
	}

	@Override
	public void captureDefaultRenderState(WholeFishBlockEntity fish, Void related, R state, float partialTick) {
		state.addGeckolibData(FISH, fish.getBlockState());
		super.captureDefaultRenderState(fish, related, state, partialTick);
	}

	@Override
	public void adjustRenderPose(RenderPassInfo<R> pass) {
		int rotation = pass.renderState().getGeckolibData(FISH).getValue(WholeFishBlock.ROTATION);
		pass.poseStack().mulPose(Axis.YP.rotationDegrees(-45F * rotation));
	}

	@Override
	public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots snapshots) {
		super.adjustModelBonesForRender(pass, snapshots);
		ServingBones.apply(pass.renderState().getGeckolibData(FISH), pass, snapshots);
	}

	private static class FishModel extends SimpleGeoModel<WholeFishBlockEntity> {
		private FishModel() {
			super(YearEcho.id("block/whole_fish"), YearEcho.id("textures/block/whole_fish.png"), EMPTY_ANIMATION);
		}
	}
}
