package life.shizune.mistinn.star;

import static life.shizune.mistinn.wits.Strike.all;
import static life.shizune.mistinn.wits.Strike.both;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import life.shizune.mistinn.wits.Strike.Fall;
import life.shizune.mistinn.wits.Strike.Hard;
import life.shizune.mistinn.wits.Strike.Swing;

/** Which parts of the starwake strike in each of its moves, from when until when, and how hard. */
final class StarStrikes {
	private static final Hard BEAK = new Hard("head", 0.0F, 7.0F, 14.9F, 0.95F);
	private static final Hard BROW = new Hard("head", 0.0F, 7.4F, 12.4F, 1.15F);
	private static final Hard CHIN = new Hard("jaw", 0.0F, 6.4F, 13.4F, 0.9F);
	private static final Hard[] BITES = {BEAK, BROW, CHIN};
	private static final Hard BREAST = new Hard("chest", 0.0F, 4.7F, 3.8F, 1.9F);
	private static final Hard THROAT = new Hard("neck3", 0.0F, 5.9F, 7.2F, 1.3F);
	/** All that goes before it as it goes along the ground. */
	private static final Hard[] BOWS = {BEAK, BROW, CHIN, THROAT, BREAST};
	private static final Hard HAND = new Hard("wing3_l", 4.9F, 11.9F, 7.6F, 1.0F);
	private static final Hard[] BLADES = {new Hard("lance1a_l", 5.0F, 13.8F, 2.6F, 1.0F), new Hard("lance1b_l", 5.4F, 15.6F, -1.2F, 1.0F), new Hard("lance1b_l", 5.9F, 17.2F, -5.4F, 1.0F),
		new Hard("lance2a_l", 5.2F, 13.2F, 0.4F, 1.05F), new Hard("lance2b_l", 6.0F, 14.0F, -4.2F, 1.05F), new Hard("lance2b_l", 6.6F, 14.4F, -7.2F, 1.0F),
			new Hard("lance2b_l", 7.1F, 14.5F, -10.0F, 1.0F),
		new Hard("lance3a_l", 5.2F, 12.4F, -0.4F, 1.0F), new Hard("lance3b_l", 6.1F, 12.0F, -4.0F, 1.0F), new Hard("lance3b_l", 7.2F, 11.0F, -8.2F, 1.0F)};
	private static final Hard[] ARM = all(new Hard[] {HAND}, BLADES);
	private static final Hard[] PAW = {new Hard("digit2_l", 2.55F, 0.4F, 5.4F, 1.0F), new Hard("digit3_l", 3.1F, 0.4F, 5.2F, 1.0F), new Hard("hoof1_l", 2.55F, 0.6F, 4.2F, 1.2F),
		new Hard("fore_l", 2.7F, 2.2F, 2.4F, 1.1F)};
	private static final Hard[] TAIL = {new Hard("tail4", 0.0F, 4.5F, -11.0F, 1.2F), new Hard("tail6", 0.0F, 4.0F, -14.0F, 1.1F), new Hard("tail8", 0.0F, 4.1F, -16.9F, 1.1F),
		new Hard("veil2", 0.0F, 2.8F, -19.4F, 1.2F), new Hard("veil3", 0.0F, 2.1F, -22.4F, 1.2F), new Hard("needle2", 0.0F, 5.3F, -21.6F, 0.8F)};

	private static final Map<StarMove, List<Swing>> SWINGS = new EnumMap<>(StarMove.class);
	private static final Map<StarMove, List<Fall>> FALLS = new EnumMap<>(StarMove.class);

	static {
		swings(StarMove.STAB_LEFT, new Swing(0.76F, 0.96F, 17.0F, 0.9F, 0.2F, ARM));
		swings(StarMove.HELD_LEFT, new Swing(1.48F, 1.68F, 18.0F, 0.9F, 0.2F, ARM));
		swings(StarMove.TWICE_LEFT, new Swing(0.76F, 0.96F, 12.0F, 0.4F, 0.1F, ARM), new Swing(1.38F, 1.58F, 16.0F, 1.1F, 0.25F, others(ARM)));
		swings(StarMove.SWATHE_LEFT, new Swing(1.02F, 1.48F, 16.0F, 1.4F, 0.3F, ARM));
		swings(StarMove.DRAWN_LEFT, new Swing(1.68F, 2.14F, 17.0F, 1.4F, 0.3F, ARM));
		swings(StarMove.BITE, new Swing(0.68F, 0.92F, 15.0F, 0.7F, 0.15F, BITES));
		swings(StarMove.RAKE_LEFT, new Swing(0.72F, 1.04F, 11.0F, 0.3F, 0.1F, PAW), new Swing(1.30F, 1.64F, 15.0F, 1.1F, 0.25F, others(PAW)));
		swings(StarMove.TAIL_LEFT, new Swing(1.20F, 2.10F, 15.0F, 1.4F, 0.35F, TAIL));
		swings(StarMove.CRUSH, new Swing(1.32F, 1.52F, 18.0F, 0.8F, 0.2F, both(ARM)));
		falls(StarMove.CRUSH, new Fall(1.46F, 5.0F, 10.0F, BREAST));
		swings(StarMove.LOOM, new Swing(2.14F, 2.34F, 20.0F, 0.9F, 0.25F, both(ARM)));
		falls(StarMove.LOOM, new Fall(2.28F, 5.5F, 11.0F, BREAST));
		swings(StarMove.BURST, new Swing(1.08F, 1.75F, 19.0F, 1.6F, 0.45F, BOWS));
		swings(StarMove.PASS, new Swing(0.72F, 1.30F, 18.0F, 1.7F, 0.5F, BOWS));
		swings(StarMove.CUT, new Swing(1.66F, 2.23F, 20.0F, 1.7F, 0.5F, BOWS));
		swings(StarMove.SHEAR_LEFT, new Swing(0.72F, 1.45F, 16.0F, 1.5F, 0.35F, ARM));
		swings(StarMove.DROP, new Swing(1.06F, 1.30F, 20.0F, 0.9F, 0.25F, both(ARM)));
		falls(StarMove.DROP, new Fall(1.22F, 6.0F, 12.0F, BREAST));
		swings(StarMove.COMET, new Swing(0.42F, 0.72F, 26.0F, 1.8F, 0.6F, BOWS));
		falls(StarMove.COMET, new Fall(0.62F, 10.0F, 26.0F, BREAST));
	}

	private StarStrikes() {
	}

	private static Hard[] others(final Hard... left) {
		return Stream.of(left).map(Hard::other).toArray(Hard[]::new);
	}

	private static void swings(final StarMove move, final Swing... swings) {
		SWINGS.put(move, List.of(swings));
		if (move.other() != move) {
			SWINGS.put(move.other(), Stream.of(swings).map(Swing::other).toList());
		}
	}

	private static void falls(final StarMove move, final Fall... falls) {
		FALLS.put(move, List.of(falls));
	}

	static List<Swing> swings(final StarMove move) {
		return SWINGS.getOrDefault(move, List.of());
	}

	static List<Fall> falls(final StarMove move) {
		return FALLS.getOrDefault(move, List.of());
	}
}
