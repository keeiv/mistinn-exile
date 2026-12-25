package life.shizune.mistinn.path;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.boss.Response;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

/**
 * How {@link RustApostle} decides, set down so that it can be checked on paper: every choice here comes from what
 * they have seen of the one they fight ({@link Situation}), what they have learned of them, and a roll of the dice,
 * and from nothing else. They fight as a hunter does. A swing that cannot reach is let pass and answered while the
 * arm is still out; one that can is guarded, rolled from, stepped past or simply walked out of, by what has worked.
 * A move that carries them across the floor is thrown as far as the other stands and no further, and not thrown at
 * all at one it can no longer find; one who keeps them off with a long weapon is gone in on each time it is out.
 * A blow is picked for the distance, for what the other is doing this moment (tending a wound, rolling, out of
 * breath, arm still out), and for how they have answered it before; never the same one twice running, and not the
 * best one every time: the less they see, the more often they read it wrong.
 */
public final class ApostleChoice {
	/** Under this much of their stamina the other cannot roll. */
	public static final float WINDED = 22.0F;
	/** How sure of a swing coming they are before they do anything about it. */
	public static final double ALARM = 0.55;
	/** Ticks either side of the other's usual beat in which the next swing is expected. */
	private static final int ON_THE_BEAT = 3;

	private ApostleChoice() {
	}

	/**
	 * The other, as last seen: how far off (flat, in blocks), how far their weapon reaches, whether they face this
	 * way, what they are doing, their stamina, the ticks since their arm last began a swing and the ticks their arm
	 * takes to be ready again, how fast they are closing (blocks a tick; negative: backing off), the ticks they
	 * leave between swings (0: not known yet), whether the fight is in earnest, and how sharply this is all read
	 * (0 to 1: the share of the time the best choice is seen for what it is).
	 */
	public record Situation(double distance, double reach, boolean facing, PlayerAction action, float stamina, int sinceSwing, int cooldown,
		double closing, int beat, boolean serious, double sharp) {
		/** Whether their arm is still out from a swing: the time to go in. */
		public boolean open() {
			return this.sinceSwing < this.cooldown * 0.7;
		}

		/** Whether they could strike this moment: near enough, turned this way, arm ready. */
		public boolean ready() {
			return this.facing && this.distance <= this.reach + 0.4 && this.sinceSwing >= this.cooldown - 2;
		}
	}

	/** What is done about a swing that is coming. */
	public enum Answer {
		NONE,
		GUARD,
		ROLL,
		STEP,
		/** Back out of reach, so that it falls short. */
		OUT,
		/** Up and away on a line of silk. */
		LINE
	}

	/** What follows a blow of their own. */
	public enum After {
		/** Stay on them: the next blow at once. */
		ON,
		/** Out again. */
		OUT,
		/** The blade wiped, in no hurry. */
		FLICK,
		/** Back to the stance for a breath. */
		REST
	}

	// ── A swing coming ───────────────────────────────────────────────

	/** How likely a swing that can reach is in the next few ticks, 0 to 1: nothing at all for one that would fall short. */
	public static double threat(final Situation s) {
		// an arm already swinging comes with a step behind it, and reaches that much further
		boolean begun = (s.action() == PlayerAction.SWING || s.action() == PlayerAction.TOW) && s.sinceSwing() <= 2;
		if (!s.facing() || s.distance() > s.reach() + (begun ? 1.2 : 0.5) + Math.max(0.0, s.closing()) * 6.0) {
			return 0.0;
		}
		double sure = s.sinceSwing() >= s.cooldown() - 2 ? 0.6 : 0.15;
		if (s.closing() > 0.05) {
			sure += 0.25;
		}
		if (s.beat() > 0 && Math.abs(s.sinceSwing() - s.beat()) <= ON_THE_BEAT) {
			sure += 0.25;
		}
		if (begun) {
			// a swing just begun in reach: whatever it did, the next comes on its heels
			sure += 0.3;
		}
		return Math.min(1.0, sure);
	}

	/**
	 * What to do about the swing: nothing when none is likely enough. {@code guardWorth} is what guarding has been
	 * worth so far (about 0.2 when it keeps being wasted or beaten, up to 1.2 when it keeps turning blows), and
	 * {@code heavy} whether the other is drawing back for a heavy blow, which a guard does not hold.
	 */
	public static Answer answer(final Situation s, final double guardWorth, final boolean heavy, final RandomSource random) {
		return answer(s, guardWorth, heavy, ApostleHurt.WHOLE, random);
	}

