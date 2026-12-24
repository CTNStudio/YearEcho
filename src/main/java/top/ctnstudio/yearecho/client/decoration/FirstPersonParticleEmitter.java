package top.ctnstudio.yearecho.client.decoration;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

class FirstPersonParticleEmitter {
	final Item item;
	private final RandomSource random = RandomSource.create();
	private final Vector3f previous = new Vector3f();
	private final List<Spark> sparks = new ArrayList<>();
	private int idle;
	private boolean emitted;

	FirstPersonParticleEmitter(Item item) {
		this.item = item;
	}

	boolean tick() {
		emitted = false;
		sparks.removeIf(Spark::advance);
		return ++idle > 2;
	}

	void render(SubmitNodeCollector buffers, Vector3f tip, float size, boolean sparkler, boolean incense) {
		idle = 0;
		if (!emitted) {
			if (tip.distanceSquared(previous) > 0.09F) {
				sparks.clear();
			}
			previous.set(tip);
			int count = sparkler ? 4 : 1;
			for (int i = 0; i < count; i++) {
				float speed = sparkler ? 0.031F : 0.008F;
				var drift = new Vector3f(random.nextFloat() - 0.5F, random.nextFloat() - (sparkler ? 0.5F : 0), 0).mul(speed);
				sparks.add(new Spark(new Vector3f(tip), drift, incense ? 10 : 6));
			}
			emitted = true;
		}
		FirstPersonParticleRenderer.fireViewSpace(buffers, tip, incense ? size * 0.28F : size, 0.95F);
		for (var spark : sparks) {
			FirstPersonParticleRenderer.fireViewSpace(buffers, spark.position, size * 0.24F, spark.life * 0.08F);
		}
	}

	private static class Spark {
		private final Vector3f position;
		private final Vector3f velocity;
		private int life;

		Spark(Vector3f position, Vector3f velocity, int life) {
			this.position = position;
			this.velocity = velocity;
			this.life = life;
		}

		boolean advance() {
			position.add(velocity);
			velocity.mul(0.92F);
			return --life == 0;
		}
	}
}
