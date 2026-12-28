package top.ctnstudio.yearecho.client.render.entity;

import top.ctnstudio.yearecho.world.entity.firework.FireworkTubeEntity;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animation.AnimationState;
import top.ctnstudio.yearecho.client.render.geo.SimpleGeoModel;
import top.ctnstudio.yearecho.world.entity.firework.FireworkCarrierEntity;

class FuseGeoModel<T extends FireworkCarrierEntity & GeoEntity> extends SimpleGeoModel<T> {
	FuseGeoModel(String name) {
		super(name);
	}

	@Override
	public void setCustomAnimations(T entity, long instanceId, AnimationState<T> state) {
		if (entity instanceof FireworkTubeEntity tube && tube.isSkyMonkey()) return;
		var fuse = getBone("fuse").orElseThrow();
		fuse.setHidden(entity.shouldHideFuse());
		fuse.setScaleX(entity.fuseRemainingRatio(state.getPartialTick()));
	}
}
