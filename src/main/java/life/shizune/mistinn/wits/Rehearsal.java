package life.shizune.mistinn.wits;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.living.Channel;
import life.shizune.mistinn.living.Clip;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * Where the blows of one kind of beast go, gone through beforehand with a body of its own on flat ground: for every move of it
 * that strikes a hunter, and for a few places it might be aimed at, each hard part of it moment by moment; and from that, how
 * bad every place about it is to be left standing at. It is what the beast knows of itself, and it is only for choosing by;
 * what a blow in fact meets is found out as it is struck.
 */
public final class Rehearsal {
	/** How finely a move is gone through: as finely as the body itself moves, since the end of a tail goes a block in a step. */
	private static final float STEP = 1.0F / 60.0F;
	/** How many of those it stands and looks at the place first: it never strikes at what it has not turned its head to. */
	private static final int LOOKS = 100;
	/** How high it is held to have begun, for a move that comes down out of the air. */
	private static final double HIGH = 8.0;
	/** How far apart the places are that are asked after, and how far round and ahead they go. */
	private static final double APART = 1.5;
	private static final double SIDE = 24.0;
	private static final double BEHIND = -24.0;
	private static final double AHEAD = 48.0;
	private static final int ACROSS = (int) (2.0 * SIDE / APART) + 1;
	private static final int ALONG = (int) ((AHEAD - BEHIND) / APART) + 1;

	private final Supplier<Body> made;
	private final Consumer<Body> bears;
	private final List<? extends Act> acts;
	private final Function<Act, float[][]> aims;
	private @Nullable CompletableFuture<Known> known;

	/** All that has been found out. */
	private record Known(Map<Act, List<Way>> ways, Map<Act, float[]> heat) {
	}

	/** A body to go through them with and how it bears itself, the moves worth going through, and the places worth aiming each of them at. */
	public Rehearsal(final Supplier<Body> made, final Consumer<Body> bears, final List<? extends Act> acts, final Function<Act, float[][]> aims) {
		this.made = made;
		this.bears = bears;
		this.acts = acts;
		this.aims = aims;
	}

	/** Sets the going through going, if it has not been. */
	public synchronized CompletableFuture<?> learn() {
		if (this.known == null) {
			this.known = CompletableFuture.supplyAsync(this::all);
		}
		return this.known;
	}

	/** Whether all is gone through, and it can choose by it. */
	public boolean ready() {
		return this.learn().isDone();
	}

	private Known known() {
		CompletableFuture<Known> asked = this.known;
		return asked == null ? new Known(Map.of(), Map.of()) : asked.getNow(new Known(Map.of(), Map.of()));
	}

	/** The way of a move for each place it was aimed at; none until all is gone through. */
	public List<Way> of(final Act act) {
		return this.known().ways.getOrDefault(act, List.of());
	}

	/** The one of a move's ways aimed nearest to here. */
	public @Nullable Way of(final Act act, final double x, final double z) {
		return nearest(this.of(act), x, z);
	}

	static @Nullable Way nearest(final List<Way> ways, final double x, final double z) {
		Way best = null;
		double least = Double.MAX_VALUE;
		for (Way way : ways) {
			double off = (way.aimX - x) * (way.aimX - x) + (way.aimZ - z) * (way.aimZ - z);
			if (off < least) {
				least = off;
				best = way;
			}
		}
		return best;
	}

	private Known all() {
		Map<Act, List<Way>> ways = new LinkedHashMap<>();
		Map<Act, float[]> heat = new LinkedHashMap<>();
		for (Act act : this.acts) {
			List<Way> each = new ArrayList<>();
			for (float[] aim : this.aims.apply(act)) {
				each.add(this.go(act, aim[0], aim[1]));
			}
			ways.put(act, List.copyOf(each));
			heat.put(act, heat(act, each));
		}
		return new Known(ways, heat);
	}

	/** So many places across and so many along, for a move that is aimed. */
	public static float[][] grid(final float x0, final float x1, final int across, final float z0, final float z1, final int along) {
		float[][] aims = new float[across * along][];
		for (int i = 0; i < across; i++) {
			for (int k = 0; k < along; k++) {
				aims[i * along + k] = new float[] {x0 + (x1 - x0) * i / (across - 1), z0 + (z1 - z0) * k / (along - 1)};
			}
		}
		return aims;
	}

