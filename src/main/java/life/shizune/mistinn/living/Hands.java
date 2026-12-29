package life.shizune.mistinn.living;

import java.util.List;
import java.util.function.ToDoubleFunction;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import life.shizune.mistinn.hunt.BeastPart;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * What a hand, a blade or a shot meets of a creature with a body in it. Each part is the box it is, turned as its bone has
 * turned it, and is found where it is drawn: not the box square to the creature that would hold it, which for a neck laid
 * aslant is mostly air and stands in the way of the head.
 */
public final class Hands {
	/** What a block of distance counts for beside a degree, between two that could both be meant; and every block past an arm's length on top of that. */
	private static final double NEARER = 1.5;
	private static final double PAST = 12.0;
	/** How far a box is let out for one looked straight at. */
	private static final double LOOSE = 0.12;
	/** How far a blow is thought to go where nobody has said, and the furthest it is looked for. */
	private static final double ARM = 4.5;
	private static final double FARTHEST = 14.0;
	/** At how many places along a look a box is asked how near it comes. */
	private static final int PLACES = 14;

	private final LivingBeast beast;
	/** Its parts, and after them whatever else of it can be struck, each under the name of the part it goes with. */
	private final List<BeastPart> boxes;
	private final AABB[] rest;
	private final int[] bones;
	private final int parts;
	private final ToDoubleFunction<String> shy;
	private final Quaternionf back = new Quaternionf();
	/** Where the last blow at it met it; the one now being dealt by somebody who has said where; and the last shot, with its tick. */
	private @Nullable Touch last;
	private @Nullable Touch told;
	private @Nullable Touch shot;
	private int shotWhen;

	/**
	 * Those of a creature whose parts are not all of it that can be struck: {@code edges} are the rest and {@code follow} the
	 * bones they go with, and nothing but blows goes by them. {@code shy} is how many degrees sooner a blow that passes
	 * between two parts goes to another than to the one of that name.
	 */
	public Hands(final LivingBeast beast, final List<BeastPart> edges, final int[] follow, final ToDoubleFunction<String> shy) {
		this.beast = beast;
		this.boxes = Stream.concat(beast.resting().stream(), edges.stream()).toList();
		this.parts = this.boxes.size() - edges.size();
		this.rest = this.boxes.stream().map(box -> new AABB(box.from(), box.to())).toArray(AABB[]::new);
		this.bones = IntStream.concat(IntStream.of(beast.follows(beast.body().pose.bones)), IntStream.of(follow)).toArray();
		this.shy = shy;
	}

	/** One box of it: its corners in the world, across by the first bit of their number, up by the second and along by the third, and whether blows seek it out. */
	public record Box(String part, Vec3[] corners, boolean sought) {
	}

	/** Every box of it that can be struck, where it is now. */
	public List<Box> boxes() {
		return IntStream.range(0, this.rest.length).mapToObj(i -> new Box(this.boxes.get(i).id(), this.corners(i), this.shy.applyAsDouble(this.boxes.get(i).id()) <= 0.0)).toList();
	}

	private Vec3[] corners(final int box) {
		AABB lies = this.rest[box];
		Vec3[] all = new Vec3[8];
		for (int i = 0; i < all.length; i++) {
			all[i] = this.toWorld(box, new Vec3((i & 1) == 0 ? lies.minX : lies.maxX, (i & 2) == 0 ? lies.minY : lies.maxY, (i & 4) == 0 ? lies.minZ : lies.maxZ));
		}
		return all;
	}

	/** A place in the world, where it would lie on this box's bone at rest. */
	private Vec3 toRest(final int box, final Vec3 world) {
		Body body = this.beast.body();
		Pose pose = body.pose;
		int bone = this.bones[box];
		double by = 1.0 / this.beast.getScale();
		Vector3f to = new Vector3f((float) (world.x * by - body.x), (float) (world.y * by - body.y), (float) (world.z * by - body.z));
		to.sub(pose.at[bone]).rotate(this.back.set(pose.way[bone]).conjugate()).div(pose.swell[bone]).add(pose.bones.rest(bone));
		return new Vec3(to.x, to.y, to.z);
	}

	private Vec3 toWorld(final int box, final Vec3 lies) {
		return this.beast.where(this.bones[box], new Vector3f((float) lies.x, (float) lies.y, (float) lies.z));
	}

	/** How far a place in the world is from a part; nothing for one inside it. */
	double gap(final int part, final Vec3 at) {
		return Math.sqrt(this.rest[part].distanceToSqr(this.toRest(part, at))) * this.beast.getScale();
	}

	/** What a line through the world meets first, the boxes let out by this much; null for nothing. */
	public @Nullable Touch along(final Vec3 from, final Vec3 to, final double margin) {
		Touch best = null;
		for (int i = 0; i < this.rest.length; i++) {
			Touch met = this.straight(i, from, to, margin);
			if (met != null && (best == null || met.far() < best.far())) {
				best = met;
			}
		}
		return best;
	}

