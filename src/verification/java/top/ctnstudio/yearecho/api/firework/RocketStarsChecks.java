package top.ctnstudio.yearecho.api.firework;

import java.util.List;

public final class RocketStarsChecks {
	public static void main(String[] args) {
		var first = new RocketStars.Star(2, List.of(1, 2, 3), List.of(4, 5), true, true);
		var extra = new RocketStars.Star(4, List.of(7, 8, 9, 10), List.of(11, 12, 13), false, true);
		var stars = new RocketStars(List.of(first, extra));
		var a = new FireworkProgram.Shot(FireworkProgram.Shape.STAR, 1, 2, 4, true, true, 1, 10, 10, 96, 40,
				FireworkProgram.Trigger.TIMER, FireworkProgram.Action.BLOOM, 0).withStars(stars);
		var b = FireworkProgram.Shot.festival().withoutStars();
		var c = FireworkProgram.Shot.festival().withStars(new RocketStars(List.of(extra)));
		var program = new FireworkProgram(16, 20, List.of(a, b, c, a, b, c));
		var saved = FireworkProgram.decode(program.encode());
		if (!program.equals(saved) || !first.equals(first.edited(saved.shot(3)))) throw new AssertionError();
		if (!saved.shot(1).starless() || !saved.shot(4).stars().entries().isEmpty()) throw new AssertionError();
		var change = new FireworkProgram.Shot(FireworkProgram.Shape.STAR, 14, 2, 15, true, true, 1, 10, 10, 96, 40,
				FireworkProgram.Trigger.TIMER, FireworkProgram.Action.BLOOM, 0).editedFrom(a);
		var edited = first.edited(change);
		if (!edited.colors().equals(List.of(14, 2, 3)) || !edited.fade().equals(List.of(15, 5))
				|| !change.stars().entries().get(1).equals(extra) || !saved.shot(3).equals(a)) throw new AssertionError();
		String legacy = "v1;16;20;" + FireworkProgram.Shot.festival().encode();
		if (FireworkProgram.decode(legacy) == null || FireworkProgram.decode(legacy + ",,7:a:b") != null
				|| FireworkProgram.decode(legacy + ",!,1:a:b") != null) throw new AssertionError();
		var mixed = new FireworkProgram(16, 20, List.of(b, a, c, c, b, change));
		if (!mixed.equals(FireworkProgram.decode(mixed.encode()))) throw new AssertionError();
		System.out.println("Mixed six-shot round trip: " + mixed.encode().length());
	}
}
