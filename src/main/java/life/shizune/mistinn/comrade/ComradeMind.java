package life.shizune.mistinn.comrade;

import java.util.EnumSet;
import java.util.Set;
import life.shizune.mistinn.dragon.DragonOmen;
import life.shizune.mistinn.dragon.GhostFire;
import life.shizune.mistinn.dragon.WhiteDragon;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What they make of the fight, moment by moment. Whatever is about to fall on them comes first, then the hunter if the
 * hunter is down, then their own wounds, and only then the dragon. Nothing in it is left to chance: of the ways out they
 * take the cheapest, and of the blows the one that does most and that they can get out of again.
 */
final class ComradeMind {
	/** How long before a blow they begin to do something about it, in seconds. */
	private static final float MINDS = 1.5F;
	/** How long an answer is held to before it is thought through again, in ticks. */
	private static final int HOLDS = 5;
	/** How long they stand off between two things they do, in ticks. */
	private static final int RESTS = 22;
	private static final int HURT = 14;
	private static final int SETTLES = 6;
	/** For how long nothing may be coming for a song to be begun, in seconds; how far from any of it that is done; and how long they wait for the time, and leave it after. */
	private static final float SONG = 3.4F;
	private static final double OFF = 5.5;
	private static final int WAITS = 110;
	private static final int LEAVES = 200;
	/** How near a lamp may come before they do something about it, in seconds. */
	private static final float LAMP = 0.3F;
	/** How far a place is that they run to rather than walk. */
	private static final double RUNS = 3.5;
	private static final double WIDE = 0.4;
	/** How near to where they mean to be is there. */
	private static final double PLACED = 1.2;
	/** How near they have to be to somebody to put their hands on them. */
	private static final double HANDS = 1.8;
	/** How long before its roar goes over them they have their guard up, in seconds. */
	private static final float BRACES = 0.25F;
	private static final float UNDER = 0.16F;
	private static final Set<ComradeMove.Kind> STRIKES = EnumSet.of(ComradeMove.Kind.BLOW, ComradeMove.Kind.SHOW, ComradeMove.Kind.SWAP, ComradeMove.Kind.SLIP);
	/** Where each of them stands with the hunter before it begins: so far to the right, and so far ahead. */
	private static final double[][] BESIDE = {{2.8, -0.6}, {-2.8, -1.4}, {-4.6, 0.2}};

	/** What came of it all, for the tests: blows given and landed, what was got out of, and what was run into. */
	static final class Score {
		int blows;
		int landed;
		int answers;
		int hurts;
		int helps;
		int shows;
	}

	private final Comrade self;
	final ComradePost post;
	final Score score = new Score();
	private ComradeDodge.@Nullable Answer answer;
	private @Nullable DragonOmen about;
	private long answered;
	private long due;
	private int rests;
	/** The lamp they are letting come on. */
	private @Nullable GhostFire fire;
	/** Since when they have been waiting for the time to blow what they have the notes of. */
	private long waits;

	ComradeMind(final Comrade self) {
		this.self = self;
		this.post = new ComradePost(self);
	}

	/** What their eyes are on. */
	Vec3 looks() {
		WhiteDragon dragon = this.self.dragon();
		ServerPlayer down = this.self.band() == null ? null : this.self.band().down();
		if (down != null && this.self.distanceTo(down) < 5.0F) {
			return down.position();
		}
		return dragon == null ? this.self.getEyePosition().add(this.self.faces()) : dragon.where("head");
	}

	/** What they turn to as they strike. */
	Vec3 aims() {
		WhiteDragon dragon = this.self.dragon();
		if (this.fire != null && this.fire.isAlive() && this.self.move() == ComradeMove.THROUGH_FIRE) {
			return this.fire.position();
		}
		if (this.self.hunter() != null && (this.self.move() == ComradeMove.PLATFORM || this.self.move() == ComradeMove.SILK_SAVE)) {
			return this.self.hunter().position();
		}
		AABB part = dragon == null ? null : this.post.at(dragon);
		return part == null ? this.looks() : part.getCenter();
	}

	void cut(final boolean landed) {
		this.score.blows++;
		if (landed) {
			this.score.landed++;
		}
	}

	void hurt(final float lost) {
		if (lost > 0.0F) {
			this.score.hurts++;
			this.rests = Math.max(this.rests, HURT);
		}
	}

	void ended(final ComradeMove move) {
		if (move.kind == ComradeMove.Kind.PLAY) {
			this.rests = Math.max(this.rests, SETTLES);
		}
		if (STRIKES.contains(move.kind)) {
			// wherever they have just struck from is where they are looked for
			this.post.leaves(this.self.position());
			this.rests = (int) Math.round(RESTS * this.self.flesh.hurt().breath());
		}
	}

