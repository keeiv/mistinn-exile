package life.shizune.mistinn.comrade;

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

	private ComradeArts() {
	}

	/** The blow to give now at this part of it, or null for none. */
	static @Nullable ComradeMove best(final Comrade self, final @Nullable DragonOmen omen, final long now, final AABB part) {
		ComradeMove best = null;
		double most = LEAST;
		float open = omen != null && omen.open() ? omen.left(now) : 0.0F;
		for (ComradeMove move : ComradeMove.values()) {
			if (move.kind != ComradeMove.Kind.BLOW || move.arm != self.arm() || !self.breath.has(move.price + (open > 1.0F ? 0.0F : StaminaService.ROLL))) {
				continue;
			}
			double lands = lands(self, move, part);
			if (lands <= 0.0) {
				continue;
			}
			double worth = lands / (move.free + 6) * 1.6 + FRESH * Math.min(1.0, self.since(move) / WHILE);
			if (open > 0.0F && move.free * 0.05F > open + 0.2F) {
				worth -= 0.4;
			}
			if (worth > most && safe(self, omen, now, move)) {
				most = worth;
				best = move;
			}
		}
		return best;
	}

	/** What of it would land on this part, done from where they stand. */
	private static double lands(final Comrade self, final ComradeMove move, final AABB part) {
		Vec3 forward = toward(self.position(), part);
		double sum = 0.0;
		for (ComradeMove.Hit hit : move.hits) {
			double[] by = move.carried(hit.tick());
			Vec3 at = self.position().add(forward.scale(by[0])).add(0.0, 1.2, 0.0);
			sum += Math.sqrt(part.distanceToSqr(at)) <= hit.reach() - 0.25 ? hit.harm() : 0.0;
		}
		return sum;
	}

	static Vec3 toward(final Vec3 from, final AABB part) {
		Vec3 way = part.getCenter().subtract(from).multiply(1.0, 0.0, 1.0);
		return way.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 0.0, 1.0) : way.normalize();
	}

	/** Whether nothing comes to them before they could be off again, and there is a way out of what comes after that. */
	private static boolean safe(final Comrade self, final @Nullable DragonOmen omen, final long now, final ComradeMove move) {
		if (omen == null || !omen.comes(now)) {
			return true;
		}
		AABB part = self.mind.post.at(self.dragon());
		Vec3 forward = part == null ? self.faces() : toward(self.position(), part);
		ComradeWays.Does does = new ComradeWays.Does(self.position(), forward, move, 0.0F);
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
