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
	private int smokeDelay;
	private boolean launched;

	FirstPersonParticleEmitter(Item item) {
		this.item = item;
	}

	boolean tick() {
		emitted = false;
		sparks.removeIf(spark -> spark.advance(launched));
		return ++idle > 2;
	}

	void render(SubmitNodeCollector buffers, Vector3f tip, float size, boolean sparkler, boolean incense) {
		idle = 0;
		if (!emitted) {
			emit(tip, sparkler, incense);
			emitted = true;
		}
		var texture = incense ? FirstPersonParticleRenderer.FIRE
				: sparkler ? FirstPersonParticleRenderer.STAR : FirstPersonParticleRenderer.SPARK;
		FirstPersonParticleRenderer.fireViewSpace(buffers, tip, incense ? size * 0.28F : size, 0.95F, texture, 0xffffff);
		for (var spark : sparks) {
			FirstPersonParticleRenderer.fireViewSpace(buffers, spark.position, size * (incense ? 0.36F : 0.24F),
					spark.life * (incense ? 0.035F : 0.08F), texture, incense ? 0x999999 : 0xffffff);
		}
	}

	private void emit(Vector3f tip, boolean sparkler, boolean incense) {
		if (tip.distanceSquared(previous) > 0.09F) {
			sparks.clear();
		}
		previous.set(tip);
		if (incense) {
			if (--smokeDelay <= 0) {
				sparks.add(new Spark(new Vector3f(tip), new Vector3f(0, 0.012F, 0), 13));
				smokeDelay = 10;
			}
			return;
		}
		for (int i = 0; i < (sparkler ? 4 : 1); i++) {
			var drift = new Vector3f(random.nextFloat() - 0.5F, random.nextFloat() - (sparkler ? 0.5F : 0), 0);
			sparks.add(new Spark(new Vector3f(tip), drift.mul(sparkler ? 0.031F : 0.008F), 6));
		}
	}

	boolean renderLaunch(SubmitNodeCollector buffers, Vector3f tip) {
		idle = 0;
		if (!launched) {
			for (int i = 0; i < 9; i++) {
				var velocity = new Vector3f(1.2F * random.nextFloat() - 0.6F, 0.3F + 0.7F * random.nextFloat(),
						1.2F * random.nextFloat() - 0.6F).normalize().mul((1.4F + 1.8F * random.nextFloat()) * 0.35F / 20);
				sparks.add(new Spark(new Vector3f(tip), velocity, 3 + random.nextInt(4)));
			}
			launched = true;
		}
		for (var spark : sparks) {
			FirstPersonParticleRenderer.fireViewSpace(buffers, spark.position, 0.028F, Math.min(1, spark.life * 0.4F),
					FirstPersonParticleRenderer.SPARK, spark.life > 3 ? 0xffffff : 0xffd89b);
		}
		return !sparks.isEmpty();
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

		boolean advance(boolean launch) {
			position.add(velocity);
			if (launch) {
				velocity.y -= 2.5F * 0.35F / 400;
			}
			velocity.mul(launch ? 0.875F : 0.92F);
			return --life == 0;
		}
	}
}