	/** What they had in mind is nothing any more. */
	void forgets() {
		this.answer = null;
		this.about = null;
	}

	void tick(final ServerLevel level) {
		WhiteDragon dragon = this.self.dragon();
		if (this.rests > 0) {
			this.rests--;
		}
		LivingEntity hunter = this.self.hunter();
		if (this.self.leaving()) {
			Vec3 out = hunter == null ? this.self.faces().scale(-1.0) : this.self.position().subtract(hunter.position().add(hunter.getLookAngle().scale(6.0)));
			this.self.feet.go(this.self.position().add(out.multiply(1.0, 0.0, 1.0).normalize().scale(6.0)), false);
			return;
		}
		if (dragon == null) {
			this.self.feet.stop();
			return;
		}
		if (DragonOmen.waits(dragon)) {
			// it lets them come: up beside the hunter, and no further
			if (hunter != null) {
				Vec3 ahead = hunter.getLookAngle().multiply(1.0, 0.0, 1.0).normalize();
				Vec3 right = new Vec3(-ahead.z, 0.0, ahead.x);
				this.self.feet.go(hunter.position().add(right.scale(BESIDE[this.self.who().ordinal()][0])).add(ahead.scale(BESIDE[this.self.who().ordinal()][1])), false);
			}
			return;
		}
		this.self.eyes.look(dragon);
		long now = level.getGameTime();
		DragonOmen omen = this.self.eyes.omen();
		if (this.self.band() != null) {
			this.self.band().sees(omen, now);
		}
		ComradeMove move = this.self.move();
		ComradeAids aids = this.self.band() == null ? null : this.self.band().aids();
		if (aids != null && (move == null || move.kind == ComradeMove.Kind.BLOW || this.breaks(move)) && aids.hauls(this.self, dragon, omen, now)) {
			this.forgets();
			return;
		}
		if (move != null && !this.breaks(move)) {
			return;
		}
		if (this.lamp(dragon, now) || this.danger(omen, now) || this.braces(dragon, omen, now) || move != null) {
			return;
		}
		if (this.helps(omen, now) || aids != null && aids.begins(this.self, dragon, omen, now)) {
			return;
		}
		if (this.gathers(dragon, now) || this.tends(omen, now) || this.plays(dragon, omen, now)) {
			return;
		}
		this.fights(dragon, omen, now);
	}

	/** Whether they could be off again out of what they are at. */
	private boolean breaks(final ComradeMove move) {
		return switch (move.kind) {
			case TEND, HELP, PLAY -> true;
			case DOWN -> false;
			// for nothing but what is about to fall on them
			case SHOW -> this.self.moveTicks() >= move.settled();
			default -> this.self.moveTicks() >= move.free;
		};
	}

	// ── What comes at them ─────────────────────────────────────────

	/** A lamp on its way to them is met as late as they can: turned if they have something to turn it with, stepped out of if not. */
	private boolean lamp(final WhiteDragon dragon, final long now) {
		DragonOmen.Flight flight = this.self.eyes.lamp(dragon);
		if (flight == null) {
			return false;
		}
		Vec3 toward = flight.fire().position().subtract(this.self.position()).multiply(1.0, 0.0, 1.0);
		if (this.self.move() == null && ComradeShow.through(this.self, flight, now)) {
			this.shows(new ComradeShow.Cue(ComradeMove.THROUGH_FIRE, toward, 0.0F), now);
			this.fire = flight.fire();
			this.score.answers++;
			return true;
		}
		if (flight.left() > LAMP) {
			return false;
		}
		if (toward.lengthSqr() < 1.0E-4) {
			return false;
		}
		Vec3 from = toward.normalize();
		ComradeMove guard = ComradeMove.of(ComradeMove.Kind.GUARD, this.self.who(), this.self.arm());
		if (guard != null && this.self.breath.has(guard.price) && this.self.move() != guard) {
			this.self.begins(guard, from);
			this.score.answers++;
			return true;
		}
		return this.rolls(from);
	}

	/** Out to the side of what comes from this way, and to the better of the two; whether they have the breath. */
	private boolean rolls(final Vec3 from) {
		if (!this.self.breath.has(ComradeMove.ROLL_LEFT.price)) {
			return false;
		}
		Vec3 side = new Vec3(-from.z, 0.0, from.x);
		Vec3 wanted = this.post.place().subtract(this.self.position());
		Vec3 way = side.dot(wanted) >= 0.0 ? side : side.scale(-1.0);
		if (!this.self.stands(this.self.position().add(way.scale(ComradeWays.FAR)))) {
			way = way.scale(-1.0);
		}
		this.self.begins(ComradeMove.ROLL_LEFT, way);
		this.score.answers++;
		return true;
	}