	/** The same, with the body they have left to do it with: hurt arms guard less surely, hurt legs roll less far. */
	public static Answer answer(final Situation s, final double guardWorth, final boolean heavy, final ApostleHurt hurt, final RandomSource random) {
		return answer(s, guardWorth, heavy, hurt, () -> 0.0, random);
	}

	/** The same, with a line of silk to get out on worth {@code line} (asked only when something has to be done). */
	static Answer answer(final Situation s, final double guardWorth, final boolean heavy, final ApostleHurt hurt, final DoubleSupplier line, final RandomSource random) {
		if (threat(s) < ALARM) {
			return Answer.NONE;
		}
		double[] worth = answers(s, guardWorth, heavy, hurt);
		worth[Answer.LINE.ordinal()] = line.getAsDouble();
		return Answer.values()[pick(worth, s.sharp(), random)];
	}

	/** What each answer is worth against a swing that is coming, by its place in {@link Answer}. */
	static double[] answers(final Situation s, final double guardWorth, final boolean heavy, final ApostleHurt hurt) {
		double[] worth = new double[Answer.values().length];
		worth[Answer.GUARD.ordinal()] = guardWorth * (heavy ? 0.1 : 1.0) * hurt.guard();
		worth[Answer.ROLL.ordinal()] = (heavy ? 1.5 : 0.7) * hurt.roll();
		worth[Answer.STEP.ordinal()] = heavy ? 0.3 : 0.5;
		// at the very edge of their reach a step back is all it takes, and leaves their arm out
		worth[Answer.OUT.ordinal()] = s.distance() > s.reach() - 0.8 ? 0.7 : 0.15;
		return worth;
	}

	// ── A blow of their own ──────────────────────────────────────────

	/** The farthest off the lunge and the leap find the other: measured on a flat floor, not hoped for. */
	public static final double LUNGE_FAR = 9.0;
	public static final double LEAP_FAR = 10.0;
	/** How far the lunge carries the body by its second cut, and the riposte by its one, thrown as {@link ApostleMove} has them. */
	private static final double LUNGE_CARRIES = 4.3;
	private static final double RIPOSTE_CARRIES = 1.0;
	/** And how far the draw-cut and the falling one carry them, by the cut. */
	private static final double IAI_CARRIES = 3.2;
	private static final double FALL_CARRIES = 1.6;
	/** How fast they go in on foot, in blocks a tick, and how near they mean to be when they get there. */
	public static final double RUSH = 0.22;
	public static final double INSIDE = 3.0;
	/** Ticks from being there to the cut of what is already in hand, and how long past ready the other takes to use it. */
	private static final double CUTS_IN = 6.0;
	private static final double GRACE = 3.0;

	/**
	 * How hard a move that throws the body forward is thrown, as a share of what {@link ApostleMove} names, for the
	 * other this far off along the way they face: enough to bring the point to them and no more. The lunge is not
	 * driven past one who stands close nor left short of one who stands far; the riposte follows a long weapon back
	 * along its own length. Every other move is thrown as written.
	 */
	public static double drive(final ApostleMove move, final double ahead) {
		return switch (move) {
			case SPEAR_LUNGE -> Math.clamp((ahead - 2.0) / LUNGE_CARRIES, 0.45, 1.65);
			case RIPOSTE -> Math.clamp((ahead - 2.8) / RIPOSTE_CARRIES, 0.5, 2.2);
			case IAI_CUT -> Math.clamp((ahead - 2.4) / IAI_CARRIES, 0.15, 1.5);
			case HELM_FALL -> Math.clamp((ahead - 1.8) / FALL_CARRIES, 0.25, 1.8);
			default -> 1.0;
		};
	}

	/**
	 * Whether a move that crosses ground can still find the other as it is about to be thrown: {@code distance} flat
	 * and {@code rise} how far above them the other stands, both as they are now and not as they were when it was
	 * chosen. One that cannot is not thrown at all.
	 */
	public static boolean reaches(final ApostleMove move, final double distance, final double rise) {
		return switch (move) {
			case SPEAR_LUNGE -> distance >= 2.0 && distance <= LUNGE_FAR + 0.5 && Math.abs(rise) <= 1.6;
			case LEAP_CLEAVE -> distance >= 4.0 && distance <= LEAP_FAR + 0.5 && rise <= 2.5 && rise >= -5.0;
			default -> true;
		};
	}

