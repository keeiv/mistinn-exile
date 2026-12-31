package life.shizune.mistinn.dawn;

import static life.shizune.mistinn.wits.Strike.all;
import static life.shizune.mistinn.wits.Strike.both;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import life.shizune.mistinn.wits.Strike.Fall;
import life.shizune.mistinn.wits.Strike.Hard;
import life.shizune.mistinn.wits.Strike.Swing;

/** Which parts of the dawnmane strike in each of its moves, from when until when, and how hard. */
final class DawnStrikes {
	private static final Hard MUZZLE = new Hard("head", 0.0F, 5.7F, 12.9F, 0.95F);
	private static final Hard CHEEK = new Hard("head", 0.0F, 5.9F, 10.9F, 1.2F);
	private static final Hard CHIN = new Hard("jaw", 0.0F, 4.8F, 12.2F, 0.9F);
	private static final Hard BROW = new Hard("head", 0.0F, 7.6F, 9.6F, 1.2F);
	private static final Hard[] BITES = {MUZZLE, CHEEK, CHIN};
	private static final Hard RING_LOW = new Hard("head", 2.2F, 8.6F, 7.6F, 1.0F);
	private static final Hard RING_SIDE = new Hard("head", 3.1F, 10.3F, 6.1F, 1.0F);
	private static final Hard RING_TOP = new Hard("head", 1.4F, 12.2F, 4.7F, 0.9F);
	private static final Hard[] RING = both(RING_LOW, RING_SIDE, RING_TOP);
	private static final Hard TOES = new Hard("digit2_l", 2.9F, 0.6F, 6.3F, 1.05F);
	private static final Hard OUTER_TOES = new Hard("digit4_l", 4.2F, 0.6F, 6.1F, 1.05F);
	private static final Hard PALM = new Hard("hoof1_l", 3.25F, 0.7F, 4.0F, 1.3F);
	private static final Hard FORE = new Hard("fore_l", 3.4F, 2.8F, 2.8F, 1.3F);
	private static final Hard ELBOW = new Hard("fore_l", 4.7F, 4.6F, -0.2F, 0.9F);
	private static final Hard[] PAW = {TOES, OUTER_TOES, PALM, FORE};
	private static final Hard[] ARM = {TOES, OUTER_TOES, PALM, FORE, ELBOW};
	private static final Hard[] PAWS = both(PAW);
	private static final Hard BREAST = new Hard("chest", 0.0F, 5.0F, 3.2F, 2.3F);
	private static final Hard UNDER = new Hard("back1", 0.0F, 5.0F, -0.6F, 2.0F);
	private static final Hard SHOULDER = new Hard("arm_l", 3.6F, 5.8F, 3.0F, 1.5F);
	private static final Hard[] TAIL = {new Hard("tail5", 0.0F, 5.6F, -9.7F, 1.1F), new Hard("tail7", 0.0F, 6.4F, -11.6F, 1.1F), new Hard("tail9", 0.0F, 7.8F, -13.1F, 1.1F),
		new Hard("tail11", 0.0F, 9.6F, -14.0F, 1.2F), new Hard("blade", 0.0F, 11.4F, -14.2F, 1.5F), new Hard("blade", 0.0F, 13.4F, -13.5F, 1.4F), new Hard("blade", 0.0F, 14.5F, -11.2F, 1.1F)};
	/** All of it that is about its middle, for whoever stands close when its plate is thrown open. */
	private static final Hard[] ROUND = all(new Hard[] {new Hard("chest", 0.0F, 4.2F, 2.6F, 3.4F), new Hard("back1", 0.0F, 4.2F, -0.8F, 3.2F), new Hard("pelvis", 0.0F, 3.6F, -4.4F, 3.0F),
		new Hard("neck3", 0.0F, 5.4F, 6.0F, 2.4F)}, both(new Hard("arm_l", 3.9F, 3.6F, 2.8F, 2.4F), new Hard("thigh_l", 3.2F, 3.0F, -3.8F, 2.4F)));

	private static final Map<DawnMove, List<Swing>> SWINGS = new EnumMap<>(DawnMove.class);
	private static final Map<DawnMove, List<Fall>> FALLS = new EnumMap<>(DawnMove.class);