	/** Its roar is about to go over them: their guard is up before it does, or if they have none they roll under it. */
	private boolean braces(final WhiteDragon dragon, final @Nullable DragonOmen omen, final long now) {
		float left = omen == null ? 99.0F : omen.roars(this.self.position(), now);
		if (left > BRACES) {
			return false;
		}
		ComradeMove guard = ComradeMove.of(ComradeMove.Kind.GUARD, this.self.who(), this.self.arm());
		Vec3 from = dragon.where("head").subtract(this.self.position()).multiply(1.0, 0.0, 1.0).normalize();
		if (guard == null) {
			return left <= UNDER && this.rolls(from);
		}
		if (!this.self.breath.has(guard.price)) {
			return false;
		}
		this.self.begins(guard, from);
		this.score.answers++;
		return true;
	}

	/** Whatever is about to fall where they are going to be: whether they are taken up with it. */
	private boolean danger(final @Nullable DragonOmen omen, final long now) {
		if (omen == null || !omen.comes(now)) {
			this.forgets();
			return false;
		}
		if (this.answer == null || this.about != omen || now - this.answered >= HOLDS && this.due < now) {
			Vec3 from = this.self.position();
			float falls = omen.first(new ComradeWays.Stand(from), now, WIDE);
			if (falls > MINDS) {
				Vec3 to = this.self.feet.to();
				if (to == null || omen.first(this.goes(from, to), now, WIDE) > MINDS) {
					this.forgets();
					return false;
				}
			}
			if (this.answer == null) {
				this.score.answers++;
			}
			this.answer = ComradeDodge.best(this.self, omen, now, from, Math.min(falls, MINDS), 0.0F, this.post.place());
			this.about = omen;
			this.answered = now;
			this.due = now + Math.round(this.answer.starts() * 20.0F);
		}
		return this.answers(this.answer, now);
	}

	private ComradeWays.Run goes(final Vec3 from, final Vec3 to) {
		Vec3 off = to.subtract(from).multiply(1.0, 0.0, 1.0);
		return new ComradeWays.Run(from, off.lengthSqr() < 1.0E-4 ? Vec3.ZERO : off.normalize(), off.length(), 0.0F, ComradeFeet.WALK * 20.0);
	}

	private boolean answers(final ComradeDodge.Answer now, final long time) {
		if (now.move() != null) {
			if (time < this.due) {
				this.self.feet.stop();
				return true;
			}
			ComradeMove move = now.move();
			this.forgets();
			this.self.begins(move, now.way());
			return true;
		}
		if (now.most() <= 0.0) {
			this.self.feet.stop();
			return true;
		}
		if (this.self.move() != null) {
			this.self.ends();
		}
		this.self.feet.go(this.self.position().add(now.way().scale(Math.max(1.0, now.most()))), true);
		return true;
	}

	// ── The hunter, and themselves ─────────────────────────────────

	private boolean helps(final @Nullable DragonOmen omen, final long now) {
		ComradeBand band = this.self.band();
		LivingEntity down = band == null ? null : band.down();
		if (down != null && !band.goes(this.self)) {
			return false;
		}
		if (down == null && band != null && (omen == null || !omen.comes(now) || omen.open())) {
			down = band.lies(this.self);
		}
		if (down == null) {
			return false;
		}
		if (this.self.distanceTo(down) > HANDS) {
			this.self.feet.go(down.position(), true);
		} else {
			this.score.helps++;
			this.self.begins(ComradeMove.HELP, down.position().subtract(this.self.position()));
		}
		return true;
	}

	/** They tend themselves where nothing falls for as long as it takes. */
	private boolean tends(final @Nullable DragonOmen omen, final long now) {
		ComradeMove wants = this.self.kit.wants();
		if (wants == null) {
			return false;
		}
		WhiteDragon dragon = this.self.dragon();
		Vec3 away = this.self.position().subtract(dragon.position()).multiply(1.0, 0.0, 1.0);
		boolean quiet = omen == null || omen.open() || !omen.comes(now) && away.length() > 13.0;
		if (quiet) {
			this.self.begins(wants, away.scale(-1.0));
			return true;
		}
		if (wants == ComradeMove.WHET) {
			return false;
		}
		Vec3 out = this.self.position().add(away.normalize().scale(6.0));
		if (away.length() < 16.0 && this.self.stands(out)) {
			this.self.feet.go(out, true);
			return true;
		}
		return false;
	}

