package top.ctnstudio.yearecho.client.render.entity;

import top.ctnstudio.yearecho.client.decoration.PyroMotion;
import top.ctnstudio.yearecho.client.render.geo.PyroGlowLayer;
import net.minecraft.resources.Identifier;
import top.ctnstudio.yearecho.client.render.geo.SimpleGeoModel;
import top.ctnstudio.yearecho.common.resource.ModGeoResources;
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

	private static final Identifier OAK = ModGeoResources.texture("oak_rocket_chair");
	private static final Identifier BAMBOO = ModGeoResources.texture("bamboo_rocket_chair");
	private static final DataTicket<Boolean> BAMBOO_VARIANT = DataTicket.create("yearecho:chair_bamboo", Boolean.class);

	public RocketChairRenderer(EntityRendererProvider.Context context) {
		super(context, new SimpleGeoModel<RocketChairEntity>("rocket_chair") {
			@Override
			public Identifier getTextureResource(GeoRenderState state) {
				return Boolean.TRUE.equals(state.getGeckolibData(BAMBOO_VARIANT)) ? BAMBOO : OAK;
			}
		});
		withRenderLayer(new PyroGlowLayer<>(this));
		shadowRadius = 0.55F;
	}

	@Override
	public void addRenderData(RocketChairEntity chair, Void unused, State state, float partialTick) {
		state.addGeckolibData(BAMBOO_VARIANT, chair.bamboo());
		super.addRenderData(chair, unused, state, partialTick);
		state.addGeckolibData(PyroGlowLayer.MOTION, PyroMotion.sample(chair, partialTick));
		state.addGeckolibData(ATTITUDE, chair.attitude(partialTick).rotateY(Mth.PI));
	}

	@Override
	protected void applyRotations(RenderPassInfo<State> pass, PoseStack poses, float yaw) {
		poses.translate(0, RocketChairEntity.SEAT, 0);
		poses.mulPose(pass.renderState().getGeckolibData(ATTITUDE));
		poses.translate(0, -RocketChairEntity.SEAT, 0);
	}
}
