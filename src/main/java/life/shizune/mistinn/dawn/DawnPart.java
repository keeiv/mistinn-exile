package life.shizune.mistinn.dawn;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.hunt.BeastPart;
import life.shizune.mistinn.living.Hands;
import life.shizune.mistinn.living.Skeleton;
import net.minecraft.world.phys.Vec3;

/**
 * The parts of the dawnmane a hunter may work at, in the order they are told by. Each is made of boxes that follow its bones;
 * what is done to any of them is done to the part.
 */
public enum DawnPart {
	/** Shares of its whole health: what it takes to break the part (0 for one that never does); how a blow there tells, and whether that is on plate that shuts. */
	HORN_LEFT("horn_left", 0.10F, 0.9F, false),
	HORN_RIGHT("horn_right", 0.10F, 0.9F, false),
	HEAD("head", 0.0F, 1.25F, false),
	LEFT_ARM("left_arm", 0.12F, 1.0F, true),
	RIGHT_ARM("right_arm", 0.12F, 1.0F, true),
	TAIL("tail", 0.14F, 1.0F, true),
	BODY("body", 0.0F, 0.95F, true);

	private static final DawnPart[] ALL = values();
	public final String id;
	public final float breaksAt;
	public final float tells;
	public final boolean plated;

	/** One box of a part, as it lies at rest, and the bone it goes with. */
	private record Box(DawnPart of, String bone, double x0, double y0, double z0, double x1, double y1, double z1) {
	}

	private static final List<Box> BOXES = boxes();
	/** The same as the beast's own list of parts asks for them, in the same order. */
	static final List<BeastPart> PARTS = parts(BOXES);
	/** What sticks out past those: blows meet it, and nothing else goes by it. */
	private static final List<Box> OUTER = outer();
	private static final List<BeastPart> EDGES = parts(OUTER);
	/** How many degrees sooner a blow that passes between two goes to one that can be broken. */
	private static final double SHY = 6.0;

	DawnPart(final String id, final float breaksAt, final float tells, final boolean plated) {
		this.id = id;
		this.breaksAt = breaksAt;
		this.tells = tells;
		this.plated = plated;
	}

	private static List<BeastPart> parts(final List<Box> boxes) {
		return boxes.stream().map(box -> new BeastPart(box.of.id, new Vec3(box.x0, box.y0, box.z0), new Vec3(box.x1, box.y1, box.z1), Float.MAX_VALUE, List.of())).toList();
	}

	private static List<Box> boxes() {
		List<Box> all = new ArrayList<>();
		all.add(new Box(HEAD, "head", -1.8, 4.5, 7.4, 1.8, 8.2, 13.8));
		all.add(new Box(BODY, "neck3", -2.2, 4.5, 4.0, 2.2, 9.2, 7.6));
		all.add(new Box(BODY, "chest", -2.7, 4.0, 0.8, 2.7, 11.0, 4.2));
		all.add(new Box(BODY, "back1", -2.4, 4.4, -2.4, 2.4, 10.0, 0.8));
		all.add(new Box(BODY, "pelvis", -2.1, 3.8, -6.0, 2.1, 8.2, -2.4));
		for (int side = 1; side >= -1; side -= 2) {
			boolean left = side > 0;
			String s = left ? "_l" : "_r";
			DawnPart arm = left ? LEFT_ARM : RIGHT_ARM;
			sided(all, left ? HORN_LEFT : HORN_RIGHT, "head", side, 0.9, 7.8, 5.4, 3.7, 10.4, 8.6);
			sided(all, left ? HORN_LEFT : HORN_RIGHT, "head", side, 0.7, 10.4, 3.4, 3.7, 13.0, 6.6);
			sided(all, arm, "arm" + s, side, 2.2, 3.9, 0.8, 5.0, 9.6, 4.9);
			sided(all, arm, "fore" + s, side, 2.0, 1.2, 0.8, 4.8, 3.9, 4.5);
			sided(all, arm, "hoof1" + s, side, 1.8, 0.0, 2.7, 4.7, 1.3, 5.8);
			sided(all, BODY, "thigh" + s, side, 1.2, 2.6, -6.0, 3.9, 7.2, -1.9);
			sided(all, BODY, "hoof2" + s, side, 1.4, 0.0, -4.6, 3.5, 1.1, -1.7);
		}
		all.add(new Box(TAIL, "tail2", -1.5, 4.2, -8.6, 1.5, 7.2, -5.8));
		all.add(new Box(TAIL, "tail5", -1.4, 4.3, -11.2, 1.4, 7.4, -8.6));
		all.add(new Box(TAIL, "tail8", -1.4, 6.0, -14.4, 1.4, 10.4, -11.2));
		all.add(new Box(TAIL, "blade", -1.2, 10.4, -15.2, 1.2, 15.0, -10.2));
		return List.copyOf(all);
	}

	private static List<Box> outer() {
		List<Box> all = new ArrayList<>();
		for (int side = 1; side >= -1; side -= 2) {
			boolean left = side > 0;
			String s = left ? "_l" : "_r";
			DawnPart arm = left ? LEFT_ARM : RIGHT_ARM;
			sided(all, arm, "digit2" + s, side, 1.8, 0.1, 5.8, 4.7, 1.3, 8.0);
			sided(all, arm, "vambrace" + s, side, 3.9, 3.8, -1.6, 5.4, 6.0, 1.4);
			sided(all, BODY, "shin" + s, side, 1.7, 1.5, -4.9, 3.3, 3.9, -1.9);
			sided(all, BODY, "tasset" + s, side, 2.4, 3.6, -5.4, 4.6, 7.4, -2.4);
		}
		return List.copyOf(all);
	}

	private static void sided(final List<Box> all, final DawnPart of, final String bone, final int side, final double in, final double y0, final double z0,
		final double out, final double y1, final double z1) {
		all.add(new Box(of, bone, Math.min(in * side, out * side), y0, z0, Math.max(in * side, out * side), y1, z1));
	}

	/** The bone each box goes with, by its place among them. */
	static int[] bones(final Skeleton bones) {
		return BOXES.stream().mapToInt(box -> bones.find(box.bone)).toArray();
	}

	/** How it is struck: by all of that, and between two of its parts sooner on the one that can be broken. */
	static Hands hands(final Dawnmane dawn) {
		Skeleton bones = dawn.body().pose.bones;
		return new Hands(dawn, EDGES, OUTER.stream().mapToInt(box -> bones.find(box.bone)).toArray(), part -> named(part).breaksAt > 0.0F ? 0.0 : SHY);
	}

	/** The one a box of this name belongs to. */
	static DawnPart of(final BeastPart part) {
		return named(part.id());
	}

	static DawnPart named(final String name) {
		for (DawnPart part : ALL) {
			if (part.id.equals(name)) {
				return part;
			}
		}
		return BODY;
	}
}
