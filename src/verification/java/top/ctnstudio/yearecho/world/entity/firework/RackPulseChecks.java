package top.ctnstudio.yearecho.world.entity.firework;

import java.util.HashSet;
import java.util.UUID;

public final class RackPulseChecks {
	public static void main(String[] args) {
		var pulses = new RackPulse();
		var first = new Activation(1, 5);
		var second = new Activation(1, 6);
		var repeated = new Activation(1, 5);
		UUID signal = pulses.id(first);
		var identities = new HashSet<UUID>();
		for (int i = 0; i < 3; i++) {
			identities.add(pulses.id(first));
		}
		if (identities.size() != 1 || !identities.contains(signal)) throw new AssertionError();
		if (signal.equals(pulses.id(repeated))) throw new AssertionError("Repeated pulse merged");
		if (pulses.id(repeated).equals(pulses.id(second))) throw new AssertionError("Different circuits merged");
	}

	private record Activation(int tick, int source) {}
}
