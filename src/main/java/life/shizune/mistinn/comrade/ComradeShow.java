package life.shizune.mistinn.comrade;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.dragon.DragonMove;
import life.shizune.mistinn.dragon.DragonOmen;
import life.shizune.mistinn.dragon.WhiteDragon;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What they are looked at for, and when it is done: only while the hunter has them in view, one of them at a time and not
 * often, with nothing great about them, where there is time for the whole of it and nothing falls on them on the way. Each
 * has its own occasion besides. Of several that would do, the one left alone the longest.
 */
final class ComradeShow {
	/** One to be done now: which way, and how far off what it goes to is. */
	record Cue(ComradeMove move, Vec3 way, float far) {
	}

	/** How long one of theirs is left alone, in ticks. */
	private static final int AGAIN = 900;
	/** How near and how far off the hunter sees them well, and how far to the side. */
	static final double NEAR = 3.6;
	private static final double FAR = 25.0;
	static final double SEEN = 0.55;
	/** The hunter this far from the dragon is under nothing that goes up over it. */
	private static final double CLEAR = 12.0;
	/** The soonest anything falls once the dragon is out of what it is at, in seconds. */
	private static final float SOONEST = 1.5F;
	/** How long before it reaches them a lamp is let come on and cut through, in seconds. */
	private static final float COMES = 1.35F;
	private static final float COME = 1.15F;
	/** How many blows are owed for before they are paid for. */
	private static final int OWED = 3;
	/** How far off a pillar can be for somebody to go up it, from its face, and where they would rather stand. */
	private static final double STAIR = 5.0;
	private static final double STAIRS = 2.9;
	private static final double WALK = 12.0;
	private static final double WIDE = 0.4;
	private static final Set<DragonMove> WINDS = EnumSet.of(DragonMove.LAND, DragonMove.TAKE_OFF, DragonMove.HANG_BEAT);

	private ComradeShow() {
	}

	/** The one to do now at this part of it, or null for none. */
	static @Nullable Cue best(final Comrade self, final @Nullable DragonOmen omen, final long now, final AABB part) {
		if (omen == null || !may(self, now)) {
			return null;
		}
		Cue best = null;
		long longest = AGAIN;
		Vec3 way = ComradeArts.toward(self.position(), part);
		for (ComradeMove move : ComradeMove.values()) {
			if (move.kind != ComradeMove.Kind.SHOW || move == ComradeMove.THROUGH_FIRE || !can(self, move) || self.since(move) <= longest) {
				continue;
			}
			double far = far(self, omen, move, part, way);
			if (far >= 0.0 && fits(self, omen, now, new ComradeWays.Does(self.position(), way, move, 0.0F, far))) {
				longest = self.since(move);
				best = new Cue(move, way, (float) far);
			}
		}
		return best;
	}

	/** Whether this lamp is to be let come on, and cut through as it does. */
	static boolean through(final Comrade self, final DragonOmen.Flight flight, final long now) {
		ComradeMove move = ComradeMove.THROUGH_FIRE;
		return flight.left() <= COMES && flight.left() >= COME && self.since(move) > AGAIN && can(self, move) && may(self, now);
	}

	/** Whether there is to be one of them at all now, and the hunter would see it. */
	private static boolean may(final Comrade self, final long now) {
		LivingEntity hunter = self.hunter();
		WhiteDragon dragon = self.dragon();
		if (hunter == null || dragon == null || self.band() == null || !self.band().shows(now)) {
			return false;
		}
		Vec3 off = self.position().subtract(hunter.position());
		double far = off.horizontalDistance();
		if (far < NEAR || far > FAR || off.normalize().dot(hunter.getLookAngle()) < SEEN) {
			return false;
		}
		return dragon.crossed(hunter.getEyePosition(), self.getEyePosition(), 0.0) == null;
	}

	/** When any of theirs was last done, or {@code least} for never; and whether there is one they could do with what is in hand. */
	static boolean has(final Comrade self) {
		for (ComradeMove move : ComradeMove.values()) {
			if (move.kind == ComradeMove.Kind.SHOW && move != ComradeMove.THROUGH_FIRE && move != ComradeMove.RELAY_THREE && self.since(move) > AGAIN && can(self, move)) {
				return true;
			}
		}
		return false;
	}

	/** Whether it is theirs, and they have the breath, and nobody stands under it. */
	private static boolean can(final Comrade self, final ComradeMove move) {
		return move.fits(self.who(), self.arm()) && self.breath.has(move.price) && (!move.high() || clear(self));
	}

