package life.shizune.mistinn.hunt;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.boss.Observation;
import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.boss.Response;
import life.shizune.mistinn.boss.Study;
import life.shizune.mistinn.duel.DuelService;
import life.shizune.mistinn.path.ApostleMemory;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What a 歷戰 great beast ({@link BeastMark#VETERAN}) makes of the hunter in front of it. It has lived through many hunts
 * and fights like it: it watches what each hunter does about each of its blows ({@link Study}) and keeps it, kind by kind,
 * for the next time they meet. It turns its blows on where the hunter is going, and on the side they keep going to; it
 * keeps no beat between its moves, coming again at once, or standing still to draw a blow and answering it; it gives no
 * rest after a blow the hunter has learned to step into; a hunter who stops to drink, binds a wound or turns their back on
 * it is not let be; a part about to break is turned away; and worn down, it does not limp home but stands and fights.
 * Of the blows it might throw it throws the one this hunter has done worst against, and a blow begun at a hunter who
 * rolls at the tell is taken back ({@link BeastRead}).
 * <p>
 * None of it is done by a beast that is not 歷戰, or driven to the last of its frenzy ({@link Frenzy}).
 */
public final class BeastMind {
	/** How late it sees: sharp, but not at once. */
	public static final int SIGHT = 3;
	/** Of its rests, the share not taken at all (it comes again at once), and the share drawn out into a long look. */
	public static final float CHAIN = 0.25F;
	public static final float STARE = 0.15F;
	/** A long look's length against a plain rest, and the shortest rest it ever takes. */
	public static final double STARE_LONG = 1.6;
	public static final int SHORTEST = 2;
	/** Past this, the hunter is taken to step into the opening after a blow of that kind, and is given none. */
	public static final double PUNISHED = 0.55;
	/** How far into a move its blow lands, and where its recovery begins, as shares of the move. */
	private static final double STRIKE = 0.45;
	private static final double RECOVER = 0.7;
	/** How far ahead it turns its blows, in ticks, and how far it will turn a rush aside for it, in degrees. */
	public static final int AHEAD = 8;
	public static final float RUSH_TURN = 35.0F;
	/** A part worn past this share of what it takes to break is guarded: turned away from the hunter for a while. */
	public static final float GUARD_AT = 0.6F;
	public static final int GUARD_TIME = 200;
	public static final float GUARD_TURN = 35.0F;
	/** Of the hunter's answers to a blow, the share one must have before the blow is turned on where it takes them. */
	public static final double SURE = 0.45;
	/** How near a hunter who has turned their back must be for it to come at once. */
	public static final double BACK_TURNED = 14.0;

	/** The moves with which the Cinderback and the Grindmaw tell their blows. */
	private static final int[] CINDER_TELLS = {Cinderback.BITE_WINDUP, Cinderback.SWEEP_WINDUP, Cinderback.CHARGE_WINDUP, Cinderback.SPEW_WINDUP,
		Cinderback.ERUPT_WINDUP};
	private static final int[] GRIND_TELLS = {Grindmaw.SWIPE_WINDUP, Grindmaw.BURROW, Grindmaw.ROLL_WINDUP, Grindmaw.SPRAY_WINDUP};

	private final GreatBeast beast;
	private Study study = new Study();
	private @Nullable UUID quarry;
	private @Nullable Observation seen;
	private @Nullable String family;
	/** The tick the blow being watched falls on: till then it is turned on the side the hunter keeps going to. */
	private long strikeAt;
	private boolean bait;
	private int guard = -1;
	private long guardUntil;
	private boolean standing;
	/** Its rests against its own pace: 1 but on the duel ground, where the level sets it. */
	private double tempo = 1.0;
	/** Shown to its hunter already, by an opening: it does not stop to roar at them again. */
	private boolean introduced;
	/** Turning its blows over, none of them begun: the one it came to last. */
	private boolean trying;
	private int tried;
	/** When the blow under way began and how long it runs; whether it, and the one before it, were taken back. */
	private long beganAt;
	private int running;
	private boolean feinted;
	private boolean feintedBefore;

	BeastMind(final GreatBeast beast) {
		this.beast = beast;
	}

	/** Remembers the fights that end in a hunter's death to a 歷戰 beast. */
	public static void register() {
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayer hunter && source.getEntity() instanceof GreatBeast beast && beast.mind().studies(hunter)) {
				beast.mind().keep(hunter, false);
			}
		});
	}

	/** Whether it thinks this way: only a 歷戰 beast does, and one at the last level of its frenzy. */
	public boolean active() {
		return this.beast.mark() == BeastMark.VETERAN || Frenzy.of(this.beast) >= Frenzy.MOST;
	}

	/** Whether it is studying this hunter now. */
	public boolean studies(final ServerPlayer hunter) {
		return this.active() && hunter.getUUID().equals(this.quarry);
	}

	/** What it has made of its quarry so far, for tests and for its memory. */
	public Study study() {
		return this.study;
	}

	// ── Each tick ──────────────────────────────────────────────────

	/** Watches its quarry this tick; a new quarry is begun from what it remembers of them. */
	public void tick(final ServerLevel level, final @Nullable LivingEntity target) {
		if (!this.active() || !(target instanceof ServerPlayer hunter)) {
			return;
		}
		this.meet(hunter);
		Observation o = this.study.watch(hunter, level.getGameTime(), this.beast.position(), false);
		if (o != null) {
			this.seen = o;
		}
	}

	/** Takes this hunter for its quarry, begun from what it remembers of them, unless they are already. */
	public void meet(final ServerPlayer hunter) {
		if (this.active() && !hunter.getUUID().equals(this.quarry)) {
			this.quarry = hunter.getUUID();
			this.study = new Study();
			this.study.sight(SIGHT);
			ApostleMemory.recallFoe(hunter, this.beast.kind(), this.study.model());
			this.family = null;
		}
	}

	/** A move of its own has begun, running {@code time} ticks: what the hunter does about it is watched. */
	public void began(final int move, final int time) {
		this.beast.ailments().wind().spend(move, time);
		if (!this.active() || this.quarry == null || time <= 0) {
			return;
		}
		// the two great beasts of their own bodies tell a blow with a move of its own, the blow following when it ends
		int[] tells = this.beast instanceof Cinderback ? CINDER_TELLS : this.beast instanceof Grindmaw ? GRIND_TELLS : null;
		if (tells == null ? move < HuntBeast.FIRST : Arrays.stream(tells).noneMatch(each -> each == move)) {
			return;
		}
		long now = this.beast.level().getGameTime();
		this.family = this.beast.kind() + ":" + move;
		this.beganAt = now;
		this.running = time;
		this.feintedBefore = this.feinted;
		this.feinted = false;
		double strike = tells == null ? STRIKE : 1.0;
		this.strikeAt = now + Math.round(time * strike);
		double recover = tells == null ? RECOVER : 1.4;
		this.study.lesson(this.family, this.quarry, this.beast.position(), now, now + Math.round(time * strike), now + Math.round(time * recover),
			now + Math.round(time * (tells == null ? 1.0 : 1.8)));
	}

	// ── Which blow, and whether it is finished ─────────────────────

	/**
	 * Chooses its next move. A beast that is not 歷戰, or one slowed for a first meeting, takes the first that comes to it;
	 * a 歷戰 one turns over {@link BeastRead#PICKS}, none of them begun, and throws the one worth most against this hunter.
	 * {@code choose} is its kind's own choosing, by {@code random}; {@code reset} clears what a choosing leaves half done.
	 */
	public void pick(final RandomSource random, final Runnable choose, final Runnable reset) {
		if (!this.active() || this.tempo > 1.0 || this.quarry == null) {
			choose.run();
			return;
		}
		// each from a roll of its own: seeds next to each other open on much the same throw
		long[] seeds = new long[BeastRead.PICKS];
		for (int i = 0; i < seeds.length; i++) {
			seeds[i] = random.nextLong();
		}
		int best = 0;
		double most = Double.NEGATIVE_INFINITY;
		this.trying = true;
		for (int i = 0; i < BeastRead.PICKS; i++) {
			random.setSeed(seeds[i]);
			this.tried = 0;
			choose.run();
			reset.run();
			double worth = this.worth(this.tried);
			if (worth > most) {
				most = worth;
				best = i;
			}
		}
		this.trying = false;
		// the same roll again comes to the same blow, and this time it is begun
		random.setSeed(seeds[best]);
		choose.run();
	}

	/** What a move of its own is worth against its quarry, from what they have done about it before. */
	public double worth(final int move) {
		String blow = this.beast.kind() + ":" + move;
		return BeastRead.worth(this.study.model().punishes(blow), BeastRead.stood(this.study.model().responses(blow)), blow.equals(this.family));
	}

	/** Whether it is only turning a move over: then the move is noted and not begun. */
	public boolean tries(final int move) {
		if (this.trying) {
			this.tried = move;
		}
		return this.trying;
	}

	public boolean trying() {
		return this.trying;
	}

	/** Whether the blow under way is taken back now: its quarry has rolled at the tell, and goes by tells. */
	public boolean feints() {
		if (!this.active() || this.tempo > 1.0 || this.family == null || this.seen == null) {
			return false;
		}
		long now = this.beast.level().getGameTime();
		boolean rolled = this.seen.action() == PlayerAction.ROLL && this.seen.time() >= this.beganAt;
		boolean still = this.beast.onGround() && this.beast.getDeltaMovement().horizontalDistanceSqr() < 0.01;
		this.feinted = BeastRead.feint((int) (now - this.beganAt), this.running, rolled, this.study.model().rollsOnTheTell(), still, this.feintedBefore);
		return this.feinted;
	}

	// ── Between its moves ──────────────────────────────────────────

	/**
	 * The rest it takes after a move, from the plain one: none after a blow the hunter has learned to step into; else
	 * none, a long look, or a rest of no set length, by {@code roll}; shorter still once it is standing its last.
	 */
	public int rest(final int plain, final float roll) {
		this.bait = false;
		if (!this.active()) {
			return plain;
		}
		if (this.family != null && this.study.model().punishes(this.family) > PUNISHED) {
			return SHORTEST;
		}
		// slower than its own pace, it never comes again at once: what would have been no rest is a plain one, never a long look
		float rolled = this.tempo > 1.0 && roll < CHAIN ? CHAIN + STARE + roll : roll;
		double beat = beat(rolled);
		this.bait = stares(rolled);
		int rest = (int) Math.round(plain * beat * this.tempo * (this.standing ? 0.7 : 1.0));
		return Math.max(SHORTEST, rest);
	}

	/** A rest's length against a plain one, by a roll from 0 to 1: none, a long look, or anything from a little over half to the whole. */
	public static double beat(final float roll) {
		if (roll < CHAIN) {
			return 0.0;
		}
		if (stares(roll)) {
			return STARE_LONG;
		}
		return 0.55 + 0.45 * (roll - CHAIN - STARE) / (1.0F - CHAIN - STARE);
	}

	/** Whether a rest by this roll is a long look, standing still to draw a blow. */
	public static boolean stares(final float roll) {
		return roll >= CHAIN && roll < CHAIN + STARE;
	}

	/** Whether, resting, it comes now: at a hunter who takes the bait, stops to drink or bind a wound, or turns their back on it. */
	public boolean cuts(final @Nullable LivingEntity target, final double close) {
		if (!this.active() || !(target instanceof ServerPlayer hunter) || this.seen == null) {
			return false;
		}
		Observation last = this.study.before();
		boolean swung = last != null && this.seen.swingBegan(last);
		ItemUseAnimation use = hunter.isUsingItem() ? hunter.getUseItem().getUseAnimation() : ItemUseAnimation.NONE;
		boolean busy = this.seen.action() == PlayerAction.TREAT || use == ItemUseAnimation.EAT || use == ItemUseAnimation.DRINK;
		Vec3 to = this.beast.position().subtract(hunter.position()).multiply(1.0, 0.0, 1.0);
		double distance = to.length();
		boolean turned = distance > 1.0E-3 && distance < BACK_TURNED && hunter.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().dot(to.normalize()) < -0.3;
		return cut(this.bait, distance - this.beast.getBbWidth() * 0.5, close, swung, busy, turned);
	}

	/** The same, from what is seen: the bait taken (a hunter come in close, or swinging), a hunter busy, or one turned away. */
	public static boolean cut(final boolean bait, final double distance, final double close, final boolean swung, final boolean busy, final boolean turned) {
		return busy || turned || bait && (swung || distance < close + 1.5);
	}

	// ── Where its blows go ─────────────────────────────────────────

	/** Where it turns a blow aimed at {@code target}: where they will be, and on the side they keep going to; or where they stand. */
	public Vec3 aimAt(final LivingEntity target) {
		if (!this.active() || !(target instanceof ServerPlayer) || !target.getUUID().equals(this.quarry)) {
			return target.position();
		}
		long now = this.beast.level().getGameTime();
		Vec3 going = this.study.predict(now, AHEAD);
		Vec3 at = going.lengthSqr() < 1.0E-6 ? target.position() : new Vec3(going.x, target.getY(), going.z);
		if (this.family == null || now > this.strikeAt) {
			// between its blows it watches the hunter, not the place they might go
			return at;
		}
		Response most = sureOf(this.study.model().responses(this.family));
		return most == null ? at : at.add(dodge(most, at.subtract(this.beast.position())));
	}

	/** The answer a hunter gives to a blow most of the time, if one does; null if none is sure enough. */
	public static @Nullable Response sureOf(final Map<Response, Double> answers) {
		double all = 0.0;
		Response most = null;
		for (Map.Entry<Response, Double> each : answers.entrySet()) {
			all += each.getValue();
			if (most == null || each.getValue() > answers.get(most)) {
				most = each.getKey();
			}
		}
		return most == null || all <= 0.0 || answers.get(most) / all < SURE ? null : most;
	}

	/** Where an answer takes a hunter, from where they stand, {@code away} running from the beast out through them. */
	public static Vec3 dodge(final Response answer, final Vec3 away) {
		Vec3 out = away.multiply(1.0, 0.0, 1.0);
		out = out.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 0.0, 1.0) : out.normalize();
		// facing the beast, the hunter's left is to the right of the line running away from it
		Vec3 left = new Vec3(-out.z, 0.0, out.x);
		return switch (answer) {
			case ROLL_LEFT -> left.scale(Response.ROLL_DISTANCE);
			case ROLL_RIGHT -> left.scale(-Response.ROLL_DISTANCE);
			case ROLL_BACK -> out.scale(Response.ROLL_DISTANCE);
			case ROLL_IN -> out.scale(-Response.ROLL_DISTANCE);
			case STEP_LEFT -> left.scale(1.5);
			case STEP_RIGHT -> left.scale(-1.5);
			case BACK_OFF -> out.scale(2.0);
			case RUN -> out.scale(4.0);
			case TOW_OUT -> out.scale(Response.TOW_DISTANCE);
			case TOW_IN -> out.scale(-Response.TOW_DISTANCE);
			case JUMP, TRADE, STAY -> Vec3.ZERO;
		};
	}

	/** A rush straight {@code ahead}, turned (never by more than {@link #RUSH_TURN}) onto where its quarry is going. */
	public Vec3 rush(final Vec3 ahead, final @Nullable LivingEntity target) {
		if (!this.active() || target == null) {
			return ahead;
		}
		Vec3 to = this.aimAt(target).subtract(this.beast.position()).multiply(1.0, 0.0, 1.0);
		if (to.lengthSqr() < 1.0E-4) {
			return ahead;
		}
		float now = (float) (Mth.atan2(ahead.z, ahead.x) * Mth.RAD_TO_DEG);
		float want = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG);
		float turned = (now + Mth.clamp(Mth.wrapDegrees(want - now), -RUSH_TURN, RUSH_TURN)) * Mth.DEG_TO_RAD;
		return new Vec3(Mth.cos(turned), 0.0, Mth.sin(turned));
	}

	// ── Its parts, and its last ────────────────────────────────────

	/** A blow has worn a part to this share of what it takes to break it: past {@link #GUARD_AT}, the part is guarded. */
	public void worn(final int part, final float share) {
		if (this.active() && share >= GUARD_AT && share < 1.0F) {
			this.guard = part;
			this.guardUntil = this.beast.level().getGameTime() + GUARD_TIME;
		}
	}

	/** How far it turns, resting, to keep a guarded part from the hunter, in degrees: the side of its body the part is on, turned away. */
	public float guardTurn() {
		List<BeastPart> parts = this.beast.parts();
		if (!this.active() || this.guard < 0 || this.guard >= parts.size() || this.beast.level().getGameTime() >= this.guardUntil
			|| this.beast.broken(this.guard)) {
			return 0.0F;
		}
		BeastPart part = parts.get(this.guard);
		double side = (part.from().x + part.to().x) * 0.5;
		// a part on its middle line (a head, a tail) is turned off the line as well, to the side it last turned
		return side > 0.3 ? -GUARD_TURN : side < -0.3 ? GUARD_TURN : (this.guard % 2 == 0 ? GUARD_TURN : -GUARD_TURN);
	}

	/** Worn down to where another would limp home: it does not, once, but roars and stands; whether it stands. */
	public boolean standsLast() {
		if (!this.active()) {
			return Frenzy.of(this.beast) >= FrenzyMoves.STAND_FROM || Writ.twisted(this.beast, WritTwist.UNYIELDING);
		}
		if (!this.standing) {
			this.standing = true;
			// the rage shows on the client too, and does not pass
			this.beast.getEntityData().set(GreatBeast.DATA_ANGRY, true);
			this.beast.playSound(SoundEvents.RAVAGER_ROAR, 6.0F, 0.5F);
		}
		return true;
	}

	/** Its rests against its own pace, set by the level a practice fight is fought at. */
	public void tempo(final double tempo) {
		this.tempo = tempo;
	}

	/** It has been shown to its hunter by the duel ground's opening, roar and all. */
	public void introduce() {
		this.introduced = true;
	}

	public boolean introduced() {
		return this.introduced;
	}

	/** Whether it is standing its last: in a rage that does not pass. */
	public boolean standing() {
		return this.standing;
	}

	// ── What it keeps ──────────────────────────────────────────────

	/** It has been brought down: what it made of its quarry is kept, a fight they won (the duel ground keeps its own fights). */
	public void died() {
		if (this.active() && this.quarry != null && this.beast.level() instanceof ServerLevel level && !DuelService.practice(level)
			&& level.getPlayerByUUID(this.quarry) instanceof ServerPlayer hunter) {
			this.keep(hunter, true);
		}
	}

	/**
	 * Keeps what it made of this hunter with them, for the next 歷戰 one of its kind they meet, in the wild or on the duel
	 * ground alike: they are one memory, and the duel list's count of fights with it is of both.
	 */
	public void keep(final ServerPlayer hunter, final boolean won) {
		ApostleMemory.keepFoe(hunter, this.beast.kind(), this.study.model(), won);
	}
}
