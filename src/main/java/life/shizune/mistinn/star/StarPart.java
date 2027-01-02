package life.shizune.mistinn.star;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.hunt.BeastPart;
import life.shizune.mistinn.living.Hands;
import life.shizune.mistinn.living.Skeleton;
import net.minecraft.world.phys.Vec3;

/**
 * The parts of the starwake a hunter may work at, in the order they are told by. Each is made of boxes that follow its bones;
 * what is done to any of them is done to the part.
 */
public enum StarPart {
	/** Shares of its whole health: what it takes to break the part (0 for one that never does); how a blow there tells, and how it does once it is broken. */
	CROWN_LEFT("crown_left", 0.08F, 1.0F, 1.1F),
	CROWN_RIGHT("crown_right", 0.08F, 1.0F, 1.1F),
	HEAD("head", 0.0F, 1.2F, 1.2F),
	/** What it flies by. */
	LEFT_BLADES("left_blades", 0.09F, 0.9F, 1.05F),
	RIGHT_BLADES("right_blades", 0.09F, 0.9F, 1.05F),
	TAIL("tail", 0.13F, 1.0F, 1.15F),
	/** Where it draws its breath: shut, there is iron before it. */
	BREAST("breast", 0.0F, 0.9F, 1.35F),
	BODY("body", 0.0F, 0.9F, 0.9F);

	private static final StarPart[] ALL = values();
	public final String id;
	public final float breaksAt;
	public final float tells;
	public final float bare;

	/** One box of a part, as it lies at rest, and the bone it goes with. */
	private record Box(StarPart of, String bone, double x0, double y0, double z0, double x1, double y1, double z1) {
	}

	private static final List<Box> BOXES = boxes();
	/** The same as the beast's own list of parts asks for them, in the same order. */
	static final List<BeastPart> PARTS = parts(BOXES);
	/** What sticks out past those: blows meet it, and nothing else goes by it. */
	private static final List<Box> OUTER = outer();
	private static final List<BeastPart> EDGES = parts(OUTER);
	/** How many degrees sooner a blow that passes between two goes to one that can be broken. */
	private static final double SHY = 6.0;

	StarPart(final String id, final float breaksAt, final float tells, final float bare) {
		this.id = id;
		this.breaksAt = breaksAt;
		this.tells = tells;
		this.bare = bare;
	}

	private static List<BeastPart> parts(final List<Box> boxes) {
		return boxes.stream().map(box -> new BeastPart(box.of.id, new Vec3(box.x0, box.y0, box.z0), new Vec3(box.x1, box.y1, box.z1), Float.MAX_VALUE, List.of())).toList();
	}

	private static List<Box> boxes() {
		List<Box> all = new ArrayList<>();
		all.add(new Box(HEAD, "head", -1.2, 6.0, 10.4, 1.2, 8.9, 15.2));
		all.add(new Box(BODY, "neck4", -1.3, 5.2, 7.4, 1.3, 8.2, 10.4));
		all.add(new Box(BREAST, "neck2", -1.5, 3.9, 4.6, 1.5, 7.4, 7.4));
		all.add(new Box(BREAST, "chest", -1.5, 3.3, 1.4, 1.5, 5.4, 4.6));
		all.add(new Box(BODY, "chest", -2.1, 5.4, 1.0, 2.1, 8.6, 4.6));
		all.add(new Box(BODY, "back1", -1.7, 3.5, -2.6, 1.7, 7.6, 1.0));
		all.add(new Box(BODY, "pelvis", -1.9, 3.5, -6.6, 1.9, 7.2, -2.6));
		for (int side = 1; side >= -1; side -= 2) {
			boolean left = side > 0;
			String s = left ? "_l" : "_r";
			StarPart blades = left ? LEFT_BLADES : RIGHT_BLADES;
			sided(all, left ? CROWN_LEFT : CROWN_RIGHT, "crown2" + s, side, 0.5, 7.4, 5.0, 2.6, 10.6, 10.4);
			sided(all, BODY, "fore" + s, side, 1.9, 0.0, 1.2, 3.5, 3.6, 4.8);
			sided(all, BODY, "arm" + s, side, 1.6, 3.2, 0.8, 3.4, 5.8, 4.0);
			sided(all, BODY, "thigh" + s, side, 1.0, 2.8, -6.4, 3.0, 6.0, -2.6);
			sided(all, BODY, "hoof2" + s, side, 1.4, 0.0, -6.0, 2.8, 1.8, -3.8);
			sided(all, blades, "wing3" + s, side, 3.7, 11.0, 2.0, 5.7, 13.4, 8.6);
			sided(all, blades, "lance2a" + s, side, 3.6, 11.4, -4.0, 6.6, 14.6, 3.0);
			sided(all, blades, "lance2b" + s, side, 4.4, 12.0, -11.0, 7.6, 15.6, -4.0);
		}
		all.add(new Box(TAIL, "tail3", -1.2, 3.3, -11.4, 1.2, 6.6, -6.6));
		all.add(new Box(TAIL, "tail6", -0.9, 2.8, -16.9, 0.9, 5.2, -11.4));
		all.add(new Box(TAIL, "veil2", -1.1, 1.4, -22.0, 1.1, 4.0, -16.9));
		return List.copyOf(all);
	}

	private static List<Box> outer() {
		List<Box> all = new ArrayList<>();
		for (int side = 1; side >= -1; side -= 2) {
			String s = side > 0 ? "_l" : "_r";
			sided(all, side > 0 ? LEFT_BLADES : RIGHT_BLADES, "wing2" + s, side, 2.9, 9.6, -2.0, 5.0, 12.8, 2.4);
			sided(all, BODY, "shin" + s, side, 1.4, 1.6, -6.0, 2.9, 4.0, -2.6);
		}
		return List.copyOf(all);
	}

	private static void sided(final List<Box> all, final StarPart of, final String bone, final int side, final double in, final double y0, final double z0,
		final double out, final double y1, final double z1) {
		all.add(new Box(of, bone, Math.min(in * side, out * side), y0, z0, Math.max(in * side, out * side), y1, z1));
	}

	/** The bone each box goes with, by its place among them. */
	static int[] bones(final Skeleton bones) {
		return BOXES.stream().mapToInt(box -> bones.find(box.bone)).toArray();
	}

	/** How it is struck: by all of that, and between two of its parts sooner on the one that can be broken. */
	static Hands hands(final Starwake star) {
		Skeleton bones = star.body().pose.bones;
		return new Hands(star, EDGES, OUTER.stream().mapToInt(box -> bones.find(box.bone)).toArray(), part -> named(part).breaksAt > 0.0F ? 0.0 : SHY);
	}

	/** The one a box of this name belongs to. */
	static StarPart of(final BeastPart part) {
		return named(part.id());
	}

	static StarPart named(final String name) {
		for (StarPart part : ALL) {
			if (part.id.equals(name)) {
				return part;
			}
		}
		return BODY;
	}
}