	static {
		swings(DawnMove.BITE, new Swing(0.62F, 0.86F, 15.0F, 0.8F, 0.15F, BITES));
		swings(DawnMove.TEAR_LEFT, new Swing(0.68F, 0.88F, 12.0F, 0.1F, 0.05F, BITES), new Swing(1.06F, 1.36F, 13.0F, 1.5F, 0.5F, BITES));
		swings(DawnMove.CLAW_LEFT, new Swing(0.50F, 0.86F, 14.0F, 1.2F, 0.2F, ARM));
		swings(DawnMove.CLAWS_LEFT, new Swing(0.58F, 0.92F, 11.0F, 0.6F, 0.1F, ARM), new Swing(1.12F, 1.46F, 11.0F, 0.6F, 0.1F, others(ARM)), new Swing(1.66F, 2.02F, 15.0F, 1.4F, 0.3F, ARM));
		swings(DawnMove.SMASH, new Swing(1.24F, 1.48F, 22.0F, 0.6F, 0.1F, PAWS));
		swings(DawnMove.HOOK, new Swing(0.98F, 1.36F, 18.0F, 0.6F, 1.1F, all(RING, new Hard[] {BROW, MUZZLE})));
		swings(DawnMove.PASS_LEFT, new Swing(0.70F, 1.16F, 16.0F, 1.1F, 0.3F, all(ARM, new Hard[] {SHOULDER, CHEEK})));
		swings(DawnMove.POUNCE, new Swing(1.16F, 1.68F, 21.0F, 0.9F, 0.2F, all(PAWS, new Hard[] {BREAST, CHIN})));
		swings(DawnMove.RUSH, new Swing(1.05F, 2.40F, 19.0F, 1.8F, 0.45F, all(RING, new Hard[] {BROW, MUZZLE, BREAST, SHOULDER, SHOULDER.other(), TOES, TOES.other()})),
			new Swing(2.50F, 3.20F, 16.0F, 1.4F, 0.3F, TAIL));
		swings(DawnMove.SICKLE_LEFT, new Swing(0.96F, 1.90F, 18.0F, 1.6F, 0.35F, TAIL));
		swings(DawnMove.SICKLE_DOWN, new Swing(1.10F, 1.36F, 20.0F, 0.7F, 0.3F, TAIL));
		swings(DawnMove.FLARE, new Swing(1.12F, 1.42F, 13.0F, 1.5F, 0.45F, ROUND));
		swings(DawnMove.RETURN, new Swing(DawnLight.GOES, 1.24F, 17.0F, 1.2F, 0.5F, all(PAWS, RING, new Hard[] {BROW, MUZZLE, BREAST, UNDER, SHOULDER, SHOULDER.other()})));
		swings(DawnMove.TREAD, new Swing(0.60F, 1.76F, 17.0F, 0.3F, 0.2F, all(BITES, RING, new Hard[] {TOES, TOES.other()})));
		swings(DawnMove.PLUNGE, new Swing(0.28F, 0.92F, 22.0F, 1.0F, 0.2F, all(PAWS, new Hard[] {BREAST, CHIN})));
		swings(DawnMove.DAYBREAK, new Swing(0.60F, 1.20F, 28.0F, 1.2F, 0.4F, all(PAWS, new Hard[] {BREAST, UNDER, CHIN})));
		falls(DawnMove.SMASH, new Fall(1.43F, 7.5F, 13.0F, BREAST));
		falls(DawnMove.POUNCE, new Fall(1.62F, 6.0F, 11.0F, BREAST));
		falls(DawnMove.SICKLE_DOWN, new Fall(1.30F, 4.8F, 10.0F, TAIL[3]));
		falls(DawnMove.PLUNGE, new Fall(0.85F, 8.0F, 14.0F, BREAST));
		falls(DawnMove.DAYBREAK, new Fall(1.15F, 15.0F, 24.0F, BREAST));
	}

	private DawnStrikes() {
	}

	private static Hard[] others(final Hard... left) {
		return Stream.of(left).map(Hard::other).toArray(Hard[]::new);
	}

	private static void swings(final DawnMove move, final Swing... swings) {
		SWINGS.put(move, List.of(swings));
		if (move.other() != move) {
			SWINGS.put(move.other(), Stream.of(swings).map(Swing::other).toList());
		}
	}

	private static void falls(final DawnMove move, final Fall... falls) {
		FALLS.put(move, List.of(falls));
		if (move.other() != move) {
			FALLS.put(move.other(), Stream.of(falls).map(Fall::other).toList());
		}
	}

	static List<Swing> swings(final DawnMove move) {
		return SWINGS.getOrDefault(move, List.of());
	}

	static List<Fall> falls(final DawnMove move) {
		return FALLS.getOrDefault(move, List.of());
	}
}
