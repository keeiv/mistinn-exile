package life.shizune.mistinn.thorn;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import life.shizune.mistinn.hunt.BeastTrips;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.SoftSpot;
import life.shizune.mistinn.living.Channel;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 屠: how it goes about another great beast. It has killed every kind there is: it knows where each of them is soft, and whether
 * to an edge or to a weight, and goes for that and for nothing else. One that is off its feet it meets where it is going to
 * come down, one that has wings it goes up after, and one that it has in its jaws it has a use for.
 */
final class ThornButcher {
	/** How far ahead of its feet its jaws shut, its paw comes down and its crown closes, in blocks, and how far a leap of its takes its paws. */
	private static final double JAWS = 13.2;
	private static final double PAWS = 8.6;
	private static final double HOOKS = 15.6;
	private static final double LANDS = 4.6;
	private static final double LEAPS = 15.0;
	private static final double FARTHEST = 30.0;
	/** Nearer than this it has no room to do anything. */
	private static final double CROWDED = 5.5;
	/** Nearer than this, something that is not squarely before it is worth a blow as it stands, if that would cost it at least so much for each second it takes. */
	private static final double CLOSE = 17.0;
	private static final double WORTH = 3.0;
	private static final List<ThornMove> ASIDE = List.of(ThornMove.SNAP, ThornMove.SLAM_LEFT, ThornMove.SLAM_RIGHT, ThornMove.SLAMS, ThornMove.RAKE_LEFT, ThornMove.RAKE_RIGHT,
		ThornMove.TAIL_ROUND_LEFT, ThornMove.TAIL_ROUND_RIGHT, ThornMove.TAIL_DOWN);
	/** How squarely it has to have it before it, in degrees. */
	private static final double SQUARE = 13.0;
	/** How far over the ground something is that has not merely been thrown there. */
	private static final double UP = 6.0;
	/** How long before it takes hold of one again, in ticks. */
	private static final int SEIZES_AGAIN = 170;
	private static final float RUNS = 11.0F;
	/** When it shuts its jaws on one and when it lets go, in seconds; how long what it throws is on the way, in ticks, and how hard that is to stand under. */
	private static final float HAS = 0.8F;
	private static final float LETS_GO = 2.02F;
	private static final int FLIES = 15;
	private static final float FALLS_ON = 13.0F;
	private static final double WEIGHS = 0.08;
	/** The share of the whole of one that it can count on having at once: no less than the first, no more than the second. */
	private static final float LEAST = 0.05F;
	private static final float MOST = 0.24F;
	/** How much of what a leap could do it takes for granted. */
	private static final float SURE = 0.48F;
	/** How long it takes from getting up to coming down on one within a leap of it, in ticks. */
	private static final float COMES_DOWN = 38.0F;

	/** Where something in the air is going to come down, and in how many ticks. */
	record Landing(Vec3 at, int in) {
	}

	private final Thorncrown crown;
	private final ThornWill will;
	private final ThornLie lie;
	private int seizes;
	private @Nullable GreatBeast held;
	private Vec3 grip = Vec3.ZERO;
	private @Nullable GreatBeast thrown;
	private Vec3 going = Vec3.ZERO;
	private int flew;
	private final Set<UUID> under = new HashSet<>();
	/** The blow it struck last and whether that met anything, and those that have met nothing since one last did, whichever side they come from. */
	private @Nullable ThornMove last;
	private boolean landed;
	private final Set<ThornMove> wide = EnumSet.noneOf(ThornMove.class);
	private @Nullable LivingEntity whom;

	ThornButcher(final Thorncrown crown, final ThornWill will, final ThornLie lie) {
		this.crown = crown;
		this.will = will;
		this.lie = lie;
	}

	private SoftSpot soft(final GreatBeast prey) {
		Vec3 feet = this.crown.position();
		return SoftSpot.of(prey, new ThornBlow(this.crown, feet, false), new ThornBlow(this.crown, feet, true), feet);
	}

	/** Whether there is so little left of it that one leap has it, by the time the hunters have taken off what they take off it in a tick till then. */
	boolean fells(final GreatBeast prey, final float theirs) {
		return prey.getHealth() <= this.reaps(prey, theirs);
	}

	/** What will be off this one once it has come down on it: by one leap of its own, and by hunters who take so much off it in a tick. */
	float reaps(final GreatBeast prey, final float theirs) {
		float leap = ThornStrikes.whole(ThornMove.POUNCE) * ThornBlows.BUTCHERS * this.soft(prey).soft() * SURE;
		double runs = Math.max(0.0, this.crown.distanceTo(prey) - FARTHEST) / RUNS * 20.0;
		return Math.clamp(leap + theirs * (COMES_DOWN + (float) runs), prey.getMaxHealth() * LEAST, prey.getMaxHealth() * MOST);
	}