	private @Nullable Touch straight(final int box, final Vec3 from, final Vec3 to, final double margin) {
		Vec3 start = this.toRest(box, from);
		AABB lies = this.rest[box].inflate(margin / this.beast.getScale());
		if (lies.contains(start)) {
			return new Touch(box, from, 0.0, 0.0);
		}
		Vec3 end = this.toRest(box, to);
		Vec3 met = lies.clip(start, end).orElse(null);
		if (met == null) {
			return null;
		}
		double share = met.distanceTo(start) / Math.max(1.0E-6, end.distanceTo(start));
		return new Touch(box, from.lerp(to, share), from.distanceTo(to) * share, 0.0);
	}

	/** What somebody here who looks this way and reaches so far would strike, no more than {@code wide} degrees beside it; null for nothing. */
	public @Nullable Touch reached(final Vec3 eye, final Vec3 look, final double reach, final double wide) {
		return this.meant(eye, look, reach, reach, wide);
	}

	/** The same for one box of it by its number: null as well if there is no such box. */
	public @Nullable Touch reached(final int box, final Vec3 eye, final Vec3 look, final double reach) {
		return box < 0 || box >= this.rest.length ? null : this.toward(box, eye, look, reach);
	}

	/**
	 * What somebody reaching out from here is most likely to have meant: what they look straight at, or else what lies
	 * least far beside that. Whatever is further than an arm goes for less.
	 */
	private @Nullable Touch meant(final Vec3 eye, final Vec3 look, final double arm, final double most, final double wide) {
		Touch best = null;
		double least = Double.MAX_VALUE;
		for (int i = 0; i < this.rest.length; i++) {
			Touch touch = this.toward(i, eye, look, most);
			if (touch == null || touch.off() > wide) {
				continue;
			}
			double costs = cost(touch) + PAST * Math.max(0.0, touch.far() - arm) + (touch.off() > 0.0 ? this.shy.applyAsDouble(this.boxes.get(i).id()) : 0.0);
			if (costs < least) {
				least = costs;
				best = touch;
			}
		}
		return best;
	}

	private static double cost(final Touch touch) {
		return touch.off() + NEARER * touch.far();
	}

	/** Where one box is met by somebody who looks this way, or where it comes nearest to that; null if it is further off than this. */
	private @Nullable Touch toward(final int box, final Vec3 eye, final Vec3 look, final double most) {
		Vec3 ahead = look.normalize();
		Vec3 end = eye.add(ahead.scale(most));
		Touch best = this.straight(box, eye, end, LOOSE);
		if (best != null) {
			return best;
		}
		Vec3 from = this.toRest(box, eye);
		Vec3 to = this.toRest(box, end);
		AABB lies = this.rest[box];
		for (int i = 0; i <= PLACES; i++) {
			Vec3 near = from.lerp(to, i / (double) PLACES);
			Vec3 at = this.toWorld(box, new Vec3(Mth.clamp(near.x, lies.minX, lies.maxX), Mth.clamp(near.y, lies.minY, lies.maxY), Mth.clamp(near.z, lies.minZ, lies.maxZ)));
			Vec3 way = at.subtract(eye);
			double far = way.length();
			Touch touch = new Touch(box, at, far, far < 1.0E-4 ? 0.0 : Math.acos(Mth.clamp(way.dot(ahead) / far, -1.0, 1.0)) * Mth.RAD_TO_DEG);
			if (far <= most && (best == null || cost(touch) < cost(best))) {
				best = touch;
			}
		}
		return best;
	}

	// ── A blow on its way in ───────────────────────────────────────

	/** The part a blow from here along this look goes to: what it was said to meet, or what it is most likely to have meant. */
	public @Nullable BeastPart struck(final Vec3 eye, final Vec3 look) {
		this.last = this.told != null ? this.told : this.meant(eye, look, ARM, FARTHEST, 180.0);
		return this.last == null ? null : this.part(this.last);
	}

	/** Deals it a blow by somebody who has seen where it lands. */
	public void deal(final Touch here, final Runnable blow) {
		this.told = here;
		try {
			blow.run();
		} finally {
			this.told = null;
		}
	}

	/** Where the blow that has just landed met it; null if that was never asked. */
	public @Nullable Vec3 landed() {
		return this.last == null ? null : this.last.at();
	}

	/** Something shot at it has met it here. */
	void shot(final Touch here) {
		this.shot = here;
		this.shotWhen = this.beast.tickCount;
	}

	/** The part whatever has just been shot at it met; null for no such thing. */
	@Nullable BeastPart shot() {
		Touch met = this.shot;
		this.shot = null;
		return met == null || this.shotWhen != this.beast.tickCount ? null : this.part(met);
	}

	/** The part a box goes with, where it is now. */
	private BeastPart part(final Touch touch) {
		List<BeastPart> now = this.beast.parts();
		if (touch.part() < this.parts) {
			return now.get(touch.part());
		}
		String name = this.boxes.get(touch.part()).id();
		return now.stream().filter(each -> each.id().equals(name)).findFirst().orElse(now.getFirst());
	}
}