	/**
	 * Whether to go in on foot this moment: the other's arm is out, they stand beyond every quick blow, and there
	 * is time to be inside their weapon and cutting, with what is already in hand, about as it is ready again. It is what a long weapon costs: each
	 * thrust is a step given away. Read dully, more time is wanted than there is, and the chance is let go.
	 */
	public static boolean rush(final Situation s) {
		if (!s.open() || s.distance() <= INSIDE + 0.4) {
			return false;
		}
		double left = s.cooldown() - s.sinceSwing();
		double walk = (s.distance() - INSIDE) / RUSH;
		return walk + CUTS_IN + (1.0 - s.sharp()) * 8.0 <= left + GRACE;
	}

	/** The nearest and farthest a blow finds the other from where it begins, flat, in blocks. */
	private static double[] band(final ApostleMove move) {
		return switch (move) {
			case HILT_CHECK -> new double[] {0.0, 2.6};
			case CROSS_CUT -> new double[] {1.2, 4.2};
			case DAGGER_DANCE -> new double[] {1.0, 3.6};
			case BLADE_STRING -> new double[] {1.8, 4.6};
			case SPIN_CLEAVE -> new double[] {1.5, 4.6};
			case REAPER_SPIN -> new double[] {2.6, 5.0};
			case SPEAR_TRIPLE -> new double[] {3.0, 5.0};
			case SPEAR_LUNGE -> new double[] {4.5, LUNGE_FAR};
			case LEAP_CLEAVE -> new double[] {6.0, LEAP_FAR};
			case FADE_CUT -> new double[] {0.0, 3.2};
			case SWALLOW_CUT -> new double[] {1.4, 4.2};
			case SPIRIT_STRING -> new double[] {1.8, 4.4};
			case HELM_FALL -> new double[] {2.8, 5.0};
			case STILL -> new double[] {3.2, 6.8};
			default -> new double[] {0.0, 0.0};
		};
	}

	/** The blows they pick among: the riposte only answers a turned blow, the draw-cut only ends it. */
	public static final List<ApostleMove> BLOWS = List.of(ApostleMove.HILT_CHECK, ApostleMove.CROSS_CUT, ApostleMove.DAGGER_DANCE,
		ApostleMove.BLADE_STRING, ApostleMove.SPIN_CLEAVE, ApostleMove.REAPER_SPIN, ApostleMove.SPEAR_TRIPLE, ApostleMove.SPEAR_LUNGE,
		ApostleMove.LEAP_CLEAVE, ApostleMove.FADE_CUT, ApostleMove.SWALLOW_CUT, ApostleMove.SPIRIT_STRING, ApostleMove.HELM_FALL, ApostleMove.STILL);

	/** How well a blow fits the distance, 0 to 1: whole inside its band, gone a block outside it. */
	public static double fit(final ApostleMove move, final double distance) {
		double[] band = band(move);
		double off = distance < band[0] ? band[0] - distance : distance > band[1] ? distance - band[1] : 0.0;
		return Math.max(0.0, 1.0 - off);
	}

	/** The tick a blow's first cut falls. */
	public static int first(final ApostleMove move) {
		return move == ApostleMove.STILL ? ApostleTachi.HOME : move.hits.isEmpty() ? ApostleMove.LEAP_DOWN + 2 : move.hits.getFirst().tick();
	}

	static float widest(final ApostleMove move) {
		float arc = 0.0F;
		for (ApostleMove.Hit hit : move.hits) {
			arc = Math.max(arc, hit.arc());
		}
		return arc;
	}

	private static boolean crossesGround(final ApostleMove move) {
		return move == ApostleMove.SPEAR_LUNGE || move == ApostleMove.LEAP_CLEAVE;
	}

