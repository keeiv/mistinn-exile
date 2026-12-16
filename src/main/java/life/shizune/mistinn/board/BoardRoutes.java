package life.shizune.mistinn.board;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.world.phys.Vec3;

/**
 * The ways about the board, for whatever has to find one: every bend of every road is a place, joined to the next
 * along its road, across the three crossings, and round each heart to the row behind it. A way is found from place
 * to place along these and walked in straight lines, which the roads allow; nothing on the board looks for a path
 * through the salt between them.
 */
public final class BoardRoutes {
	private static final List<Vec3> PLACES = new ArrayList<>();
	private static final List<List<Integer>> JOINS = new ArrayList<>();

	static {
		for (BoardGround.Road road : BoardGround.ROADS) {
			List<Vec3> points = road.points();
			for (int i = 0; i + 1 < points.size(); i++) {
				join(points.get(i), points.get(i + 1));
			}
		}
		double y = BoardGround.FLOOR + 1.0;
		double[] across = {-86.5 + 1.0, -41.5, 0.5, 42.5, 86.5};
		for (int i = 0; i + 1 < across.length; i++) {
			join(new Vec3(Math.floor(across[i]) + 0.5, y, 0.5), new Vec3(Math.floor(across[i + 1]) + 0.5, y, 0.5));
		}
		for (int sx = -1; sx <= 1; sx += 2) {
			for (int sz = -1; sz <= 1; sz += 2) {
				join(new Vec3(sx * 84 + 0.5, y, sz * 44 + 0.5), new Vec3(sx * 38 + 0.5, y, sz * 40 + 0.5));
			}
		}
		for (Board.Side side : Board.Side.values()) {
			// round the heart, on either hand, to the row its pieces are pressed on
			Vec3 gate = at(side, 0, BoardGround.GATE_Z);
			Vec3 row = at(side, 0, BoardGround.PRESS_Z - 3);
			for (int hand = -1; hand <= 1; hand += 2) {
				Vec3 beside = at(side, hand * 9, BoardGround.HEART_Z);
				join(gate, beside);
				join(beside, row);
			}
		}
	}

	private BoardRoutes() {
	}

	private static Vec3 at(final Board.Side side, final int x, final int z) {
		return new Vec3(side.z * x + 0.5, BoardGround.FLOOR + 1.0, side.z * z + 0.5);
	}

	private static int place(final Vec3 at) {
		for (int i = 0; i < PLACES.size(); i++) {
			if (PLACES.get(i).distanceToSqr(at) < 1.0) {
				return i;
			}
		}
		PLACES.add(at);
		JOINS.add(new ArrayList<>());
		return PLACES.size() - 1;
	}

	private static void join(final Vec3 one, final Vec3 other) {
		int a = place(one);
		int b = place(other);
		if (a != b && !JOINS.get(a).contains(b)) {
			JOINS.get(a).add(b);
			JOINS.get(b).add(a);
		}
	}

	/** The row a side's pieces are pressed on, as a place to walk to. */
	public static Vec3 home(final Board.Side side) {
		return at(side, 0, BoardGround.PRESS_Z - 3);
	}

	/** The place nearest to somewhere. */
	private static int nearest(final Vec3 from) {
		int best = 0;
		for (int i = 1; i < PLACES.size(); i++) {
			if (PLACES.get(i).distanceToSqr(from) < PLACES.get(best).distanceToSqr(from)) {
				best = i;
			}
		}
		return best;
	}

