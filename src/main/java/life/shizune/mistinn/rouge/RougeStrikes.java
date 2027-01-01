package life.shizune.mistinn.rouge;

import static life.shizune.mistinn.wits.Strike.all;
import static life.shizune.mistinn.wits.Strike.both;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import life.shizune.mistinn.wits.Strike.Fall;
import life.shizune.mistinn.wits.Strike.Hard;
import life.shizune.mistinn.wits.Strike.Swing;

/** Which parts of the rougeveil strike in each of its moves, from when until when, and how hard. */
final class RougeStrikes {
	private static final Hard MUZZLE = new Hard("head", 0.0F, 9.3F, 13.2F, 0.95F);
	private static final Hard CHEEK = new Hard("head", 0.0F, 9.7F, 11.2F, 1.1F);
	private static final Hard CHIN = new Hard("jaw", 0.0F, 8.9F, 12.4F, 0.85F);
	private static final Hard[] BITES = {MUZZLE, CHEEK, CHIN};
	private static final Hard TOES = new Hard("digit2_l", 2.5F, 0.4F, 5.6F, 1.0F);
	private static final Hard OUTER_TOES = new Hard("digit4_l", 3.3F, 0.4F, 5.4F, 1.0F);
	private static final Hard PALM = new Hard("hoof1_l", 2.7F, 0.6F, 4.4F, 1.2F);
	private static final Hard FORE = new Hard("fore_l", 2.9F, 2.0F, 2.4F, 1.1F);
	private static final Hard[] PAW = {TOES, OUTER_TOES, PALM, FORE};
	private static final Hard[] PAWS = both(PAW);
	private static final Hard BREAST = new Hard("chest", 0.0F, 4.2F, 3.4F, 2.0F);
	private static final Hard SHOULDER = new Hard("arm_l", 2.6F, 4.2F, 2.4F, 1.3F);
	private static final Hard FLANK = new Hard("back1", 0.0F, 4.2F, -1.0F, 1.9F);
	private static final Hard HIP = new Hard("pelvis", 0.0F, 4.2F, -5.0F, 2.0F);
	private static final Hard[] TAIL = {new Hard("tail4", 0.0F, 3.6F, -10.8F, 1.2F), new Hard("tail6", 0.0F, 3.0F, -13.5F, 1.2F), new Hard("tail8", 0.0F, 3.6F, -16.2F, 1.3F),
		new Hard("plume5b", 0.0F, 7.2F, -18.9F, 1.3F), new Hard("plume3b", -1.5F, 6.6F, -19.2F, 1.2F), new Hard("plume7b", 1.5F, 6.6F, -19.2F, 1.2F), new Hard("plume2b", -2.6F, 4.7F, -19.6F, 1.2F),
		new Hard("plume8b", 2.6F, 4.7F, -19.6F, 1.2F), new Hard("plume1b", -3.0F, 5.3F, -18.6F, 1.2F), new Hard("plume9b", 3.0F, 5.3F, -18.6F, 1.2F)};

	private static final Map<RougeMove, List<Swing>> SWINGS = new EnumMap<>(RougeMove.class);
	private static final Map<RougeMove, List<Fall>> FALLS = new EnumMap<>(RougeMove.class);

	static {
		swings(RougeMove.BITE, new Swing(0.68F, 0.92F, 14.0F, 0.7F, 0.15F, BITES));
		swings(RougeMove.CLAW_LEFT, new Swing(0.68F, 1.04F, 13.0F, 1.1F, 0.2F, PAW));
		swings(RougeMove.TWICE_LEFT, new Swing(0.70F, 1.04F, 10.0F, 0.4F, 0.1F, PAW), new Swing(1.60F, 1.94F, 15.0F, 1.2F, 0.25F, others(PAW)));
		swings(RougeMove.LUNGE, new Swing(1.15F, 1.85F, 17.0F, 1.5F, 0.4F, all(BITES, new Hard[] {BREAST, SHOULDER, SHOULDER.other()})));
		swings(RougeMove.COIL_LEFT, new Swing(1.20F, 2.10F, 15.0F, 1.0F, 0.3F, all(BITES, new Hard[] {BREAST, SHOULDER, SHOULDER.other()})),
			new Swing(1.60F, 3.20F, 13.0F, 1.3F, 0.35F, all(new Hard[] {FLANK, HIP}, TAIL)));
		swings(RougeMove.SWEEP_LEFT, new Swing(1.20F, 2.10F, 15.0F, 1.5F, 0.35F, TAIL));
		swings(RougeMove.LASH, new Swing(1.26F, 1.52F, 18.0F, 0.7F, 0.3F, TAIL));
		swings(RougeMove.POUNCE, new Swing(1.46F, 1.80F, 19.0F, 0.9F, 0.25F, all(BITES, PAWS, new Hard[] {BREAST})));
		falls(RougeMove.LASH, new Fall(1.44F, 5.0F, 10.0F, TAIL[3]));
		falls(RougeMove.POUNCE, new Fall(1.72F, 3.8F, 9.0F, BREAST));
	}

	private RougeStrikes() {
	}

	private static Hard[] others(final Hard... left) {
		return Stream.of(left).map(Hard::other).toArray(Hard[]::new);
	}

	private static void swings(final RougeMove move, final Swing... swings) {
		SWINGS.put(move, List.of(swings));
		if (move.other() != move) {
			SWINGS.put(move.other(), Stream.of(swings).map(Swing::other).toList());
		}
	}

	private static void falls(final RougeMove move, final Fall... falls) {
		FALLS.put(move, List.of(falls));
	}

	static List<Swing> swings(final RougeMove move) {
		return SWINGS.getOrDefault(move, List.of());
	}

	static List<Fall> falls(final RougeMove move) {
		return FALLS.getOrDefault(move, List.of());
	}
}