	private static boolean clear(final Comrade self) {
		LivingEntity hunter = self.hunter();
		return hunter == null || ComradePost.flat(hunter.position(), self.dragon().position()) > CLEAR || self.band().archer();
	}

	/** How far off what it goes to is, 0 where that is no matter, and less than nothing when this is not the time or the place for it. */
	private static double far(final Comrade self, final DragonOmen omen, final ComradeMove move, final AABB part, final Vec3 way) {
		double off = Math.sqrt(part.distanceToSqr(self.position().add(0.0, 1.0, 0.0)));
		boolean met = switch (move) {
			case PIN_SHADOW -> off > 4.5 && off < 11.0 && part.minY - self.getY() < 2.7;
			case SHIELD_TOSS -> off > 4.0 && off < 12.0;
			case THREE_BEATS -> off > 4.0 && off < 21.0;
			case ARROW_STEP -> ComradePost.flat(self.position(), self.dragon().position()) > 14.0;
			case PILLAR_FLIP -> true;
			case SETTLE -> self.owed(false) >= OWED && lands(self, move, part);
			case HORN_WIND -> WINDS.contains(omen.move) && off < 9.0;
			case RELAY_THREE -> self.arms().size() > 2 && self.since(move) > 90000L && lands(self, move, part);
			default -> lands(self, move, part);
		};
		return !met ? -1.0 : move == ComradeMove.PILLAR_FLIP ? behind(self, way) : move.nominal() > 0.0 ? off : 0.0;
	}

	private static boolean lands(final Comrade self, final ComradeMove move, final AABB part) {
		return ComradeArts.lands(self, move, part) >= 0.6 * move.harm();
	}

	/** Whether there is time for it, nothing falls on them in the course of it, and there is a place to stand at the end. */
	private static boolean fits(final Comrade self, final DragonOmen omen, final long now, final ComradeWays.Does does) {
		float settled = does.move().settled() * 0.05F;
		if (omen.left(now) + SOONEST < settled || omen.harm(does, now, WIDE) > 0.0F || omen.roars(self.position(), now) < settled) {
			return false;
		}
		Vec3 ends = does.at(does.move().length * 0.05F);
		AABB there = self.getBoundingBox().move(ends.subtract(self.position()));
		return self.stands(ends) && !does.move().passes() || self.stands(ends) && DragonOmen.spots(self.dragon()).stream().noneMatch(spot -> spot.box().intersects(there));
	}

	// ── A pillar to go up ──────────────────────────────────────────

	/** How far the face of the pillar behind them is, if there is one there and near enough; less than nothing if not. */
	private static double behind(final Comrade self, final Vec3 way) {
		for (Vec3 pillar : DragonOmen.pillars(self.dragon())) {
			Vec3 back = pillar.subtract(self.position()).multiply(1.0, 0.0, 1.0);
			double face = back.length() - face(back);
			if (back.normalize().dot(way) < -0.94 && face > 2.0 && face < STAIR) {
				return face - 0.3;
			}
		}
		return -1.0;
	}

	/** How far from its middle the face of a pillar is, this way. */
	private static double face(final Vec3 way) {
		Vec3 flat = way.normalize();
		return 1.5 / Math.max(Math.abs(flat.x), Math.abs(flat.z));
	}

	/** Where to be for going up a pillar, when it is time to do that again and there is one within a walk; null for no such place. */
	static @Nullable Vec3 stair(final Comrade self, final long now) {
		ComradeMove move = ComradeMove.PILLAR_FLIP;
		if (self.arm() != ComradeArm.BOW || self.since(move) <= AGAIN || self.band() == null || !self.band().shows(now) || !can(self, move)) {
			return null;
		}
		List<Vec3> pillars = DragonOmen.pillars(self.dragon());
		Vec3 best = null;
		double least = WALK;
		for (Vec3 pillar : pillars) {
			Vec3 toward = self.dragon().position().subtract(pillar).multiply(1.0, 0.0, 1.0);
			if (toward.length() < CLEAR) {
				continue;
			}
			Vec3 at = new Vec3(pillar.x, self.getY(), pillar.z).add(toward.normalize().scale(face(toward) + STAIRS));
			double far = ComradePost.flat(at, self.position());
			if (far < least && self.stands(at)) {
				least = far;
				best = at;
			}
		}
		return best;
	}
}
