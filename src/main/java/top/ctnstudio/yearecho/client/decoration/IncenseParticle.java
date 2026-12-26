package top.ctnstudio.yearecho.client.decoration;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.FlameParticle;
import net.minecraft.client.particle.ParticleDescription;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SmokeParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

/** Vanilla particles owned by the hand renderer, never enqueued in the world engine. */
class IncenseParticle {
	private static Sprites flames;
	private static Sprites smoke;
	private final SingleQuadParticle particle;
	private final TextureAtlasSprite flameSprite;
	final HumanoidArm arm;
	private Vec3 previous;
	private Vec3 lastTip;

	IncenseParticle(ClientLevel level, HumanoidArm arm, Vec3 tip, boolean rising) {
		this.arm = arm;
		lastTip = tip;
		if (rising) {
			particle = new Smoke(level, tip);
			flameSprite = null;
		} else {
			var sprites = flames.pick(level.getRandom());
			flameSprite = sprites.first();
			particle = (FlameParticle) new FlameParticle.Provider(sprites).createParticle(
					ParticleTypes.FLAME, level, tip.x, tip.y, tip.z, 0, 0, 0);
		}
		particle.scale(rising ? 0.42F : 0.55F);
		previous = tip;
	}

	static void reload(ResourceManager resources) {
		flames = Sprites.load(resources, "flame");
		smoke = Sprites.load(resources, "smoke");
	}

	boolean isFlame() {
		return flameSprite != null;
	}

	boolean advance() {
		previous = particle.getPos();
		particle.tick();
		return !particle.isAlive();
	}

	Vec3 location(Vec3 tip, float partial) {
		if (flameSprite != null) {
			// Translate both interpolation endpoints by the already interpolated hand movement.
			var delta = tip.subtract(lastTip);
			lastTip = tip;
			previous = previous.add(delta);
			var current = particle.getPos().add(delta);
			particle.setPos(current.x, current.y, current.z);
		}
		return previous.lerp(particle.getPos(), partial);
	}

	float halfSize(float partial) {
		return particle.getQuadSize(partial);
	}

	TextureAtlasSprite sprite() {
		return particle instanceof Smoke puff ? puff.texture() : flameSprite;
	}

	int color() {
		return particle instanceof Smoke puff ? puff.tint() : -1;
	}

	int light(float partial) {
		return particle instanceof Smoke puff ? puff.light(partial) : ((FlameParticle) particle).getLightColor(partial);
	}

	private static class Smoke extends SmokeParticle {
		Smoke(ClientLevel level, Vec3 pos) {
			super(level, pos.x, pos.y, pos.z, 0, 0.012, 0, 1, smoke);
			hasPhysics = false;
		}

		TextureAtlasSprite texture() {
			return sprite;
		}

		int tint() {
			return 0xff000000 | (int) (rCol * 255) << 16 | (int) (gCol * 255) << 8 | (int) (bCol * 255);
		}

		int light(float partial) {
			return getLightColor(partial);
		}
	}

	private record Sprites(List<ResourceLocation> names) implements SpriteSet {
		static Sprites load(ResourceManager resources, String name) {
			var path = new ResourceLocation("minecraft", "particles/" + name + ".json");
			try (var reader = resources.openAsReader(path)) {
				return new Sprites(ParticleDescription.fromJson(GsonHelper.parse(reader)).getTextures());
			} catch (IOException error) {
				throw new UncheckedIOException(error);
			}
		}

		public TextureAtlasSprite first() {
			return get(0, 1);
		}

		@Override
		public TextureAtlasSprite get(int index, int max) {
			var atlas = (TextureAtlas) Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES);
			return atlas.getSprite(names.get(index * (names.size() - 1) / max));
		}

		@Override
		public TextureAtlasSprite get(RandomSource random) {
			return get(random.nextInt(names.size()), Math.max(1, names.size() - 1));
		}

		Sprites pick(RandomSource random) {
			return names.size() == 1 ? this : new Sprites(List.of(names.get(random.nextInt(names.size()))));
		}
	}
}
