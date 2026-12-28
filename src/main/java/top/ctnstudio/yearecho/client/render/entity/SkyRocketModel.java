package top.ctnstudio.yearecho.client.render.entity;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.core.animation.AnimationState;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.client.render.geo.SimpleGeoModel;
import top.ctnstudio.yearecho.common.resource.ModGeoResources;
import top.ctnstudio.yearecho.world.entity.firework.FireworkTubeEntity;

/** 小希 Xiris 的窜天猴模型。两段动画仅绕杆底 Z 轴旋转，引线保持原长。 */
public class SkyRocketModel extends SimpleGeoModel<FireworkTubeEntity> {
	private static final Vec3 SPARK = new Vec3(2.15 / 16, 8.15 / 16, 0);
	private static final Map<FireworkTubeEntity, Vec3> ANCHORS = new WeakHashMap<>();

	SkyRocketModel() {
		super(ModGeoResources.model("sky_rocket"), ModGeoResources.texture("sky_rocket"),
				YearEcho.id("animations/sky_rocket.animation.json"));
	}

	/** 取最近渲染帧的 fuse.spark，未进入视野时沿用原稿坐标。 */
	public static Vec3 spark(FireworkTubeEntity tube) {
		return ANCHORS.getOrDefault(tube, SPARK);
	}

	@Override
	public void setCustomAnimations(FireworkTubeEntity tube, long id, AnimationState<FireworkTubeEntity> state) {
		float angle = getBone("root").orElseThrow().getRotZ();
		ANCHORS.put(tube, SPARK.zRot(-angle));
	}
}