	/** How likely a blow is to find the other when this is what they do about it, 0 to 1. */
	public static double lands(final ApostleMove move, final Response response) {
		if (move == ApostleMove.STILL) {
			// the blade put away waits for a blow, and goes after whoever leaves
			return response == Response.TRADE ? 1.0 : response.roll() ? 0.5 : 0.7;
		}
		float arc = widest(move);
		boolean round = arc >= 360.0F;
		return switch (response) {
			case STAY, JUMP -> 1.0;
			// they swing into it: the sooner the blow is there, the better
			case TRADE -> first(move) <= 8 ? 1.0 : 0.6;
			case ROLL_LEFT, ROLL_RIGHT -> round ? 0.8 : move.hits.size() >= 3 ? 0.35 : 0.2;
			case STEP_LEFT, STEP_RIGHT -> round ? 1.0 : arc >= 120.0F ? 0.8 : 0.25;
			case ROLL_BACK, BACK_OFF, RUN -> crossesGround(move) ? 0.8 : band(move)[1] >= 5.0 ? 0.55 : move.impulses.size() >= 2 ? 0.4 : 0.15;
			case ROLL_IN -> round ? 0.9 : move == ApostleMove.HILT_CHECK ? 0.7 : 0.3;
			case TOW_OUT -> crossesGround(move) ? 0.5 : 0.05;
			case TOW_IN -> round ? 0.8 : 0.25;
		};
	}

	/**
	 * What a blow is worth now. {@code answers} is how likely each thing the other does about it is (it need not add
	 * up to one), {@code rate} the share of this blow's cuts that have landed in this fight, and {@code recent} the
	 * blows last made, the newest last.
	 */
	public static double worth(final ApostleMove move, final Situation s, final Map<Response, Double> answers, final double rate,
		final List<ApostleMove> recent) {
		double fits = fit(move, s.distance());
		if (fits <= 0.0) {
			return 0.0;
		}
		double all = 0.0;
		double found = 0.0;
		for (Map.Entry<Response, Double> answer : answers.entrySet()) {
			all += answer.getValue();
			found += answer.getValue() * lands(move, answer.getKey());
		}
		double learned = all <= 0.0 ? 0.6 : found / all;
		double worth = fits * (0.25 + learned) * (0.5 + rate);
		int at = first(move);
		boolean round = widest(move) >= 360.0F;
		switch (s.action()) {
			// tending a wound: whatever gets there soonest
			case TREAT -> worth *= at <= 12 ? 1.8 : 1.0;
			// mid-roll nothing reaches them: a cut that comes all round, or one that falls after they are up
			case ROLL -> worth *= round || at >= 13 ? 1.6 : 0.4;
			// on a line they are through where they are now and gone: only what comes all round, or late, meets them
			case TOW -> worth *= round || at >= 13 ? 1.2 : 0.4;
			default -> {
			}
		}
		if (s.stamina() < WINDED && move.hits.size() >= 3) {
			// no roll left in them: the long strings
			worth *= 1.5;
		}
		if (s.open()) {
			// their arm is still out: what is there before it comes back
			worth *= at <= 8 ? 1.7 : at <= 12 ? 1.0 : 0.6;
		} else if (s.ready() && at >= 13) {
			// a slow blow begun under a ready arm is a blow taken
			worth *= 0.5;
		}
		if (!recent.isEmpty() && recent.getLast() == move) {
			worth *= 0.1;
		} else if (recent.contains(move)) {
			worth *= 0.6;
		}
		return worth;
	}

	/**
	 * The blow to make, or null when none fits the distance. {@code grounded} is whether their own feet are down
	 * (a leap needs them to be).
	 */
	public static @Nullable ApostleMove blow(final Situation s, final Function<ApostleMove, Map<Response, Double>> answers,
		final ToDoubleFunction<ApostleMove> rate, final List<ApostleMove> recent, final boolean grounded, final RandomSource random) {
		return blow(s, answers, rate, recent, grounded, ApostleHurt.WHOLE, random);
	}

	/** The same, among the blows the body they have left can still make. */
	public static @Nullable ApostleMove blow(final Situation s, final Function<ApostleMove, Map<Response, Double>> answers,
		final ToDoubleFunction<ApostleMove> rate, final List<ApostleMove> recent, final boolean grounded, final ApostleHurt hurt, final RandomSource random) {
		return blow(s, answers, rate, recent, grounded, hurt, random, move -> true, List.of(), (moves, worth) -> { });
	}

