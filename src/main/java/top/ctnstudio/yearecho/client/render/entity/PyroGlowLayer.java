package top.ctnstudio.yearecho.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;
import top.ctnstudio.yearecho.client.decoration.PyroMotion;
import top.ctnstudio.yearecho.world.entity.firework.RocketChairEntity;

final class PyroGlowLayer<T extends Entity & GeoEntity> extends GeoRenderLayer<T> {
	PyroGlowLayer(GeoRenderer<T> renderer) {
		super(renderer);
	}

	static void animate(GeoBone body, GeoBone root, PyroMotion motion) {
		body.setPosX(motion.x());
		body.setPosZ(motion.z());
		body.setRotX(motion.pitch());
		body.setRotZ(motion.roll());
		body.setScaleX(motion.scale());
		body.setScaleY(motion.scale());
		body.setScaleZ(motion.scale());
		root.setScaleX(1 + 0.06F * motion.kick());
		root.setScaleY(1 - 0.13F * motion.kick());
		root.setScaleZ(1 + 0.06F * motion.kick());
		root.setPosY(-0.45F * motion.kick());
	}

	@Override
	public void render(PoseStack poses, T entity, BakedGeoModel model, RenderType type, MultiBufferSource buffers,
			VertexConsumer vertices, float partial, int light, int overlay) {
		int color = PyroMotion.sample(entity, partial).glow();
		if (color == 0) return;

		var pass = RenderType.entityTranslucentEmissive(renderer.getTextureLocation(entity));
		var chair = entity instanceof RocketChairEntity ? model.getBone("chair").orElse(null) : null;
		boolean hidden = chair != null && chair.isHidden();
		if (chair != null) {
			chair.setHidden(true);
		}
		try {
			renderer.reRender(model, poses, buffers, entity, pass, buffers.getBuffer(pass), partial, LightTexture.FULL_BRIGHT,
					OverlayTexture.NO_OVERLAY, (color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F,
					(color & 255) / 255F, (color >>> 24) / 255F);
		} finally {
			if (chair != null) {
				chair.setHidden(hidden);
			}
		}
	}
}
