package life.shizune.mistinn.rouge;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.hunt.BeastPart;
import life.shizune.mistinn.living.Hands;
import life.shizune.mistinn.living.Skeleton;
import net.minecraft.world.phys.Vec3;

/**
 * The parts of the rougeveil a hunter may work at, in the order they are told by. Each is made of boxes that follow its bones;
 * what is done to any of them is done to the part.
 */
public enum RougePart {
	/** Shares of its whole health: what it takes to break the part (0 for one that never does); how a blow there tells, and how it does once it is broken. */
	CREST_LEFT("crest_left", 0.09F, 1.0F, 1.1F),
	CREST_RIGHT("crest_right", 0.09F, 1.0F, 1.1F),
	HEAD("head", 0.0F, 1.2F, 1.2F),
	LEFT_ARM("left_arm", 0.0F, 0.9F, 0.9F),
	RIGHT_ARM("right_arm", 0.0F, 0.9F, 0.9F),
	TAIL("tail", 0.14F, 1.0F, 1.15F),
	/** What it wears along its back: a blade goes into that and finds little. */
	MANTLE("mantle", 0.12F, 0.6F, 1.2F),
	BODY("body", 0.0F, 0.95F, 0.95F);

	private static final RougePart[] ALL = values();
	public final String id;
	public final float breaksAt;
	public final float tells;
	public final float bare;

	/** One box of a part, as it lies at rest, and the bone it goes with. */
	private record Box(RougePart of, String bone, double x0, double y0, double z0, double x1, double y1, double z1) {
	}

	private static final List<Box> BOXES = boxes();
	/** The same as the beast's own list of parts asks for them, in the same order. */
	static final List<BeastPart> PARTS = parts(BOXES);
	/** What sticks out past those: blows meet it, and nothing else goes by it. */
	private static final List<Box> OUTER = outer();
	private static final List<BeastPart> EDGES = parts(OUTER);
	/** How many degrees sooner a blow that passes between two goes to one that can be broken. */
	private static final double SHY = 6.0;

	RougePart(final String id, final float breaksAt, final float tells, final float bare) {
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
		all.add(new Box(HEAD, "head", -1.1, 8.4, 9.4, 1.1, 11.0, 14.4));
		all.add(new Box(BODY, "neck4", -1.2, 5.6, 7.4, 1.2, 9.4, 9.6));
		all.add(new Box(BODY, "neck2", -1.5, 3.4, 4.6, 1.5, 6.8, 7.8));
		all.add(new Box(BODY, "chest", -2.0, 3.0, 1.0, 2.0, 6.8, 4.6));
		all.add(new Box(BODY, "back1", -1.7, 3.4, -2.6, 1.7, 6.4, 1.0));
		all.add(new Box(BODY, "pelvis", -1.9, 3.6, -6.6, 1.9, 6.9, -2.6));
		all.add(new Box(MANTLE, "chest", -1.3, 6.8, 0.0, 1.3, 9.0, 3.6));
		all.add(new Box(MANTLE, "back1", -1.3, 6.4, -3.6, 1.3, 8.4, 0.0));
		for (int side = 1; side >= -1; side -= 2) {
			boolean left = side > 0;
			String s = left ? "_l" : "_r";
			RougePart arm = left ? LEFT_ARM : RIGHT_ARM;
			sided(all, left ? CREST_LEFT : CREST_RIGHT, "head", side, 0.3, 9.2, 8.2, 2.7, 13.0, 10.3);
			sided(all, arm, "arm" + s, side, 1.6, 2.8, 0.8, 3.6, 5.6, 4.4);
			sided(all, arm, "fore" + s, side, 2.0, 0.9, 1.0, 3.5, 3.2, 4.0);
			sided(all, arm, "hoof1" + s, side, 1.7, 0.0, 3.2, 3.7, 1.2, 5.6);
			sided(all, BODY, "thigh" + s, side, 1.0, 2.8, -6.4, 3.0, 6.4, -2.8);
			sided(all, BODY, "hoof2" + s, side, 1.4, 0.0, -5.6, 2.8, 1.4, -3.8);
		}
		all.add(new Box(TAIL, "tail3", -1.2, 3.0, -11.4, 1.2, 6.4, -6.6));
		all.add(new Box(TAIL, "tail6", -1.1, 2.0, -16.2, 1.1, 5.0, -11.4));
		all.add(new Box(TAIL, "plume5b", -1.1, 4.6, -20.0, 1.1, 9.6, -17.0));
		return List.copyOf(all);
	}

	private static List<Box> outer() {
		List<Box> all = new ArrayList<>();
		for (int side = 1; side >= -1; side -= 2) {
			String s = side > 0 ? "_l" : "_r";
			sided(all, side > 0 ? LEFT_ARM : RIGHT_ARM, "digit2" + s, side, 1.8, 0.0, 5.0, 3.6, 1.0, 6.4);
			sided(all, BODY, "shin" + s, side, 1.4, 1.5, -6.2, 2.9, 3.8, -2.6);
		}
		all.add(new Box(TAIL, "plume2b", -4.0, 3.6, -21.2, -1.4, 5.8, -17.4));
		all.add(new Box(TAIL, "plume8b", 1.4, 3.6, -21.2, 4.0, 5.8, -17.4));
		return List.copyOf(all);
	}

	private static void sided(final List<Box> all, final RougePart of, final String bone, final int side, final double in, final double y0, final double z0,
		final double out, final double y1, final double z1) {
		all.add(new Box(of, bone, Math.min(in * side, out * side), y0, z0, Math.max(in * side, out * side), y1, z1));
	}

	/** The bone each box goes with, by its place among them. */
	static int[] bones(final Skeleton bones) {
		return BOXES.stream().mapToInt(box -> bones.find(box.bone)).toArray();
	}

	/** How it is struck: by all of that, and between two of its parts sooner on the one that can be broken. */
	static Hands hands(final Rougeveil rouge) {
		Skeleton bones = rouge.body().pose.bones;
		return new Hands(rouge, EDGES, OUTER.stream().mapToInt(box -> bones.find(box.bone)).toArray(), part -> named(part).breaksAt > 0.0F ? 0.0 : SHY);
	}

	/** The one a box of this name belongs to. */
	static RougePart of(final BeastPart part) {
		return named(part.id());
	}

	static RougePart named(final String name) {
		for (RougePart part : ALL) {
			if (part.id.equals(name)) {
				return part;
			}
		}
		return BODY;
	}
}
