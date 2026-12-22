package life.shizune.mistinn.boss;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;

/**
 * What a boss believes about one hunter, learned over one fight and gone with it, unless the one who fights them keeps
 * it ({@link #save}, {@link #load}): 3412 remembers every fight.
 *
 * <p>What they do when a tell begins ({@link Habits}): thirteen answers, counted by the tell's family and by where
 * the tell found them (near, at a blade's length or far; fresh or hard pressed). When they dodge ({@link Timings}):
 * on the tell or on the blow, for rolls and for jumps apart. What they do with an opening: whether they take a
 * family's recovery at all, how many ticks into it, and how many swings they stay for. Whether they swing before a
 * blow has fallen, and how early. Whether a roll of theirs comes out swinging. And the distance they drift back to
 * when nothing is happening.
 *
 * <p>How much of all that a boss can use is its {@link #insight}: a boss met at the lightest level counts the same
 * things and believes little of them.
 */
public final class PlayerModel {
	/** How far ahead a run is carried on, at most, in ticks: past a second a player has changed their mind. */
	private static final int HORIZON = 20;
	/** How many ticks of a run its speed is read from. */
	private static final int SPEED_WINDOW = 6;
	/** A roll carries on for about this many ticks past where it is seen, then stops. */
	private static final int ROLL_CARRY = 6;
	/** What a skytow line leaves of its speed carries a hunter for about this many ticks past where they are seen. */
	private static final int TOW_CARRY = 5;
	/** How quickly the slow habits follow the latest sighting. */
	private static final double HABIT_RATE = 0.1;
	/** How quickly what is done with an opening follows the latest one. */
	private static final double OPENING_RATE = 0.3;
	/** Ticks a jump keeps a hunter's feet off the ground. */
	private static final int JUMP_AIR = 10;
	/** Ticks a hunter stands their ground before drifting back to the distance they like, and how fast they drift. */
	private static final int DRIFT_AFTER = 10;
	private static final double DRIFT_SPEED = 0.1;
	/** Sightings of the distance kept before the drift is believed in full. */
	private static final double DRIFT_KNOWN = 6.0;

	/** What is done with one family's recovery: how often it is taken, how late, and for how many swings. */
	private static final class Opening {
		double taken = 0.3;
		double delay = 10.0;
		double swings = 1.0;
	}

	private final Habits habits = new Habits();
	private final Timings rolls = new Timings();
	private final Timings jumps = new Timings();
	private final Opening anyOpening = new Opening();
	private final Map<String, Opening> openings = new HashMap<>();
	private Habits.Place place = new Habits.Place(Habits.Band.MID, false);
	private double insight = 1.0;
	private double preferredDistance = 4.0;
	private double tradeLead = 6.0;
	private double rollAttack = 0.25;
	private int distancesSeen;
	/** How many of the boss's tells have been answered in front of it, this fight and every one remembered. */
	private int answered;
	private @org.jspecify.annotations.Nullable Response last;
	private int streak;

	/** How much of what is learned the boss can make use of, 0 to 1. */
	public void insight(final double share) {
		this.insight = Math.clamp(share, 0.0, 1.0);
	}

	public double insight() {
		return this.insight;
	}

	/** Where the hunter stands now, and whether they are hard pressed: what is learned and asked next is for here. */
	public void at(final double distance, final boolean pressed) {
		this.place = new Habits.Place(Habits.Band.of(distance), pressed);
	}

	/** Where the hunter will be {@code ahead} ticks after {@code now}, read from what the boss has seen. */
	public Vec3 predict(final PlayerTrace trace, final long now, final int ahead) {
		Observation seen = trace.seen(now);
		if (seen == null) {
			return Vec3.ZERO;
		}
		List<Observation> run = trace.history(now, SPEED_WINDOW);
		Vec3 velocity = seen.velocity();
		if (run.size() >= 2) {
			Observation first = run.getFirst();
			Observation last = run.getLast();
			if (last.time() > first.time()) {
				velocity = last.pos().subtract(first.pos()).scale(1.0 / (last.time() - first.time()));
			}
		}
		long span = Math.min(now - seen.time() + ahead, carry(seen.action()));
		return seen.pos().add(velocity.x * span, 0.0, velocity.z * span);
	}

	/** How many ticks ahead a hunter doing this can be carried on: a roll and a skytow line stop where they end. */
	static int carry(final PlayerAction doing) {
		return switch (doing) {
			case ROLL -> ROLL_CARRY;
			case TOW -> TOW_CARRY;
			default -> HORIZON;
		};
	}

	// ── At the tell ───────────────────────────────────────────────

	/** Counts what the hunter did when a tell of {@code family} began, where they stand now. */
	public void learn(final String family, final Response response) {
		this.habits.learn(family, this.place, response);
		this.answered++;
		this.streak = response == this.last ? this.streak + 1 : 1;
		this.last = response;
	}

