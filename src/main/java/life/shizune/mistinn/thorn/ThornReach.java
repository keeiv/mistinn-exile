package life.shizune.mistinn.thorn;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.living.Channel;
import life.shizune.mistinn.living.Clip;
import life.shizune.mistinn.living.Skeleton;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * Where the thorncrown's blows go, gone through beforehand with a body of its own on flat ground: for every move that
 * strikes a hunter, and for a few places it might be aimed at, each hard part of it moment by moment. It is what it knows
 * of itself, and it is only for choosing by; what a blow in fact meets is found out as it is struck.
 */
final class ThornReach {
	/** How finely a move is gone through: as finely as the body itself moves, since the end of its tail goes a block in a step. */
	private static final float STEP = 1.0F / 60.0F;
	/** How many of those it stands and looks at the place first: it never strikes at what it has not turned its head to. */
	private static final int LOOKS = 100;
	/** As big as a hunter is taken to be: from the middle out, and how tall. */
	private static final double WIDE = 0.3;
	private static final double TALL = 1.8;
	/** How long someone just struck is not struck again, in seconds. */
	private static final float SPARED = 0.8F;

	/** Somebody's way through a move: where they are at a moment of it, in the frame of where it was begun, and whether they can be hurt there. */
	interface Path {
		/** Sets where they stand: to its left, up, and ahead of it, in its own metres. */
		void at(float time, double[] into);

		default boolean spared(final float time) {
			return false;
		}
	}

	/** One move aimed at one place. Everything is in the frame it began in: x to its left, z ahead. */
	static final class Way {
		final ThornMove move;
		final float aimX;
		final float aimZ;
		/** The moment of each step kept, and where its points begin among the rest. */
		final float[] time;
		final int[] from;
		final float[] points;
		/** For each point the blow it belongs to, and what that does; a fall is felt along the ground and gets weaker outward. */
		final byte[] blow;
		private final float[] harm;
		private final boolean[] falls;
		/** The ground it takes up, all told: from here to there across, and along. */
		private final float[] over = {Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE};

		private Way(final ThornMove move, final float aimX, final float aimZ, final List<float[]> steps, final float[] harm, final boolean[] falls) {
			this.move = move;
			this.aimX = aimX;
			this.aimZ = aimZ;
			this.harm = harm;
			this.falls = falls;
			this.time = new float[steps.size()];
			this.from = new int[steps.size() + 1];
			for (int i = 0; i < steps.size(); i++) {
				this.time[i] = steps.get(i)[0];
				this.from[i + 1] = this.from[i] + (steps.get(i).length - 1) / 5;
			}
			this.points = new float[this.from[steps.size()] * 4];
			this.blow = new byte[this.from[steps.size()]];
			for (int i = 0; i < steps.size(); i++) {
				float[] step = steps.get(i);
				for (int k = this.from[i], j = 1; k < this.from[i + 1]; k++, j += 5) {
					System.arraycopy(step, j, this.points, k * 4, 4);
					this.blow[k] = (byte) step[j + 4];
					this.over[0] = Math.min(this.over[0], step[j] - step[j + 3]);
					this.over[1] = Math.max(this.over[1], step[j] + step[j + 3]);
					this.over[2] = Math.min(this.over[2], step[j + 2] - step[j + 3]);
					this.over[3] = Math.max(this.over[3], step[j + 2] + step[j + 3]);
				}
			}
		}

		float first() {
			return this.time[0];
		}

		float last() {
			return this.time[this.time.length - 1];
		}

		/** Whether a place is within this far of any ground it takes up. */
		boolean near(final double x, final double z, final double by) {
			return x > this.over[0] - by && x < this.over[1] + by && z > this.over[2] - by && z < this.over[3] + by;
		}

