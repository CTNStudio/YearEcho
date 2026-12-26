package top.ctnstudio.yearecho.client.render.geo;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import top.ctnstudio.yearecho.client.decoration.PyroMotion;
import top.ctnstudio.yearecho.client.decoration.PyroVisuals;

public final class PyroGlowLayer<T extends GeoAnimatable, R extends GeoRenderState> extends GeoRenderLayer<T, Void, R> {
	public static final DataTicket<PyroMotion> MOTION = DataTicket.create("yearecho:pyro_motion", PyroMotion.class);

	public PyroGlowLayer(GeoRenderer<T, Void, R> renderer) {
		super(renderer);
	}

	@Override
	public void submitRenderTask(RenderPassInfo<R> pass, SubmitNodeCollector tasks) {
		var state = pass.renderState();
		if (!pass.willRender() || !state.hasGeckolibData(MOTION)) return;

		var frame = state.getGeckolibData(MOTION).glow();
		if (frame == PyroVisuals.OFF) return;

		var base = renderer.getTextureLocation(state);
		var glow = base.withPath(path -> path.replace(".png", "_glow.png"));
		boolean mask = Minecraft.getInstance().getResourceManager().getResource(glow).isPresent();
		var type = mask ? RenderTypes.eyes(glow) : RenderTypes.entityTranslucentEmissive(base);
		int color = mask ? 0xff000000 | frame.additive() : frame.color();
		tasks.order(1).submitCustomGeometry(pass.poseStack(), type, (pose, vertices) -> {
			var poses = pass.poseStack();
			poses.pushPose();
			try {
				poses.last().set(pose);
				pass.renderPosed(() -> withoutSeat(pass, () -> pass.model().render(pass, vertices, 0xf000f0, pass.packedOverlay(), color)));
			} finally {
				poses.popPose();
			}
		});
	}

	private void withoutSeat(RenderPassInfo<R> pass, Runnable draw) {
		var seat = pass.model().getBone("chair").orElse(null);
		if (seat == null) {
			draw.run();
			return;
		}
		var previous = seat.frameSnapshot;
		seat.frameSnapshot = BoneSnapshot.create(seat).skipRender(true);
		try {
			draw.run();
		} finally {
			seat.frameSnapshot = previous;
		}
	}
}
