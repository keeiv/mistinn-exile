package life.shizune.mistinn.dragon;

import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;

/**
 * How bad a place is to be left standing at: for every move, and every place about it, what the move costs somebody who
 * stays there while it is aimed at them. The dragon goes by it to see one move further than the one it is choosing: a blow
 * that is dodged to a bad place is worth something all the same.
 */
final class DragonHeat {
	/** How far apart the places are, and how far round and ahead they go. */
	private static final double APART = 1.5;
	private static final double SIDE = 24.0;
	private static final double BEHIND = -24.0;
	private static final double AHEAD = 48.0;
	private static final int ACROSS = (int) (2.0 * SIDE / APART) + 1;
	private static final int ALONG = (int) ((AHEAD - BEHIND) / APART) + 1;

	private static CompletableFuture<Map<DragonMove, float[]>> known;

	private DragonHeat() {
	}

	/** Sets it going, once it is known where the blows go. */
	static synchronized CompletableFuture<Map<DragonMove, float[]>> learn() {
		if (known == null) {
			known = DragonReach.learn().thenApplyAsync(ways -> {
				Map<DragonMove, float[]> all = new EnumMap<>(DragonMove.class);
				ways.keySet().forEach(move -> all.put(move, go(move)));
				for (DragonMove move : new DragonMove[] {DragonMove.BREATH_LINE}) {
					all.put(move, go(move));
				}
				return all;
			});
		}
		return known;
	}

	/** Whether all is gone through, and it can choose by it. */
	static boolean ready() {
		return learn().isDone();
	}

	private static float[] go(final DragonMove move) {
		float[] heat = new float[ACROSS * ALONG];
		for (int i = 0; i < ACROSS; i++) {
			for (int k = 0; k < ALONG; k++) {
				double x = -SIDE + i * APART;
				double z = BEHIND + k * APART;
				DragonComing blow = DragonComing.of(move, aimX(move, x), aimZ(move, z), 1.0F, SaltFire.NONE, false);
				if (blow != null) {
					heat[i * ALONG + k] = blow.harm(new Stays(x, z), 0.0);
				}
			}
		}
		return heat;
	}

	/** The nearest to this that the move can be aimed at. */
	static double aimX(final DragonMove move, final double x) {
		double least = Double.MAX_VALUE;
		double most = -Double.MAX_VALUE;
		for (DragonReach.Way way : DragonReach.of(move)) {
			least = Math.min(least, way.aimX);
			most = Math.max(most, way.aimX);
		}
		return least > most ? x : Math.clamp(x, least - 1.5, most + 1.5);
	}

	static double aimZ(final DragonMove move, final double z) {
		double least = Double.MAX_VALUE;
		double most = -Double.MAX_VALUE;
		for (DragonReach.Way way : DragonReach.of(move)) {
			least = Math.min(least, way.aimZ);
			most = Math.max(most, way.aimZ);
		}
		return least > most ? z : Math.clamp(z, least - 1.5, most + 1.5);
	}

	/** What a move costs somebody left standing here. */
	static float of(final DragonMove move, final double x, final double z) {
		float[] heat = learn().getNow(Map.of()).get(move);
		int i = (int) Math.round((x + SIDE) / APART);
		int k = (int) Math.round((z - BEHIND) / APART);
		return heat == null || i < 0 || k < 0 || i >= ACROSS || k >= ALONG ? 0.0F : heat[i * ALONG + k];
	}

	/** How good it is for the dragon that somebody is left here, by the best it could then do and a little by the next best. */
	static double worth(final double x, final double z, final Predicate<DragonMove> may) {
		float best = 0.0F;
		float next = 0.0F;
		for (Map.Entry<DragonMove, float[]> each : learn().getNow(Map.of()).entrySet()) {
			if (!may.test(each.getKey())) {
				continue;
			}
			float here = of(each.getKey(), x, z);
			if (here > best) {
				next = best;
				best = here;
			} else if (here > next) {
				next = here;
			}
		}
		return best * 0.8 + next * 0.2;
	}

	/** Somebody who stays where they are. */
	private record Stays(double x, double z) implements DragonReach.Path {
		@Override
		public void at(final float time, final double[] into) {
			into[0] = this.x;
			into[1] = 0.0;
			into[2] = this.z;
		}
	}
}