	private Way go(final Act act, final float aimX, final float aimZ) {
		Clip clip = act.clip();
		List<Strike.Swing> swings = act.swings();
		List<Strike.Fall> falls = act.falls();
		float[] harm = new float[swings.size() + falls.size()];
		boolean[] fall = new boolean[harm.length];
		for (int i = 0; i < harm.length; i++) {
			fall[i] = i >= swings.size();
			harm[i] = fall[i] ? falls.get(i - swings.size()).harm() : swings.get(i).harm();
		}
		Body body = this.made.get();
		this.bears.accept(body);
		if (act.aloft() > 0.0F) {
			act.bears(body);
		}
		boolean high = clip.moves(Channel.GO_UP) && clip.at(Channel.GO_UP, clip.length) < 0.0F;
		double up = act.aloft() > 0.0F ? act.aloft() : high ? HIGH : 0.0;
		body.stand(0.0, up, 0.0, 0.0F);
		body.aim(aimX, 1.0, aimZ);
		body.look(aimX, 1.62, aimZ, 1.0F);
		body.airborne = up > 0.0;
		body.play(null, 0.0F);
		for (int i = 0; i < LOOKS; i++) {
			body.step(0.0, up, 0.0, 0.0F, STEP);
		}
		body.play(clip, 0.0F);
		float last = act.when()[1];
		List<float[]> steps = new ArrayList<>();
		double x = 0.0;
		double z = 0.0;
		float yaw = 0.0F;
		int fell = 0;
		for (float t = STEP; t <= last + 0.11F; t += STEP) {
			if (!act.turned()) {
				yaw -= (clip.at(Channel.GO_TURN, t) - clip.at(Channel.GO_TURN, t - STEP)) * (float) (Math.PI / 180.0);
			}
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
					for (Strike.Hard hard : swings.get(i).with()) {
						put(step, body, hard, hard.thick(), i);
					}
				}
			}
			if (falling) {
				Strike.Fall now = falls.get(fell);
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
		return new Way(act, aimX, aimZ, steps, harm, fall);
	}

	private static void put(final List<Float> step, final Body body, final Strike.Hard hard, final float reach, final int blow) {
		Vector3f at = body.pose.point(body.pose.bones.find(hard.bone()), new Vector3f(hard.x(), hard.y(), hard.z()), new Vector3f());
		step.add((float) (body.x + at.x));
		step.add((float) (body.y + at.y));
		step.add((float) (body.z + at.z));
		step.add(reach);
		step.add((float) blow);
	}

	// ── How bad a place is ─────────────────────────────────────────

	private static float[] heat(final Act act, final List<Way> ways) {
		float[] heat = new float[ACROSS * ALONG];
		for (int i = 0; i < ACROSS; i++) {
			for (int k = 0; k < ALONG; k++) {
				double x = -SIDE + i * APART;
				double z = BEHIND + k * APART;
				Coming blow = Coming.of(act, ways, held(ways, x, true), held(ways, z, false), 1.0F, 0.0);
				if (blow != null) {
					heat[i * ALONG + k] = blow.harm(new Stays(x, z), 0.0);
				}
			}
		}
		return heat;
	}

	/** The nearest to this, across or along, that a move with these ways can be aimed at. */
	private static double held(final List<Way> ways, final double at, final boolean across) {
		double least = Double.MAX_VALUE;
		double most = -Double.MAX_VALUE;
		for (Way way : ways) {
			least = Math.min(least, across ? way.aimX : way.aimZ);
			most = Math.max(most, across ? way.aimX : way.aimZ);
		}
		return least > most ? at : Math.clamp(at, least - 1.5, most + 1.5);
	}

	public double aimX(final Act act, final double x) {
		return held(this.of(act), x, true);
	}

	public double aimZ(final Act act, final double z) {
		return held(this.of(act), z, false);
	}

	/** What a move costs somebody left standing here. */
	public float heat(final Act act, final double x, final double z) {
		float[] heat = this.known().heat.get(act);
		int i = (int) Math.round((x + SIDE) / APART);
		int k = (int) Math.round((z - BEHIND) / APART);
		return heat == null || i < 0 || k < 0 || i >= ACROSS || k >= ALONG ? 0.0F : heat[i * ALONG + k];
	}

	/** How good it is for the beast that somebody is left here, by the best it could then do and a little by the next best. */
	public double worth(final double x, final double z, final Predicate<Act> may) {
		float best = 0.0F;
		float next = 0.0F;
		for (Act act : this.known().heat.keySet()) {
			if (!may.test(act)) {
				continue;
			}
			float here = this.heat(act, x, z);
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
	private record Stays(double x, double z) implements Path {
		@Override
		public void at(final float time, final double[] into) {
			into[0] = this.x;
			into[1] = 0.0;
			into[2] = this.z;
		}
	}
}
