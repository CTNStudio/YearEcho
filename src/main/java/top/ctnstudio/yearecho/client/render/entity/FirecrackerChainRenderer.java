package top.ctnstudio.yearecho.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import top.ctnstudio.yearecho.client.decoration.HeldChainModel;
import top.ctnstudio.yearecho.world.entity.firework.FirecrackerChainEntity;

public class FirecrackerChainRenderer extends EntityRenderer<FirecrackerChainEntity, HeldChainModel.State> {
	public FirecrackerChainRenderer(EntityRendererProvider.Context context) {
		super(context);
		shadowRadius = 0.22F;
	}

	@Override
	public HeldChainModel.State createRenderState() {
		return new HeldChainModel.State();
	}

	@Override
	public void extractRenderState(FirecrackerChainEntity entity, HeldChainModel.State state, float partial) {
		super.extractRenderState(entity, state, partial);
		HeldChainModel.extract(entity, partial, state);
	}

	@Override
	public void submit(HeldChainModel.State state, PoseStack poses, SubmitNodeCollector buffers, CameraRenderState camera) {
		HeldChainModel.drawWorld(poses, buffers, state.lightCoords, state);
		super.submit(state, poses, buffers, camera);
	}
}
