package top.ctnstudio.yearecho.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import top.ctnstudio.yearecho.client.decoration.BigRedModel;
import top.ctnstudio.yearecho.common.entity.firecracker.BigRedFirecracker;

public class BigRedFirecrackerRenderer extends EntityRenderer<BigRedFirecracker, BigRedModel.State> {
	public BigRedFirecrackerRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public BigRedModel.State createRenderState() {
		return new BigRedModel.State();
	}

	@Override
	public void extractRenderState(BigRedFirecracker entity, BigRedModel.State state, float partial) {
		super.extractRenderState(entity, state, partial);
		BigRedModel.extract(entity, partial, state);
	}

	@Override
	public void submit(BigRedModel.State state, PoseStack poses, SubmitNodeCollector buffers, CameraRenderState camera) {
		BigRedModel.render(state, poses, buffers);
		super.submit(state, poses, buffers, camera);
	}
}
