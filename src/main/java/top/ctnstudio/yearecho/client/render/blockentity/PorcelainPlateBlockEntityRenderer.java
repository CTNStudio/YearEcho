package top.ctnstudio.yearecho.client.render.blockentity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import top.ctnstudio.yearecho.common.blockentity.festival.PorcelainPlateBlockEntity;

public class PorcelainPlateBlockEntityRenderer implements BlockEntityRenderer<PorcelainPlateBlockEntity, PorcelainPlateBlockEntityRenderer.State> {
	private final ItemModelResolver items;

	public PorcelainPlateBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
		items = context.itemModelResolver();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(PorcelainPlateBlockEntity plate, State state, float partialTick, Vec3 camera,
			ModelFeatureRenderer.CrumblingOverlay breaking) {
		BlockEntityRenderer.super.extractRenderState(plate, state, partialTick, camera, breaking);
		var stack = plate.getDisplayedItem();
		state.solid = stack.getItem() instanceof BlockItem;
		state.yaw = plate.getItemYaw();
		items.updateForTopItem(state.item, stack, ItemDisplayContext.FIXED, plate.getLevel(), null, (int) plate.getBlockPos().asLong());
	}

	@Override
	public void submit(State state, PoseStack poses, SubmitNodeCollector buffers, CameraRenderState camera) {
		if (state.item.isEmpty()) return;

		boolean solid = state.solid;
		poses.pushPose();
		poses.translate(0.5, (solid ? 2.2 : 1.05) / 16, 0.5);
		poses.mulPose(Axis.YP.rotationDegrees(180 - state.yaw));
		if (!solid) {
			poses.mulPose(Axis.XP.rotationDegrees(90));
		}
		float scale = solid ? 0.45F : 0.55F;
		poses.scale(scale, scale, scale);
		state.item.submit(poses, buffers, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
		poses.popPose();
	}

	public static class State extends BlockEntityRenderState {
		private final ItemStackRenderState item = new ItemStackRenderState();
		private boolean solid;
		private float yaw;
	}
}