		/** What the move costs somebody who goes this way through it, with its parts thought this much thicker than they are. */
		float harm(final Path path, final double margin) {
			double[] at = new double[3];
			float sum = 0.0F;
			float struckAt = -9.0F;
			int struck = 0;
			for (int i = 0; i < this.time.length; i++) {
				float now = this.time[i];
				if (now < struckAt + SPARED || path.spared(now)) {
					continue;
				}
				path.at(now, at);
				for (int k = this.from[i]; k < this.from[i + 1]; k++) {
					int blow = this.blow[k];
					if ((struck & 1 << blow) != 0) {
						continue;
					}
					float dealt = this.meets(k, at, margin);
					if (dealt > 0.0F) {
						struck |= 1 << blow;
						struckAt = now;
						sum += dealt;
						break;
					}
				}
			}
			return sum;
		}

		private float meets(final int k, final double[] at, final double margin) {
			double dx = Math.max(0.0, Math.abs(this.points[k * 4] - at[0]) - WIDE);
			double dz = Math.max(0.0, Math.abs(this.points[k * 4 + 2] - at[2]) - WIDE);
			double y = this.points[k * 4 + 1];
			float harm = this.harm[this.blow[k]];
			double reach = this.points[k * 4 + 3] + margin;
			if (this.falls[this.blow[k]]) {
				double away = Math.sqrt(dx * dx + dz * dz);
				return away > reach || at[1] > 1.4 ? 0.0F : harm * (float) (1.0 - 0.6 * away / reach);
			}
			double dy = Math.max(0.0, Math.max(at[1] - y, y - at[1] - TALL));
			return dx * dx + dy * dy + dz * dz <= reach * reach ? harm : 0.0F;
		}
	}

	private static @Nullable CompletableFuture<Map<ThornMove, List<Way>>> known;

	private ThornReach() {
	}

	/** Sets the going through going, if it has not been. */
	static synchronized CompletableFuture<Map<ThornMove, List<Way>>> learn() {
		if (known == null) {
			known = CompletableFuture.supplyAsync(ThornReach::all);
		}
		return known;
	}

	/** The way of a move for each place it was aimed at; none until all is gone through. */
	static List<Way> of(final ThornMove move) {
		return learn().getNow(Map.of()).getOrDefault(move, List.of());
	}

	/** The one of a move's ways aimed nearest to here. */
	static @Nullable Way of(final ThornMove move, final double x, final double z) {
		Way best = null;
		double least = Double.MAX_VALUE;
		for (Way way : of(move)) {
			double off = (way.aimX - x) * (way.aimX - x) + (way.aimZ - z) * (way.aimZ - z);
			if (off < least) {
				least = off;
				best = way;
			}
		}
		return best;
	}

	static Map<ThornMove, List<Way>> all() {
		Map<ThornMove, List<Way>> all = new EnumMap<>(ThornMove.class);
		for (ThornMove move : ThornMove.values()) {
			if (move.clip == null || ThornStrikes.when(move) == null || move.butchers() || move == ThornMove.SOAR) {
				continue;
			}
			List<Way> ways = new ArrayList<>();
			for (float[] aim : aims(move)) {
				ways.add(go(new Body(Skeleton.of("thorncrown"), ThornFrame.BUILD, ThornFrame.HOLDS, (x, z, from) -> 0.0), move, move.clip, aim[0], aim[1]));
			}
			all.put(move, List.copyOf(ways));
		}
		return all;
	}

	/** The places worth going through a move for: the one whose blow goes where it is aimed has a good many, the rest one. */
	private static float[][] aims(final ThornMove move) {
		return switch (move) {
			case SNAP -> grid(-5.0F, 5.0F, 5, 9.0F, 16.0F, 4);
			case LUNGE -> grid(-4.0F, 4.0F, 3, 13.0F, 20.0F, 3);
			default -> new float[][] {{0.0F, 12.0F}};
		};
	}

