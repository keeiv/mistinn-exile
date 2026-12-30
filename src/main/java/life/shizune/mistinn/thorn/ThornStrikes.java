package life.shizune.mistinn.thorn;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

/**
 * Which parts of the thorncrown strike in each of its moves, from when until when, and how hard: what {@link ThornBlows}
 * goes by as it strikes, and what its own mind goes through beforehand.
 */
final class ThornStrikes {
	/** The bone that is on the other side of it from this one, or this one if there is but one. */
	static String across(final String bone) {
		String stem = bone.substring(0, bone.length() - 2);
		return bone.endsWith("_l") ? stem + "_r" : bone.endsWith("_r") ? stem + "_l" : bone;
	}

	/** One hard part of it: the bone it is on, where it lies at rest, and how thick it is. */
	record Hard(String bone, float x, float y, float z, float thick) {
		Hard other() {
			return new Hard(across(this.bone), -this.x, this.y, this.z, this.thick);
		}
	}

	/** A stretch of a move, in seconds, while these parts strike: this much harm, and how fast it throws whoever is hit. */
	record Swing(float from, float to, float harm, float throwing, float lifting, Hard... with) {
		Swing other() {
			return new Swing(this.from, this.to, this.harm, this.throwing, this.lifting, Stream.of(this.with).map(Hard::other).toArray(Hard[]::new));
		}
	}

	/** A weight let fall at this moment of a move, on the ground under this part of it: how far it is felt, and how hard. */
	record Fall(float at, float reach, float harm, Hard under) {
		Fall other() {
			return new Fall(this.at, this.reach, this.harm, this.under.other());
		}
	}

	private static final Hard MUZZLE = new Hard("head", 0.0F, 5.2F, 12.3F, 0.95F);
	private static final Hard CHEEK = new Hard("head", 0.0F, 5.3F, 10.7F, 1.15F);
	private static final Hard CHIN = new Hard("jaw", 0.0F, 3.8F, 11.4F, 0.9F);
	private static final Hard BROW = new Hard("head", 0.0F, 6.6F, 9.6F, 1.2F);
	private static final Hard HORN = new Hard("head", 3.2F, 6.6F, 10.4F, 1.0F);
	private static final Hard HORN_TIP = new Hard("head", 3.6F, 6.0F, 12.4F, 0.8F);
	private static final Hard[] BITE = {MUZZLE, CHEEK, CHIN};
	/** The same with its mouth as wide open as it goes, and the water drawn in with whoever is in it. */
	private static final Hard[] GAPE = Stream.of(BITE).map(each -> new Hard(each.bone, each.x, each.y, each.z, each.thick * 1.5F)).toArray(Hard[]::new);
	private static final Hard TOES = new Hard("digit2_l", 2.7F, 0.6F, 6.0F, 1.0F);
	private static final Hard OUTER_TOES = new Hard("digit3_l", 3.4F, 0.6F, 6.0F, 1.0F);
	private static final Hard HOOF = new Hard("hoof1_l", 3.0F, 0.6F, 3.6F, 1.15F);
	private static final Hard FORE = new Hard("fore_l", 3.0F, 2.6F, 2.5F, 1.1F);
	private static final Hard BRACE = new Hard("brace_l", 4.2F, 2.8F, 1.4F, 0.9F);
	private static final Hard[] PAW = {TOES, OUTER_TOES, HOOF, FORE};
	private static final Hard[] ARM = {TOES, OUTER_TOES, HOOF, FORE, BRACE};
	private static final Hard BREAST = new Hard("chest", 0.0F, 4.4F, 3.0F, 2.1F);
	private static final Hard UNDER = new Hard("back1", 0.0F, 4.4F, -0.6F, 1.9F);
	private static final Hard SHOULDER = new Hard("arm_l", 2.9F, 4.8F, 2.8F, 1.2F);
	private static final Hard WOOD = new Hard("bough2_l", 5.4F, 11.4F, 0.4F, 0.9F);
	private static final Hard FIRST_RAY = new Hard("ray1b_l", 7.8F, 14.5F, 2.7F, 0.8F);
	private static final Hard SECOND_RAY = new Hard("ray2b_l", 10.0F, 13.3F, 0.3F, 0.8F);
	private static final Hard THIRD_RAY = new Hard("ray3b_l", 8.5F, 13.0F, -2.9F, 0.8F);
	private static final Hard[] TAIL = {new Hard("tail6", 0.0F, 3.1F, -10.6F, 0.95F), new Hard("tail8", 0.0F, 2.5F, -12.6F, 0.9F), new Hard("tail10", 0.0F, 2.0F, -14.1F, 0.85F),
		new Hard("tail12", 0.0F, 1.6F, -16.0F, 0.9F), new Hard("club", 0.0F, 1.6F, -17.6F, 1.7F), new Hard("club", 0.0F, 1.7F, -19.3F, 1.5F)};
	private static final Hard FIRST_TIP = new Hard("ray1b_l", 8.8F, 16.2F, 3.9F, 0.95F);
	private static final Hard SECOND_TIP = new Hard("ray2b_l", 12.2F, 14.5F, 0.3F, 0.95F);
	/** The two halves of the crown, brought round ahead of it. */
	private static final Hard[] CROWN = both(WOOD, FIRST_RAY, FIRST_TIP, SECOND_RAY, SECOND_TIP, THIRD_RAY);
	/** Its flanks and its belly, for whoever stands close enough in to be pricked by what grows there. */
	private static final Hard[] FLANKS = Stream.concat(Stream.of(new Hard("chest", 0.0F, 3.4F, 2.4F, 2.3F), new Hard("back1", 0.0F, 3.2F, -1.0F, 2.5F), new Hard("pelvis", 0.0F, 3.0F, -4.2F, 2.6F),
		new Hard("tail2", 0.0F, 3.4F, -7.6F, 2.0F)), Stream.of(both(new Hard("thigh_l", 2.6F, 3.0F, -3.4F, 1.9F), new Hard("arm_l", 3.4F, 3.0F, 2.6F, 1.8F)))).toArray(Hard[]::new);
	private static final Hard[] PAWS = both(TOES, OUTER_TOES, HOOF, FORE);

