package top.ctnstudio.yearecho.client.render.entity;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import top.ctnstudio.yearecho.world.entity.firework.RocketChairEntity;

public class RocketChairRenderer<State extends EntityRenderState & GeoRenderState> extends FestivalGeoRenderer<RocketChairEntity, State> {
	private static final DataTicket<Quaternionf> ATTITUDE = DataTicket.create("yearecho:chair_attitude", Quaternionf.class);

	public RocketChairRenderer(EntityRendererProvider.Context context, String name) {
		super(context, name);
		shadowRadius = 0.55F;
	}

	@Override
	public void addRenderData(RocketChairEntity chair, Void unused, State state, float partialTick) {
		super.addRenderData(chair, unused, state, partialTick);
		state.addGeckolibData(ATTITUDE, chair.attitude(partialTick).rotateY(Mth.PI));
	}

	@Override
	protected void applyRotations(RenderPassInfo<State> pass, PoseStack poses, float yaw) {
		poses.translate(0, RocketChairEntity.SEAT, 0);
		poses.mulPose(pass.renderState().getGeckolibData(ATTITUDE));
		poses.translate(0, -RocketChairEntity.SEAT, 0);
	}
}