	/** The answer given to the last tell, null before any; not kept from one fight to the next. */
	public @org.jspecify.annotations.Nullable Response last() {
		return this.last;
	}

	/** How many tells on end have been answered the same way as the last. */
	public int streak() {
		return this.streak;
	}

	/** What the hunter does most when a tell begins, over every one seen; null before any has been. */
	public @org.jspecify.annotations.Nullable Response favourite() {
		return this.habits.most();
	}

	/** How many tells have been answered in front of the boss: how much there is to go on. */
	public int answered() {
		return this.answered;
	}

	/** Everything believed of the hunter, to be kept past the fight. */
	public CompoundTag save() {
		CompoundTag tag = new CompoundTag();
		tag.put("habits", this.habits.save());
		tag.put("rolls", this.rolls.save());
		tag.put("jumps", this.jumps.save());
		tag.put("opening", save(this.anyOpening));
		CompoundTag families = new CompoundTag();
		this.openings.forEach((family, opening) -> families.put(family, save(opening)));
		tag.put("openings", families);
		tag.putDouble("distance", this.preferredDistance);
		tag.putDouble("trade_lead", this.tradeLead);
		tag.putDouble("roll_attack", this.rollAttack);
		tag.putInt("distances", this.distancesSeen);
		tag.putInt("answered", this.answered);
		return tag;
	}

	/** Takes back what was believed of the hunter after earlier fights; an empty tag leaves a stranger. */
	public void load(final CompoundTag tag) {
		if (tag.isEmpty()) {
			return;
		}
		this.habits.load(tag.getCompoundOrEmpty("habits"));
		this.rolls.load(tag.getCompoundOrEmpty("rolls"));
		this.jumps.load(tag.getCompoundOrEmpty("jumps"));
		load(this.anyOpening, tag.getCompoundOrEmpty("opening"));
		CompoundTag families = tag.getCompoundOrEmpty("openings");
		for (String family : families.keySet()) {
			load(this.openings.computeIfAbsent(family, f -> new Opening()), families.getCompoundOrEmpty(family));
		}
		this.preferredDistance = tag.getDoubleOr("distance", this.preferredDistance);
		this.tradeLead = tag.getDoubleOr("trade_lead", this.tradeLead);
		this.rollAttack = tag.getDoubleOr("roll_attack", this.rollAttack);
		this.distancesSeen = tag.getIntOr("distances", 0);
		this.answered = tag.getIntOr("answered", 0);
	}

	private static CompoundTag save(final Opening opening) {
		CompoundTag tag = new CompoundTag();
		tag.putDouble("taken", opening.taken);
		tag.putDouble("delay", opening.delay);
		tag.putDouble("swings", opening.swings);
		return tag;
	}

	private static void load(final Opening opening, final CompoundTag tag) {
		opening.taken = tag.getDoubleOr("taken", opening.taken);
		opening.delay = tag.getDoubleOr("delay", opening.delay);
		opening.swings = tag.getDoubleOr("swings", opening.swings);
	}

	/** Counts as whole numbers, kept exactly. */
	static long[] bits(final double[] counts) {
		long[] out = new long[counts.length];
		for (int i = 0; i < counts.length; i++) {
			out[i] = Double.doubleToLongBits(counts[i]);
		}
		return out;
	}

	/** Counts back into {@code into}, as far as both reach; a count that is not a number is left at nothing. */
	static void unbits(final CompoundTag tag, final String key, final double[] into) {
		long[] kept = tag.getLongArray(key).orElse(new long[0]);
		for (int i = 0; i < Math.min(kept.length, into.length); i++) {
			double count = Double.longBitsToDouble(kept[i]);
			into[i] = Double.isFinite(count) && count >= 0.0 ? count : 0.0;
		}
	}

	/** How likely each answer is to a tell of {@code family}, where the hunter stands now; they add up to one. */
	public Map<Response, Double> responses(final String family) {
		return this.habits.likely(family, this.place, this.insight);
	}

	/** The same, were the tell to find them {@code distance} off. */
	public Map<Response, Double> responses(final String family, final double distance) {
		return this.habits.likely(family, new Habits.Place(Habits.Band.of(distance), this.place.pressed()), this.insight);
	}

	/** The few likeliest answers to a tell of {@code family} met {@code distance} off, for a planner to play out; they add up to one. */
	Habits.Answer[] likeliest(final String family, final double distance) {
		return this.habits.likeliest(family, new Habits.Place(Habits.Band.of(distance), this.place.pressed()), this.insight);
	}

	/** Notes when a roll in answer to a tell of {@code family} began: ticks since the tell began, and ticks before the blow was due. */
	public void learnRoll(final String family, final int sinceTell, final int beforeBlow) {
		this.rolls.learn(family, sinceTell, beforeBlow);
	}