	private static final Map<ThornMove, List<Swing>> SWINGS = new EnumMap<>(ThornMove.class);
	private static final Map<ThornMove, List<Fall>> FALLS = new EnumMap<>(ThornMove.class);

	static {
		swings(ThornMove.SNAP, new Swing(0.64F, 0.92F, 14.0F, 0.8F, 0.15F, BITE));
		swings(ThornMove.SLAM_LEFT, new Swing(1.12F, 1.32F, 18.0F, 0.6F, 0.1F, PAW));
		swings(ThornMove.SLAMS, new Swing(1.62F, 1.86F, 22.0F, 0.6F, 0.1F, PAWS));
		swings(ThornMove.RAKE_LEFT, new Swing(0.72F, 1.12F, 14.0F, 1.4F, 0.25F, ARM));
		swings(ThornMove.GORE, new Swing(1.26F, 1.57F, 17.0F, 0.1F, 0.1F, Stream.concat(Stream.of(CROWN), Stream.of(MUZZLE, BROW)).toArray(Hard[]::new)),
			new Swing(1.58F, 1.88F, 15.0F, 0.6F, 1.05F, MUZZLE, BROW, HORN, HORN.other(), HORN_TIP, HORN_TIP.other(), FIRST_RAY, FIRST_RAY.other()));
		swings(ThornMove.CHARGE, new Swing(1.25F, 3.00F, 18.0F, 1.8F, 0.45F, BROW, MUZZLE, HORN, HORN.other(), HORN_TIP, HORN_TIP.other(), BREAST, SHOULDER, SHOULDER.other(), TOES, TOES.other(),
			FIRST_RAY, FIRST_RAY.other()));
		swings(ThornMove.POUNCE, new Swing(1.34F, 1.84F, 21.0F, 0.9F, 0.2F, Stream.concat(Stream.of(PAWS), Stream.of(BREAST, CHIN)).toArray(Hard[]::new)));
		swings(ThornMove.TAIL_ROUND_LEFT, new Swing(1.02F, 2.00F, 16.0F, 1.6F, 0.35F, TAIL));
		swings(ThornMove.TAIL_DOWN, new Swing(1.24F, 1.48F, 19.0F, 0.7F, 0.3F, TAIL));
		swings(ThornMove.FUNERAL, new Swing(4.44F, 4.92F, 26.0F, 1.2F, 0.4F, Stream.concat(Stream.of(PAWS), Stream.of(BREAST, UNDER, CHIN)).toArray(Hard[]::new)));
		swings(ThornMove.STOOP, new Swing(0.30F, 0.96F, 22.0F, 1.0F, 0.2F, Stream.concat(Stream.of(PAWS), Stream.of(BREAST, CHIN)).toArray(Hard[]::new)));
		swings(ThornMove.SOAR, new Swing(1.02F, 1.90F, 17.0F, 0.3F, 0.2F, Stream.concat(Stream.of(BITE), Stream.of(HORN, HORN.other(), TOES, TOES.other())).toArray(Hard[]::new)));
		swings(ThornMove.BRISTLES, new Swing(0.95F, 1.29F, 10.0F, 0.9F, 0.3F, FLANKS));
		swings(ThornMove.LUNGE, new Swing(0.68F, 1.02F, 17.0F, 0.5F, 0.3F, GAPE));
		swings(ThornMove.SEIZE_LEFT, new Swing(0.66F, 0.94F, 15.0F, 0.2F, 0.1F, BITE), new Swing(1.96F, 2.26F, 12.0F, 1.5F, 0.8F, BITE));
		swings(ThornMove.PIN, new Swing(0.62F, 0.92F, 8.0F, 0.0F, 0.0F, PAW), new Swing(1.42F, 1.68F, 12.0F, 0.1F, 0.0F, others(PAW)), new Swing(2.10F, 2.36F, 12.0F, 0.1F, 0.0F, others(PAW)),
			new Swing(2.80F, 3.10F, 20.0F, 0.6F, 0.2F, others(PAW)));
		falls(ThornMove.SLAM_LEFT, new Fall(1.27F, 5.0F, 9.0F, HOOF));
		falls(ThornMove.SLAMS, new Fall(1.80F, 7.5F, 13.0F, BREAST));
		falls(ThornMove.POUNCE, new Fall(1.78F, 6.5F, 12.0F, BREAST));
		falls(ThornMove.TAIL_DOWN, new Fall(1.42F, 4.6F, 10.0F, TAIL[4]));
		falls(ThornMove.FUNERAL, new Fall(4.86F, 13.0F, 21.0F, BREAST));
		falls(ThornMove.STOOP, new Fall(0.89F, 8.0F, 14.0F, BREAST));
		falls(ThornMove.PIN, new Fall(3.04F, 5.0F, 9.0F, HOOF.other()));
	}