	private static float[][] grid(final float x0, final float x1, final int across, final float z0, final float z1, final int along) {
		float[][] aims = new float[across * along][];
		for (int i = 0; i < across; i++) {
			for (int k = 0; k < along; k++) {
				aims[i * along + k] = new float[] {x0 + (x1 - x0) * i / (across - 1), z0 + (z1 - z0) * k / (along - 1)};
			}
		}
		return aims;
	}

	private static Way go(final Body body, final ThornMove move, final Clip clip, final float aimX, final float aimZ) {
		List<ThornStrikes.Swing> swings = ThornStrikes.swings(move);
		List<ThornStrikes.Fall> falls = ThornStrikes.falls(move);
		float[] harm = new float[swings.size() + falls.size()];
		boolean[] fall = new boolean[harm.length];
		for (int i = 0; i < harm.length; i++) {
			fall[i] = i >= swings.size();
			harm[i] = fall[i] ? falls.get(i - swings.size()).harm() : swings.get(i).harm();
		}
		body.dress = new ThornDress(body.pose.bones);
		ThornFrame.bears(body, 0.1F, true);
		boolean high = clip.moves(Channel.GO_UP) && clip.at(Channel.GO_UP, clip.length) < 0.0F;
		double up = high ? 8.0 : 0.0;
		body.stand(0.0, up, 0.0, 0.0F);
		body.aim(aimX, 1.0, aimZ);
		body.look(aimX, 1.62, aimZ, 1.0F);
		body.airborne = high;
		body.play(null, 0.0F);
		for (int i = 0; i < LOOKS; i++) {
			body.step(0.0, up, 0.0, 0.0F, STEP);
		}
		body.play(clip, 0.0F);
		float last = ThornStrikes.when(move)[1];
		List<float[]> steps = new ArrayList<>();
		double x = 0.0;
		double z = 0.0;
		float yaw = 0.0F;
		int fell = 0;
		for (float t = STEP; t <= last + 0.11F; t += STEP) {
			yaw -= (clip.at(Channel.GO_TURN, t) - clip.at(Channel.GO_TURN, t - STEP)) * (float) (Math.PI / 180.0);
			double ahead = clip.at(Channel.GO_AHEAD, t) - clip.at(Channel.GO_AHEAD, t - STEP);
			double left = clip.at(Channel.GO_LEFT, t) - clip.at(Channel.GO_LEFT, t - STEP);
			x += left * Math.cos(yaw) - ahead * Math.sin(yaw);
			z += left * Math.sin(yaw) + ahead * Math.cos(yaw);
			double y = up + clip.at(Channel.GO_UP, t);
			body.above = (float) y;
			body.airborne = y > 0.35;
			body.step(x, y, z, yaw, STEP);
			boolean falling = fell < falls.size() && t >= falls.get(fell).at();
			List<Float> step = new ArrayList<>(List.of(t));
			for (int i = 0; i < swings.size(); i++) {
				if (t >= swings.get(i).from() && t <= swings.get(i).to()) {
					for (ThornStrikes.Hard hard : swings.get(i).with()) {
						put(step, body, hard, hard.thick(), i);
					}
				}
			}
			if (falling) {
				ThornStrikes.Fall now = falls.get(fell);
				put(step, body, now.under(), now.reach(), swings.size() + fell++);
			}
			if (step.size() > 1) {
				float[] kept = new float[step.size()];
				for (int i = 0; i < kept.length; i++) {
					kept[i] = step.get(i);
				}
				steps.add(kept);
			}
		}
		return new Way(move, aimX, aimZ, steps, harm, fall);
	}

	private static void put(final List<Float> step, final Body body, final ThornStrikes.Hard hard, final float reach, final int blow) {
		Vector3f at = body.pose.point(body.pose.bones.find(hard.bone()), new Vector3f(hard.x(), hard.y(), hard.z()), new Vector3f());
		step.add((float) (body.x + at.x));
		step.add((float) (body.y + at.y));
		step.add((float) (body.z + at.z));
		step.add(reach);
		step.add((float) blow);
	}
}