	/** The same, beside the {@code lines} of silk there is room for, when the fighter can rule out blows whose way is not open; {@code told} hears what each of the rest was worth. */
	static @Nullable ApostleMove blow(final Situation s, final Function<ApostleMove, Map<Response, Double>> answers,
		final ToDoubleFunction<ApostleMove> rate, final List<ApostleMove> recent, final boolean grounded, final ApostleHurt hurt, final RandomSource random,
		final Predicate<ApostleMove> permitted, final List<ApostleSilk.Plan> lines, final BiConsumer<List<ApostleMove>, double[]> told) {
		List<ApostleMove> options = new ArrayList<>();
		for (ApostleMove move : BLOWS) {
			if ((move != ApostleMove.LEAP_CLEAVE || grounded) && hurt.allows(move) && fit(move, s.distance()) > 0.0 && permitted.test(move)) {
				options.add(move);
			}
		}
		int blows = options.size();
		lines.forEach(line -> options.add(line.line()));
		double[] worth = new double[options.size()];
		double any = 0.0;
		for (int i = 0; i < worth.length; i++) {
			ApostleMove move = options.get(i);
			worth[i] = i < blows ? worth(move, s, answers.apply(move), rate.applyAsDouble(move), recent) : lines.get(i - blows).worth();
			any += worth[i];
		}
		told.accept(options, worth);
		return any <= 0.0 ? null : options.get(pick(worth, s.sharp(), random));
	}

	/**
	 * What follows a blow: on them again when it landed and they do not make a habit of answering it, out when it
	 * missed or they do. {@code punishes} is how often the other strikes back in the moment after this blow, 0 to 1,
	 * and {@code slash} whether the blade in hand is the one that gets wiped.
	 */
	public static After after(final boolean landed, final double punishes, final Situation s, final boolean slash, final RandomSource random) {
		double[] worth = new double[After.values().length];
		worth[After.ON.ordinal()] = (landed ? 1.2 : 0.2) * (1.0 - 0.7 * punishes) * (s.serious() ? 1.4 : 1.0);
		worth[After.OUT.ordinal()] = (landed ? 0.3 : 1.0) * (0.4 + punishes);
		worth[After.FLICK.ordinal()] = slash && landed && !s.ready() ? 0.25 : 0.0;
		worth[After.REST.ordinal()] = 0.5;
		return After.values()[pick(worth, s.sharp(), random)];
	}

	/** Ticks of the fight before the first flashbang and between one and the next; how near and how far one is thrown. */
	public static final int FLASH_EVERY = 500;
	public static final double FLASH_NEAR = 5.0;
	public static final double FLASH_FAR = 13.0;

	/**
	 * Whether to throw a flashbang now: one left, long enough since the last, the other in throwing range and looking
	 * this way (it does nothing to a turned back), and either holding off or with their hands on a wound. Not every
	 * time it could be: sooner in earnest. {@code left} is how many they carry, {@code since} the ticks since the last.
	 */
	public static boolean flash(final Situation s, final int left, final int since, final RandomSource random) {
		if (left <= 0 || since < FLASH_EVERY || !s.facing() || s.distance() < FLASH_NEAR || s.distance() > FLASH_FAR) {
			return false;
		}
		boolean holdsOff = s.closing() <= 0.02 || s.action() == PlayerAction.TREAT;
		return holdsOff && random.nextInt(s.serious() ? 20 : 40) == 0;
	}

	/** The distance they stand off at between blows: just past where the other's weapon ends, and never crowded. */
	public static double keep(final Situation s) {
		return Math.max(3.0, s.reach() + 0.9);
	}

	/** How likely {@link #pick} is to take each choice, 0 to 1. */
	static double[] odds(final double[] worth, final double sharp) {
		double power = 1.0 + 3.0 * Math.clamp(sharp, 0.0, 1.0);
		double all = 0.0;
		double[] odds = new double[worth.length];
		for (int i = 0; i < worth.length; i++) {
			odds[i] = worth[i] <= 0.0 ? 0.0 : Math.pow(worth[i], power);
			all += odds[i];
		}
		for (int i = 0; i < odds.length && all > 0.0; i++) {
			odds[i] /= all;
		}
		return odds;
	}

	/**
	 * Picks among choices by what each is worth. Read sharply the best is taken nearly every time; read dully the
	 * choice is spread wider, and a poor one is sometimes made.
	 */
	static int pick(final double[] worth, final double sharp, final RandomSource random) {
		double power = 1.0 + 3.0 * Math.clamp(sharp, 0.0, 1.0);
		double[] weight = new double[worth.length];
		double all = 0.0;
		for (int i = 0; i < worth.length; i++) {
			weight[i] = worth[i] <= 0.0 ? 0.0 : Math.pow(worth[i], power);
			all += weight[i];
		}
		double roll = random.nextDouble() * all;
		int last = 0;
		for (int i = 0; i < weight.length; i++) {
			if (weight[i] <= 0.0) {
				continue;
			}
			last = i;
			roll -= weight[i];
			if (roll < 0.0) {
				return i;
			}
		}
		return last;
	}
}
