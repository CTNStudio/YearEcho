package top.ctnstudio.yearecho.client.render.entity;

import top.ctnstudio.yearecho.client.decoration.PyroMotion;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animation.AnimationState;
import top.ctnstudio.yearecho.client.render.geo.SimpleGeoModel;
import top.ctnstudio.yearecho.world.entity.firework.FireworkCarrierEntity;

class FuseGeoModel<T extends FireworkCarrierEntity & GeoEntity> extends SimpleGeoModel<T> {
	FuseGeoModel(String name) {
		super(name);
	}

	@Override
	public void setCustomAnimations(T entity, long instanceId, AnimationState<T> state) {
		PyroGlowLayer.animate(getBone("body").orElseThrow(), getBone("root").orElseThrow(),
				PyroMotion.sample(entity, state.getPartialTick()));
		var fuse = getBone("fuse").orElseThrow();
		fuse.setHidden(entity.shouldHideFuse());
		fuse.setScaleX(entity.fuseRemainingRatio(state.getPartialTick()));
	}
}