	/** They have been called together for something: a step back, and their eyes on the dragon. */
	private boolean gathers(final WhiteDragon dragon, final long now) {
		if (this.self.band() == null || !this.self.band().chord().holds(this.self, now)) {
			return false;
		}
		Vec3 here = this.self.position();
		AABB nearest = DragonOmen.spots(dragon).get(ComradeActs.nearest(DragonOmen.spots(dragon), here)).box();
		Vec3 away = here.subtract(nearest.getCenter()).multiply(1.0, 0.0, 1.0);
		Vec3 out = here.add((away.lengthSqr() < 0.01 ? this.self.faces().scale(-1.0) : away.normalize()).scale(3.0));
		if (nearest.distanceToSqr(here) < OFF * OFF && this.self.stands(out)) {
			this.self.feet.go(out, true);
		} else {
			this.self.feet.stop();
		}
		return true;
	}

	/**
	 * A song they have the notes of is blown from a little way off, when nothing is about to come there for as long as it takes. They
	 * wait for that, but not for ever; and while the dragon lies open there are better things to do.
	 */
	private boolean plays(final WhiteDragon dragon, final @Nullable DragonOmen omen, final long now) {
		ComradeSong song = this.self.horn.best(now);
		if (song == null || omen != null && omen.open() || now < this.waits) {
			return false;
		}
		if (this.waits == 0L || now - this.waits > WAITS + LEAVES) {
			this.waits = now;
		}
		if (now - this.waits > WAITS) {
			this.waits = now + LEAVES;
			return false;
		}
		Vec3 here = this.self.position();
		AABB nearest = DragonOmen.spots(dragon).get(ComradeActs.nearest(DragonOmen.spots(dragon), here)).box();
		Vec3 away = here.subtract(nearest.getCenter()).multiply(1.0, 0.0, 1.0);
		Vec3 out = here.add((away.lengthSqr() < 0.01 ? this.self.faces().scale(-1.0) : away.normalize()).scale(4.0));
		if (Math.sqrt(nearest.distanceToSqr(here)) < OFF && this.self.stands(out)) {
			if (omen != null && omen.comes(now) && omen.first(this.goes(here, out), now, WIDE) < MINDS) {
				return false;
			}
			this.self.feet.go(out, true);
			return true;
		}
		if (omen != null && omen.comes(now) && omen.first(new ComradeWays.Stand(here), now, WIDE) < SONG) {
			this.self.feet.stop();
			return true;
		}
		this.waits = 0L;
		this.self.horn.begins(song, dragon.position().subtract(here));
		return true;
	}

	/** One of those they are looked at for. */
	private void shows(final ComradeShow.Cue cue, final long now) {
		this.fire = null;
		this.self.band().shown(this.self, now);
		this.self.begins(cue.move(), cue.way(), cue.far());
		this.score.shows++;
		if (cue.move() == ComradeMove.SETTLE) {
			this.self.owed(true);
		}
	}

	// ── The dragon ─────────────────────────────────────────────────

	private void fights(final WhiteDragon dragon, final @Nullable DragonOmen omen, final long now) {
		boolean turn = this.self.band() != null && this.self.band().turn(this.self, now);
		this.post.seen(turn);
		this.post.look(dragon, omen);
		this.self.horn.thinks();
		AABB part = this.post.at(dragon);
		if (part != null && this.rests <= 0) {
			ComradeShow.Cue cue = ComradeShow.best(this.self, omen, now, part);
			if (cue != null) {
				this.shows(cue, now);
				return;
			}
			// whoever's turn it is gets to where they can be seen first
			ComradeMove blow = turn && ComradePost.flat(this.post.place(), this.self.position()) > PLACED ? null : ComradeArts.best(this.self, omen, now, part);
			if (blow != null) {
				this.self.begins(blow, ComradeArts.toward(this.self.position(), part));
				return;
			}
		}
		Vec3 stair = ComradeShow.stair(this.self, now);
		Vec3 place = stair == null ? this.post.place() : stair;
		double far = ComradePost.flat(place, this.self.position());
		if (far < 0.4) {
			this.self.feet.stop();
			return;
		}
		if (omen != null && omen.comes(now) && omen.first(this.goes(this.self.position(), place), now, WIDE) < MINDS) {
			// the way there is about to be struck: it can wait
			this.self.feet.stop();
			return;
		}
		this.self.feet.go(place, far > RUNS && this.self.breath.left() > 34.0F);
	}
}
