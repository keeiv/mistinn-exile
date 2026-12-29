package life.shizune.mistinn.comrade;

import java.util.List;
import life.shizune.mistinn.dragon.DragonOmen;
import life.shizune.mistinn.stamina.StaminaService;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Which blow they give next: the one that does most for the time it takes, out of those that would meet something where they
 * stand and that they could still get out of whatever is coming after. Of two as good, the one they have not done for longer.
 */
final class ComradeArts {
	/** What having left one alone for a while adds to it, at most, and how long that while is. */
	private static final double FRESH = 0.7;
	private static final double WHILE = 500.0;
	/** What one has to be worth beside doing nothing. */
	private static final double LEAST = 0.4;
	private static final double WIDE = 0.4;
	/** How long they keep what is in hand before they have the next of what they brought out, and what doing that is worth to them. */
	private static final int HANDS = 400;
	private static final double SWAPS = 1.5;
	private static final int RELAYS = 240;
	/** From when on a song is wanted enough for them to have the horn out for it, and how soon they do. */
	private static final double CALLED = 0.5;
	private static final int SOONER = 120;
	/** What it is worth to them that a blow has the notes in it for the song they are working at. */
	private static final double SONGS = 1.6;
	/** How long goes by between two of them, in ticks, and how little having left one alone counts for while the dragon lies open. */
	private static final int BETWEEN = 22;
	private static final double OPEN = 0.3;

	private ComradeArts() {
	}

	/** The blow to give now at this part of it, or null for none. */
	static @Nullable ComradeMove best(final Comrade self, final @Nullable DragonOmen omen, final long now, final AABB part) {
		ComradeMove best = null;
		double most = LEAST;
		float open = omen != null && omen.open() ? omen.left(now) : 0.0F;
		for (ComradeMove move : ComradeMove.values()) {
			if (!offers(self, move) || !self.breath.has(move.price + (open > 1.0F ? 0.0F : StaminaService.ROLL))) {
				continue;
			}
			double lands = lands(self, move, part);
			if (lands <= 0.0) {
				continue;
			}
			double fresh = FRESH * Math.min(1.0, self.since(move) / WHILE) + (move.kind == ComradeMove.Kind.SWAP ? SWAPS + self.horn.calls() : 0.0) + SONGS * self.horn.brings(move);
			double worth = open > 0.5F ? within(move, lands, open * 20.0) + fresh * OPEN : lands / (move.free + 6) * 1.6 + fresh;
			if (worth > most && safe(self, omen, now, move)) {
				most = worth;
				best = move;
			}
		}
		return best;
	}

	/** What it comes to over all the while the dragon lies open: as many of them as there is time for, and nothing for one that is not done by then. */
	private static double within(final ComradeMove move, final double lands, final double open) {
		if (move.free > open + 4.0) {
			return lands / (move.free + 6) * 0.8;
		}
		int times = 1 + (int) ((open + 4.0 - move.free) / (move.free + BETWEEN));
		return lands * times / Math.max(open, 24.0) * 2.4;
	}

	/** Whether it is theirs to do at all, with what is in hand and what else they brought. */
	private static boolean offers(final Comrade self, final ComradeMove move) {
		if (!move.fits(self.who(), self.arm())) {
			return false;
		}
		boolean more = self.arms().size() > 1;
		return switch (move) {
			case CHANGE -> more && !self.horn.busy() && self.armed() >= (self.horn.calls() > CALLED ? SOONER : HANDS);
			case RELAY -> more && !self.horn.busy() && self.rested(move, RELAYS);
			default -> move.kind == ComradeMove.Kind.BLOW;
		};
	}

	/** What of it would land on this part, done from where they stand. */
	static double lands(final Comrade self, final ComradeMove move, final AABB part) {
		Vec3 forward = toward(self.position(), part);
		Vec3 right = new Vec3(-forward.z, 0.0, forward.x);
		List<ComradeArm> arms = self.arms();
		double sum = 0.0;
		for (ComradeMove.Hit hit : move.hits) {
			double[] by = move.carried(hit.tick(), 0.0);
			Vec3 at = self.position().add(forward.scale(by[0])).add(right.scale(by[1])).add(0.0, 1.2, 0.0);
			ComradeArm with = arms.get(Math.clamp(move.held(hit.tick()), 0, arms.size() - 1));
			boolean lands = hit.of() == ComradeMove.Of.LATE ? sum > 0.0 : Math.sqrt(part.distanceToSqr(at)) <= move.reach(hit, with) - 0.25;
			sum += lands ? hit.harm() : 0.0;
		}
		return sum;
	}

	static Vec3 toward(final Vec3 from, final AABB part) {
		Vec3 way = part.getCenter().subtract(from).multiply(1.0, 0.0, 1.0);
		return way.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 0.0, 1.0) : way.normalize();
	}

	/** Whether nothing comes to them before they could be off again, and there is a way out of what comes after that. */
	private static boolean safe(final Comrade self, final @Nullable DragonOmen omen, final long now, final ComradeMove move) {
		if (omen != null && omen.roars(self.position(), now) < move.free * 0.05F) {
			// they would be caught by its roar with their arms full
			return false;
		}
		if (omen == null || !omen.comes(now)) {
			return true;
		}
		AABB part = self.mind.post.at(self.dragon());
		Vec3 forward = part == null ? self.faces() : toward(self.position(), part);
		ComradeWays.Does does = new ComradeWays.Does(self.position(), forward, move, 0.0F, 0.0);
		float free = move.free * 0.05F;
		float falls = omen.first(does, now, WIDE);
		if (falls > 90.0F) {
			return true;
		}
		if (falls < free + 0.1F) {
			return false;
		}
		return ComradeDodge.best(self, omen, now, does.at(free), falls, free, self.position()).harm() <= 0.0F;
	}
}