	/** Where this one is going to come down, if it is off its feet and falling. */
	static @Nullable Landing lands(final GreatBeast prey, final ThornLie lie) {
		if (prey.onGround() || prey.isNoGravity() || prey.isInWater()) {
			return null;
		}
		Vec3 at = prey.position();
		Vec3 way = prey.getDeltaMovement();
		for (int in = 1; in < 70; in++) {
			way = way.add(0.0, -WEIGHS, 0.0).multiply(0.91, 0.98, 0.91);
			at = at.add(way);
			float top = lie.top(at.x, at.z, at.y);
			if (!Float.isNaN(top) && at.y <= top) {
				return new Landing(at.with(Direction.Axis.Y, top), in);
			}
		}
		return null;
	}

	/** One tick of going for this one, while it has nothing else in hand; {@code whom} is who it would throw it at. Whether it has begun on a blow. */
	boolean goes(final ServerLevel level, final GreatBeast prey, final ThornSteps steps, final @Nullable LivingEntity whom) {
		this.reckons();
		SoftSpot soft = this.soft(prey);
		Landing down = lands(prey, this.lie);
		Vec3 still = soft.at().subtract(prey.position());
		Vec3 at = down != null ? down.at.add(still) : soft.at().add(prey.getDeltaMovement().multiply(1.0, 0.0, 1.0).scale(12.0));
		Vec3 feet = this.crown.position();
		double[] there = ThornSight.local(feet, this.crown.getYRot(), at);
		double far = Math.hypot(there[0], there[1]);
		double leads = Math.toDegrees(Math.atan2(there[0], there[1]));
		float toward = ThornSteps.yaw(feet, at);
		this.crown.lookAt(prey);
		if ((Math.abs(leads) > SQUARE || far < CROWDED) && far < CLOSE && down == null) {
			ThornMove aside = this.besides(there[0], there[1]);
			if (aside != null) {
				this.begins(prey, aside, at, 1.0F);
				return aside.strikes();
			}
		}
		if (Math.abs(leads) > SQUARE) {
			this.crown.walks(far < 9.0 ? 3.0F : 0.6F, toward, true);
			return false;
		}
		boolean flies = down == null && !prey.onGround() && prey.getY() - feet.y > UP;
		this.whom = whom;
		ThornMove move = flies ? this.rises(far) : this.picks(far, soft.heavy(), whom);
		if (move == null) {
			steps.makes(at, (float) Math.clamp((far - PAWS) * 0.9, 3.0, RUNS), true);
			return false;
		}
		float[] when = ThornStrikes.when(move);
		if (down != null && when != null && down.in > when[0] * 20.0F + 3.0F) {
			// it is there before it, and waits for it to come down
			this.crown.walks(0.0F, toward, true);
			return false;
		}
		float stride = switch (move) {
			case POUNCE -> (float) Math.clamp((far - LANDS) / LEAPS, 0.5, 1.8);
			case SOAR -> (float) Math.clamp((far - 12.0) / move.clip.at(Channel.GO_AHEAD, move.clip.length), 0.2, 3.6);
			default -> 1.0F;
		};
		this.begins(prey, move, at, stride);
		if (move.side(true) == ThornMove.SEIZE_LEFT) {
			this.seizes = this.crown.tickCount + SEIZES_AGAIN;
		}
		return move.strikes() || move == ThornMove.SOAR;
	}

	/** What came of the blow before, now that it is over. */
	private void reckons() {
		if (this.landed) {
			this.wide.clear();
		} else if (this.last != null && this.last.strikes()) {
			this.wide.add(this.last.side(true));
		}
		this.last = null;
		this.landed = false;
	}

	private void begins(final GreatBeast prey, final ThornMove move, final Vec3 at, final float stride) {
		this.last = move;
		this.crown.aimAt(at);
		this.crown.perform(move);
		this.crown.goes(stride, 1.0F);
		this.will.sent(move, false, ahead -> this.soft(prey).at().add(prey.getDeltaMovement().scale(ahead * 0.6)));
	}

	/**
	 * What it does to one that has got where it cannot be faced: under it, beside it or behind it. The one that costs it the
	 * most for the time it takes, or a step back. One that has just gone wide from here would go wide again: with none left
	 * that has not, it turns to face what it is after instead.
	 */
	private @Nullable ThornMove besides(final double left, final double ahead) {
		ThornMove best = null;
		double most = WORTH;
		for (ThornMove move : ASIDE) {
			float[] when = ThornStrikes.when(move);
			if (when == null || this.wide.contains(move.side(true)) || move == ThornMove.TAIL_DOWN && this.crown.broken(ThornPart.TAIL)) {
				continue;
			}
			double worth = ThornHeat.of(move, left, ahead) / (when[0] + 1.0);
			if (worth > most) {
				most = worth;
				best = move;
			}
		}
		boolean room = this.lie.lands(ThornSight.world(this.crown.position(), this.crown.getYRot(), 0.0, -9.0));
		return best != null ? best : Math.hypot(left, ahead) < CROWDED && room ? ThornMove.BACKSTEP : null;
	}