	private ThornStrikes() {
	}

	private static Hard[] both(final Hard... left) {
		return Stream.of(left).flatMap(each -> Stream.of(each, each.other())).toArray(Hard[]::new);
	}

	private static Hard[] others(final Hard... left) {
		return Stream.of(left).map(Hard::other).toArray(Hard[]::new);
	}

	private static void swings(final ThornMove move, final Swing... swings) {
		SWINGS.put(move, List.of(swings));
		if (move.other() != move) {
			SWINGS.put(move.other(), Stream.of(swings).map(Swing::other).toList());
		}
	}

	private static void falls(final ThornMove move, final Fall... falls) {
		FALLS.put(move, List.of(falls));
		if (move.other() != move) {
			FALLS.put(move.other(), Stream.of(falls).map(Fall::other).toList());
		}
	}

	static List<Swing> swings(final ThornMove move) {
		return SWINGS.getOrDefault(move, List.of());
	}

	static List<Fall> falls(final ThornMove move) {
		return FALLS.getOrDefault(move, List.of());
	}

	/** When in a move the first and the last of its blows are, in seconds; null for a move that strikes nobody by itself. */
	static float @Nullable [] when(final ThornMove move) {
		float from = Float.MAX_VALUE;
		float to = 0.0F;
		for (Swing swing : swings(move)) {
			from = Math.min(from, swing.from);
			to = Math.max(to, swing.to);
		}
		for (Fall fall : falls(move)) {
			from = Math.min(from, fall.at);
			to = Math.max(to, fall.at);
		}
		return to == 0.0F ? null : new float[] {from, to};
	}

	/** All the harm there is in a move, for one that takes the whole of it. */
	static float whole(final ThornMove move) {
		float whole = 0.0F;
		for (Swing swing : swings(move)) {
			whole += swing.harm;
		}
		for (Fall fall : falls(move)) {
			whole += fall.harm * 0.7F;
		}
		return whole;
	}
}
