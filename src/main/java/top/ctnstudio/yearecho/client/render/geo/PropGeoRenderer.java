package top.ctnstudio.yearecho.client.render.geo;

import top.ctnstudio.yearecho.client.decoration.PyroMotion;
import com.geckolib.renderer.base.BoneSnapshots;
import top.ctnstudio.yearecho.world.entity.projectile.firecracker.ThrownFirecracker;
import top.ctnstudio.yearecho.world.entity.firework.FireworkCarrierEntity;
import top.ctnstudio.yearecho.world.entity.firework.TwoStageFirecrackerEntity;
import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import top.ctnstudio.yearecho.world.entity.firework.FireworkTubeEntity;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import top.ctnstudio.yearecho.world.entity.firecracker.FlyingBasinEntity;
import top.ctnstudio.yearecho.world.entity.physics.PhysicsPropEntity;
import top.ctnstudio.yearecho.util.collision.EntityContactBoxes;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.joml.Quaternionf;

public abstract class PropGeoRenderer<Prop extends PhysicsPropEntity & GeoAnimatable, State extends EntityRenderState & GeoRenderState>
		extends GeoEntityRenderer<Prop, State> {
	public static final DataTicket<Boolean> PREVIEW = DataTicket.create("yearecho:preview", Boolean.class);
	private static final DataTicket<Pose> POSE = DataTicket.create("yearecho:pose", Pose.class);
	private static final DataTicket<Fuse> FUSE = DataTicket.create("yearecho:fuse_pose", Fuse.class);
	private final float shadow;

	protected PropGeoRenderer(EntityRendererProvider.Context context, GeoModel<Prop> model, float shadow) {
		super(context, model);
		this.shadow = shadow;
		withRenderLayer(new PyroGlowLayer<>(this));
	}

	@Override
	protected float getShadowRadius(State state) {
		return shadow;
	}

	@Override
	public void addRenderData(Prop entity, Void unused, State state, float partialTick) {
		super.addRenderData(entity, unused, state, partialTick);
		if (entity instanceof ThrownFirecracker || entity instanceof FireworkCarrierEntity) {
			state.addGeckolibData(PyroGlowLayer.MOTION, PyroMotion.sample(entity, partialTick));
		}
		if (entity instanceof ThrownFirecracker cracker) {
			state.addGeckolibData(FUSE, new Fuse(true, cracker.shouldHideFuse(), cracker.fuseRemainingRatio(partialTick)));
		}
		if (entity instanceof FireworkCarrierEntity tube) {
			state.addGeckolibData(FUSE, new Fuse(false, tube.shouldHideFuse(),
					tube instanceof TwoStageFirecrackerEntity ? -1 : tube instanceof FireworkTubeEntity rocket && rocket.isSkyMonkey() ? -2 : tube.fuseRemainingRatio(partialTick)));
		}
		double offset = entity instanceof FlyingBasinEntity basin ? EntityContactBoxes.basinOffsetZ(basin) : 0;
		float scale = entity instanceof FlyingBasinEntity basin ? EntityContactBoxes.basinScale(basin)
				: entity instanceof FireworkCarrierEntity carrier ? carrier.rackScale() : 1;
		state.addGeckolibData(POSE, new Pose(EntityContactBoxes.pivotY(entity), offset, scale,
				new Quaternionf(EntityContactBoxes.rotation(entity, partialTick))));
	}

	@Override
	public void adjustModelBonesForRender(RenderPassInfo<State> pass, BoneSnapshots snapshots) {
		super.adjustModelBonesForRender(pass, snapshots);
		var state = pass.renderState();
		if (!state.hasGeckolibData(FUSE)) return;
		var fuse = state.getGeckolibData(FUSE);
		snapshots.ifPresent("fuse", bone -> {
			bone.skipRender(fuse.hidden());
			if (fuse.remaining() < 0) return;
			if (fuse.vertical()) {
				bone.setScaleY(fuse.remaining());
			} else {
				bone.setScaleX(fuse.remaining());
			}
		});
		if (fuse.remaining() == -2) return;
		var motion = state.getGeckolibData(PyroGlowLayer.MOTION);
		// The two-stage animation owns the body and fuse. Its burn track acts on the parent.
		boolean twoStage = fuse.remaining() < 0;
		snapshots.ifPresent(twoStage ? "root" : "body", bone -> bone.setTranslation(motion.x(), 0, motion.z())
				.setRotation(motion.pitch(), 0, motion.roll())
				.setScale(motion.scale(), motion.scale(), motion.scale()));
		if (twoStage) return;
		float kick = motion.kick();
		snapshots.ifPresent("root", bone -> bone.setTranslateY(-0.45F * kick)
				.setScale(1 + 0.06F * kick, 1 - 0.13F * kick, 1 + 0.06F * kick));
	}

	@Override
	public RenderType getRenderType(State state, Identifier texture) {
		return state.hasGeckolibData(PREVIEW) ? RenderTypes.entityTranslucent(texture) : super.getRenderType(state, texture);
	}

	@Override
	protected void applyRotations(RenderPassInfo<State> pass, PoseStack poses, float yaw) {
		Pose pose = pass.renderState().getGeckolibData(POSE);
		poses.translate(0, pose.pivot, 0);
		poses.mulPose(pose.rotation);
		poses.translate(0, -pose.pivot, pose.offset);
		poses.scale(pose.scale, pose.scale, pose.scale);
	}

	private record Fuse(boolean vertical, boolean hidden, float remaining) {}

	private record Pose(double pivot, double offset, float scale, Quaternionf rotation) {}
}
