package top.ctnstudio.yearecho.client.render.entity;

import top.ctnstudio.yearecho.client.render.entity.PileUv;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public final class PileUv {
	interface Vertex {
		void put(float east, float up, float south, float texU, float texV, int axis, int sign);
	}

	static void box(Vertex out, float east, float up, float south, float width, float height, float depth) {
		for (int sign = -1; sign <= 1; sign += 2) {
			face(out, 0, sign, sign < 0 ? east : east + width, south, up, depth, height);
			face(out, 1, sign, sign < 0 ? up : up + height, east, south, width, depth);
			face(out, 2, sign, sign < 0 ? south : south + depth, east, up, width, height);
		}
	}

	private static void face(Vertex out, int axis, int sign, float plane, float startU, float startV, float spanU, float spanV) {
		float anchorV = axis == 1 ? -8 : 0;
		for (float left = startU; left < startU + spanU;) {
			float originU = (float) Math.floor((left + 8) / 16) * 16 - 8;
			float right = Math.min(originU + 16, startU + spanU);
			for (float bottom = startV; bottom < startV + spanV;) {
				float originV = (float) Math.floor((bottom - anchorV) / 16) * 16 + anchorV;
				float top = Math.min(originV + 16, startV + spanV);
				emitQuad(out, axis, sign, plane, left, right, bottom, top, originU, originV);
				bottom = top;
			}
			left = right;
		}
	}

	private static void emitQuad(Vertex out, int axis, int sign, float plane, float left, float right,
			float bottom, float top, float originU, float originV) {
		boolean forward = (axis == 2) == (sign > 0);
		boolean flipU = axis == 0 && sign > 0 || axis == 2 && sign < 0;
		boolean flipV = axis != 1 || sign < 0;
		for (int vertex = 0; vertex < 4; vertex++) {
			int corner = forward ? vertex : (4 - vertex) % 4;
			float horizontal = corner == 1 || corner == 2 ? right : left;
			float vertical = corner >= 2 ? top : bottom;
			float texU = (horizontal - originU) / 16;
			float texV = (vertical - originV) / 16;
			out.put(axis == 0 ? plane : horizontal, axis == 1 ? plane : vertical,
					axis == 2 ? plane : axis == 0 ? horizontal : vertical,
					flipU ? 1 - texU : texU, flipV ? 1 - texV : texV, axis, sign);
		}
	}
	public static void grain(BlockState material, PoseStack poses, SubmitNodeCollector collector, int light, float size) {
		var client = Minecraft.getInstance();
		var sprite = client.getModelManager().getBlockStateModelSet().getParticleMaterial(material, client.level, BlockPos.ZERO).sprite();
		collector.submitCustomGeometry(poses, RenderTypes.entitySolid(sprite.atlasLocation()), (pose, buffer) -> {
			var vertices = new PileVertices(pose, buffer, sprite, light);
			PileUv.box(vertices, -size/2, -size/2, -size/2, size, size, size);
		});
	}
}