	private @Nullable ThornMove rises(final double far) {
		return far < 44.0 && this.lie.open(this.crown.position(), 20.0) ? ThornMove.SOAR : null;
	}

	private @Nullable ThornMove picks(final double far, final boolean heavy, final @Nullable LivingEntity whom) {
		boolean seizes = this.crown.tickCount >= this.seizes;
		if (far < CROWDED) {
			Vec3 back = ThornSight.world(this.crown.position(), this.crown.getYRot(), 0.0, -9.0);
			return this.lie.lands(back) ? ThornMove.BACKSTEP : ThornMove.PIN;
		}
		if (far < PAWS + 2.2) {
			return ThornMove.PIN;
		}
		if (far < JAWS + 1.4) {
			boolean left = whom != null && ThornWill.toward(this.crown, whom.position()) < 0.0F;
			// what is softer to a weight is worth a step or two more
			return seizes ? ThornMove.SEIZE_LEFT.side(left) : heavy ? null : ThornMove.GORE;
		}
		if (far < HOOKS + 1.4) {
			return ThornMove.GORE;
		}
		return far < FARTHEST ? ThornMove.POUNCE : null;
	}

	// ── What it has in its jaws ────────────────────────────────────

	/** Something of its has met a beast. */
	void met(final GreatBeast prey) {
		this.landed = true;
		if (this.crown.doing().side(true) == ThornMove.SEIZE_LEFT && this.crown.moment() < 1.2F && this.held == null && prey.isAlive()) {
			this.held = prey;
			this.grip = this.crown.where("jaw").subtract(prey.position());
		}
	}

	/** Whatever it has hold of goes where its head goes, and whatever it has thrown goes where that was. */
	void holds(final ServerLevel level) {
		if (this.held != null) {
			GreatBeast prey = this.held;
			if (this.crown.doing().side(true) != ThornMove.SEIZE_LEFT || !prey.isAlive()) {
				this.held = null;
			} else if (this.crown.moment() >= LETS_GO) {
				this.held = null;
				this.throwsIt(level, prey);
			} else if (this.crown.moment() >= HAS) {
				prey.getNavigation().stop();
				prey.setDeltaMovement(Vec3.ZERO);
				prey.fallDistance = 0.0;
				prey.move(MoverType.SELF, this.crown.where("jaw").subtract(this.grip).subtract(prey.position()).scale(0.7));
			}
		}
		if (this.thrown != null) {
			this.flies(level, this.thrown);
		}
	}

	private void throwsIt(final ServerLevel level, final GreatBeast prey) {
		Vec3 from = prey.position();
		Vec3 out = this.crown.where("jaw").subtract(this.crown.position()).multiply(1.0, 0.0, 1.0).normalize().scale(13.0);
		Vec3 to = this.whom != null && this.whom.isAlive() && this.whom.distanceTo(prey) < 26.0F ? this.whom.position() : from.add(out).with(Direction.Axis.Y, this.crown.getY());
		Vec3 way = to.subtract(from);
		this.going = new Vec3(way.x / FLIES, way.y / FLIES + WEIGHS * 0.5 * (FLIES + 1), way.z / FLIES);
		this.thrown = prey;
		this.flew = 0;
		this.under.clear();
	}

	private void flies(final ServerLevel level, final GreatBeast prey) {
		if (!prey.isAlive()) {
			this.thrown = null;
			return;
		}
		prey.setDeltaMovement(Vec3.ZERO);
		prey.fallDistance = 0.0;
		prey.move(MoverType.SELF, this.going);
		this.going = this.going.add(0.0, -WEIGHS, 0.0);
		for (LivingEntity each : level.getEntitiesOfClass(LivingEntity.class, prey.getBoundingBox().inflate(0.3), one -> one != prey && !(one instanceof GreatBeast) && ThornBlows.harms(one))) {
			if (this.under.add(each.getUUID()) && this.crown.crushes(level, each, FALLS_ON, prey.position())) {
				Vec3 way = this.going.multiply(1.0, 0.0, 1.0).normalize();
				each.push(way.x * 0.8, 0.35, way.z * 0.8);
				each.syncVelocity = true;
			}
		}
		if (++this.flew > 3 && prey.onGround() || this.flew > 50) {
			this.thrown = null;
			BeastTrips.trip(prey, level);
		}
	}

	/** Whether it has one in its jaws, or in the air. */
	boolean busy() {
		return this.held != null || this.thrown != null;
	}

	/** Who of those about it would throw one at: the nearest that it could. */
	static @Nullable LivingEntity nearest(final GreatBeast prey, final List<ThornQuarry> hunters) {
		LivingEntity best = null;
		double least = 26.0;
		for (ThornQuarry each : hunters) {
			double far = each.who.distanceTo(prey);
			if (!each.down() && far < least) {
				least = far;
				best = each.who;
			}
		}
		return best;
	}
}