	/** Notes a roll begun {@code lead} ticks before the blow, at a tell of the usual length. */
	public void learnRoll(final String family, final int lead) {
		this.rolls.learn(family, Math.max(0, 16 - lead), lead);
	}

	/** Notes when a jump in answer to a tell of {@code family} began. */
	public void learnJump(final String family, final int sinceTell, final int beforeBlow) {
		this.jumps.learn(family, sinceTell, beforeBlow);
	}

	/**
	 * The chance a roll in answer to a tell of {@code family} still covers the blow, when the tell runs
	 * {@code windup} ticks and the blow is held {@code delay} more, for a dodge lasting {@code iframes} ticks.
	 */
	public double dodge(final String family, final int windup, final int delay, final int iframes) {
		return this.rolls.covers(family, windup + delay, delay, iframes, this.insight);
	}

	/** The chance a jump in answer to such a tell has the hunter's feet off the ground as the blow falls. */
	public double clears(final String family, final int windup, final int delay) {
		return this.jumps.covers(family, windup + delay, delay, JUMP_AIR, this.insight);
	}

	/** How far this hunter rolls on the tell's first movement rather than on the blow, 0 to 1. */
	public double rollsOnTheTell() {
		return this.rolls.byTheTell();
	}

	// ── Before and after the blow ─────────────────────────────────

	/** Notes a swing begun {@code lead} ticks before a blow was due: a hunter who trades. */
	public void noteTrade(final int lead) {
		this.tradeLead += (lead - this.tradeLead) * OPENING_RATE;
	}

	/** How many ticks before a blow this hunter's trading swing begins: a tell longer than this gives them one free. */
	public double tradeLead() {
		return this.tradeLead;
	}

	/** Notes whether a roll came out swinging. */
	public void noteRollAttack(final boolean swung) {
		this.rollAttack += ((swung ? 1.0 : 0.0) - this.rollAttack) * OPENING_RATE;
	}

	/** How often this hunter's roll comes out swinging, as far as the boss can tell. */
	public double rollAttack() {
		return 0.25 + (this.rollAttack - 0.25) * this.insight;
	}

	/**
	 * Notes what the hunter did with the recovery of a move of {@code family} they were near enough to punish:
	 * whether they struck, how many ticks into it, and how many swings they got in.
	 */
	public void learnOpening(final String family, final boolean struck, final int delay, final int swings) {
		for (Opening opening : new Opening[] {this.anyOpening, this.openings.computeIfAbsent(family, f -> new Opening())}) {
			opening.taken += ((struck ? 1.0 : 0.0) - opening.taken) * OPENING_RATE;
			if (struck) {
				opening.delay += (delay - opening.delay) * OPENING_RATE;
				opening.swings += (swings - opening.swings) * OPENING_RATE;
			}
		}
	}

	private Opening opening(final String family) {
		return this.openings.getOrDefault(family, this.anyOpening);
	}

	/** How often this hunter takes the recovery of a move of {@code family}. */
	public double punishes(final String family) {
		return 0.3 + (this.opening(family).taken - 0.3) * this.insight;
	}

	/** How many ticks into such a recovery their first swing begins. */
	public int counterDelay(final String family) {
		return (int) Math.round(10.0 + (this.opening(family).delay - 10.0) * this.insight);
	}

	/** How many swings they stay for: a hunter who takes one and leaves is a different risk from one who takes three. */
	public double greed(final String family) {
		return 1.0 + (this.opening(family).swings - 1.0) * this.insight;
	}

	// ── Between blows ─────────────────────────────────────────────

	/** Notes how far from the boss the hunter stood while it was not attacking. */
	public void noteDistance(final double distance) {
		// the first sighting is taken whole: the guess a fight starts with is nobody's habit
		this.preferredDistance += (distance - this.preferredDistance) * (this.distancesSeen++ == 0 ? 1.0 : HABIT_RATE * 2.0);
	}

	public double preferredDistance() {
		return this.preferredDistance;
	}

	/**
	 * Where a hunter believed to be at {@code at} has drifted to after {@code ticks}, the boss at {@code boss}:
	 * left alone past a moment, they make for the distance they like to keep.
	 */
	public Vec3 drift(final Vec3 boss, final Vec3 at, final int ticks) {
		if (ticks <= DRIFT_AFTER) {
			return at;
		}
		Vec3 away = new Vec3(at.x - boss.x, 0.0, at.z - boss.z);
		double distance = away.length();
		if (distance < 1.0E-4) {
			return at;
		}
		// believed only once it has been watched a while
		double gap = (this.preferredDistance - distance) * this.insight * Math.min(1.0, this.distancesSeen / DRIFT_KNOWN);
		double moved = Math.clamp(gap, -DRIFT_SPEED * (ticks - DRIFT_AFTER), DRIFT_SPEED * (ticks - DRIFT_AFTER));
		return at.add(away.scale(moved / distance));
	}
}