	/**
	 * A way from somewhere to somewhere else: the bends to walk by, in order, and the end itself last. Two places
	 * near enough, with open ground all the way between, are walked straight.
	 */
	public static List<Vec3> way(final Vec3 from, final Vec3 to) {
		List<Vec3> way = new ArrayList<>();
		if (from.distanceToSqr(to) < 20.0 * 20.0 && clear(from, to)) {
			way.add(to);
			return way;
		}
		int start = nearest(from);
		int end = nearest(to);
		double[] cost = new double[PLACES.size()];
		int[] came = new int[PLACES.size()];
		boolean[] done = new boolean[PLACES.size()];
		Arrays.fill(cost, Double.MAX_VALUE);
		Arrays.fill(came, -1);
		cost[start] = 0.0;
		for (int round = 0; round < PLACES.size(); round++) {
			int at = -1;
			for (int i = 0; i < PLACES.size(); i++) {
				if (!done[i] && cost[i] < Double.MAX_VALUE && (at < 0 || cost[i] < cost[at])) {
					at = i;
				}
			}
			if (at < 0 || at == end) {
				break;
			}
			done[at] = true;
			for (int next : JOINS.get(at)) {
				double through = cost[at] + PLACES.get(at).distanceTo(PLACES.get(next));
				if (through < cost[next]) {
					cost[next] = through;
					came[next] = at;
				}
			}
		}
		List<Vec3> back = new ArrayList<>();
		for (int at = end; at >= 0; at = came[at]) {
			back.add(PLACES.get(at));
		}
		for (int i = back.size() - 1; i >= 0; i--) {
			way.add(back.get(i));
		}
		// no going back to a bend already behind: the second is walked to straight when the ground allows
		while (way.size() > 1 && clear(from, way.get(1)) && from.distanceTo(way.get(1)) <= from.distanceTo(way.get(0)) + way.get(0).distanceTo(way.get(1)) + 0.1) {
			way.remove(0);
		}
		if (way.isEmpty() || way.getLast().distanceToSqr(to) > 1.0) {
			way.add(to);
		}
		return way;
	}

	/** Whether the straight line between two places keeps to open ground. */
	public static boolean clear(final Vec3 from, final Vec3 to) {
		double length = from.distanceTo(to);
		int steps = Math.max(1, (int) Math.ceil(length / 1.5));
		for (int i = 0; i <= steps; i++) {
			Vec3 at = from.lerp(to, i / (double) steps);
			if (!free(at)) {
				return false;
			}
		}
		return true;
	}

	/** How far a place is from the middle of the nearer heart. */
	public static double toHeart(final Vec3 at) {
		return Math.hypot(at.x - 0.5, Math.abs(at.z - 0.5) - BoardGround.HEART_Z);
	}

	/** Whether a place is open ground a body can stand on: on the board's open cells, and not inside a heart. */
	public static boolean free(final Vec3 at) {
		// a heart stands in the middle of its court: nothing walks through it
		return BoardGround.open((int) Math.floor(at.x), (int) Math.floor(at.z)) && !inHeart(at);
	}

	/** Whether a place is inside a heart, where nothing walks. */
	public static boolean inHeart(final Vec3 at) {
		return Math.abs(at.x - 0.5) < 2.6 && Math.abs(Math.abs(at.z - 0.5) - BoardGround.HEART_Z) < 2.6;
	}

	/** The place a given share of the way along a road, as {@code side} walks it from its own gate. */
	public static Vec3 along(final BoardGround.Road road, final Board.Side side, final double share) {
		List<Vec3> points = road.from(side);
		double whole = 0.0;
		for (int i = 0; i + 1 < points.size(); i++) {
			whole += points.get(i).distanceTo(points.get(i + 1));
		}
		double left = whole * Math.clamp(share, 0.0, 1.0);
		for (int i = 0; i + 1 < points.size(); i++) {
			double length = points.get(i).distanceTo(points.get(i + 1));
			if (left <= length) {
				return points.get(i).lerp(points.get(i + 1), left / length);
			}
			left -= length;
		}
		return points.getLast();
	}

	/** How far along a road a place is, as {@code side} walks it: 0 at its own gate, 1 at the other's. */
	public static double share(final BoardGround.Road road, final Board.Side side, final Vec3 at) {
		List<Vec3> points = road.from(side);
		double whole = 0.0;
		double best = Double.MAX_VALUE;
		double bestAlong = 0.0;
		for (int i = 0; i + 1 < points.size(); i++) {
			Vec3 a = points.get(i);
			Vec3 b = points.get(i + 1);
			Vec3 span = b.subtract(a);
			double t = Math.clamp(at.subtract(a).dot(span) / span.lengthSqr(), 0.0, 1.0);
			double away = a.add(span.scale(t)).distanceToSqr(at);
			if (away < best) {
				best = away;
				bestAlong = whole + t * span.length();
			}
			whole += span.length();
		}
		return bestAlong / whole;
	}

	/** How far a place is from a road. */
	public static double off(final BoardGround.Road road, final Vec3 at) {
		Vec3 on = along(road, Board.Side.LAMP, share(road, Board.Side.LAMP, at));
		return Math.sqrt((on.x - at.x) * (on.x - at.x) + (on.z - at.z) * (on.z - at.z));
	}
}
