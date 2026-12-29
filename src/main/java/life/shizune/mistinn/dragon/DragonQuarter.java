package life.shizune.mistinn.dragon;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.hunt.BeastPart;
import life.shizune.mistinn.living.Hands;
import life.shizune.mistinn.living.Skeleton;
import net.minecraft.world.phys.Vec3;

/**
 * The quarters of the white dragon a hunter may work at. Each is made of boxes that follow its bones; what is done to any
 * of a quarter's boxes is done to the quarter, and so to the lamps tied to it.
 */
public enum DragonQuarter {
	/** Shares of its whole health: what it takes to break the quarter (0 for one that never does), and how a blow there tells. */
	HEAD("head", 0.12F, 1.25F),
	NECK("neck", 0.0F, 1.05F),
	CHEST("chest", 0.14F, 0.85F),
	FORE_LEFT("fore_l", 0.10F, 1.0F),
	FORE_RIGHT("fore_r", 0.10F, 1.0F),
	WING_LEFT("wing_l", 0.10F, 0.95F),
	WING_RIGHT("wing_r", 0.10F, 0.95F),
	HIND("hind", 0.0F, 0.95F),
	TAIL("tail", 0.12F, 1.0F);

	private static final DragonQuarter[] ALL = values();
	public final String id;
	public final float breaksAt;
	public final float tells;

	/** One box of a quarter, as it lies at rest, and the bone it goes with. */
	private record Box(DragonQuarter of, String bone, double x0, double y0, double z0, double x1, double y1, double z1) {
	}

	private static final List<Box> BOXES = boxes();
	/** The same as the beast's own list of parts asks for them, in the same order. */
	static final List<BeastPart> PARTS = parts(BOXES);

	/**
	 * What sticks out past those: its crown of horns, its elbows, shins and toes, the long fingers of its wings, and the
	 * sail between and hanging from them. A blow meets them, and nothing else goes by them.
	 */
	private static final List<Box> OUTER = outer();
	private static final List<BeastPart> EDGES = parts(OUTER);
	/** How many degrees sooner a blow that passes between two goes to one that can be broken. */
	private static final double SHY = 6.0;
	/** Half the breadth of one finger of a wing, with a little to spare. */
	private static final double FINGER = 0.3;

	DragonQuarter(final String id, final float breaksAt, final float tells) {
		this.id = id;
		this.breaksAt = breaksAt;
		this.tells = tells;
	}

	private static List<BeastPart> parts(final List<Box> boxes) {
		return boxes.stream().map(box -> new BeastPart(box.of.id, new Vec3(box.x0, box.y0, box.z0), new Vec3(box.x1, box.y1, box.z1), Float.MAX_VALUE, List.of())).toList();
	}

	private static List<Box> outer() {
		List<Box> all = new ArrayList<>();
		all.add(new Box(HEAD, "head", -2.4, 10.9, 9.3, 2.4, 15.4, 10.6));
		all.add(new Box(NECK, "neck1", -1.2, 5.3, 3.1, 1.2, 8.1, 6.0));
		for (int side = 1; side >= -1; side -= 2) {
			String s = side > 0 ? "_l" : "_r";
			DragonQuarter wing = side > 0 ? WING_LEFT : WING_RIGHT;
			DragonQuarter fore = side > 0 ? FORE_LEFT : FORE_RIGHT;
			sided(all, fore, "elbow" + s, side, 1.5, 2.7, 0.8, 2.9, 3.6, 3.1);
			sided(all, fore, "fore" + s, side, 1.5, 1.4, 2.2, 2.9, 3.2, 3.7);
			sided(all, fore, "toes1" + s, side, 1.1, 0.0, 4.2, 3.2, 0.8, 6.1);
			sided(all, HIND, "shin" + s, side, 1.3, 1.8, -3.3, 2.5, 3.4, -1.3);
			sided(all, HIND, "ankle" + s, side, 1.4, 1.2, -5.1, 2.4, 2.4, -3.2);
			sided(all, HIND, "toes2" + s, side, 0.9, 0.0, -2.3, 2.9, 0.8, -0.4);
			sided(all, wing, "wing3" + s, side, 9.0, 6.6, 2.5, 10.3, 7.7, 4.8);
			sided(all, wing, "f1a" + s, side, 9.9, 6.7, 1.8, 14.0, 7.5, 3.5);
			slant(all, wing, "f1b" + s, side, 14.0, 2.8, 19.2, 1.4, 2);
			slant(all, wing, "f2b" + s, side, 13.3, 0.2, 17.7, -4.3, 3);
			slant(all, wing, "f3a" + s, side, 9.7, 3.0, 11.7, -1.7, 2);
			slant(all, wing, "f3b" + s, side, 11.7, -1.7, 14.2, -7.6, 3);
			slant(all, wing, "f4b" + s, side, 9.8, -2.1, 9.9, -8.6, 1);
			sided(all, wing, "sail1" + s, side, 13.9, 6.9, -1.0, 16.6, 7.3, 1.5);
			sided(all, wing, "sail2" + s, side, 12.3, 6.9, -3.8, 14.7, 7.3, -1.2);
			sided(all, wing, "sail3" + s, side, 10.3, 6.9, -5.6, 12.0, 7.3, -1.9);
			sided(all, wing, "sail4" + s, side, 4.6, 6.9, -4.8, 7.6, 7.3, -1.2);
			sided(all, wing, "sail5" + s, side, 1.6, 6.9, -2.4, 4.4, 7.3, 1.2);
			sided(all, wing, "rag1" + s, side, 17.3, 6.9, -2.4, 19.9, 7.3, -0.6);
			sided(all, wing, "rag2" + s, side, 14.9, 6.9, -7.8, 17.4, 7.3, -4.7);
			sided(all, wing, "rag3" + s, side, 11.3, 6.9, -9.7, 12.7, 7.3, -6.9);
			sided(all, wing, "rag4" + s, side, 6.5, 6.9, -10.7, 8.1, 7.3, -7.0);
		}
		return List.copyOf(all);
	}

	private static List<Box> boxes() {
		List<Box> all = new ArrayList<>();
		all.add(new Box(HEAD, "head", -1.2, 10.8, 9.9, 1.2, 13.4, 14.9));
		all.add(new Box(NECK, "neck2", -1.1, 6.6, 3.7, 1.1, 9.4, 7.0));
		all.add(new Box(NECK, "neck5", -0.95, 9.0, 5.4, 0.95, 11.7, 8.2));
		all.add(new Box(NECK, "neck7", -0.85, 10.5, 7.6, 0.85, 12.5, 10.1));
		all.add(new Box(CHEST, "chest", -1.85, 3.2, 1.2, 1.85, 7.6, 5.6));
		all.add(new Box(CHEST, "back1", -1.95, 3.5, -1.4, 1.95, 7.6, 1.4));
		all.add(new Box(HIND, "pelvis", -2.1, 3.7, -5.1, 2.1, 7.6, -1.4));
		for (int side = 1; side >= -1; side -= 2) {
			boolean left = side > 0;
			String s = left ? "_l" : "_r";
			DragonQuarter fore = left ? FORE_LEFT : FORE_RIGHT;
			DragonQuarter wing = left ? WING_LEFT : WING_RIGHT;
			sided(all, fore, "arm" + s, side, 1.4, 3.4, 2.0, 2.9, 5.3, 4.1);
			sided(all, fore, "hand" + s, side, 1.4, 0.0, 2.6, 2.9, 1.6, 4.7);
			sided(all, HIND, "thigh" + s, side, 0.95, 3.0, -4.6, 2.8, 5.6, -1.3);
			sided(all, HIND, "hoof2" + s, side, 1.1, 0.0, -3.9, 2.7, 1.0, -1.9);
			sided(all, wing, "wing1" + s, side, 1.4, 6.5, 1.2, 4.7, 7.9, 3.2);
			sided(all, wing, "wing2" + s, side, 4.7, 6.6, 0.9, 9.4, 7.6, 3.6);
			sided(all, wing, "f2a" + s, side, 9.4, 6.8, -0.6, 13.6, 7.4, 3.4);
		}
		all.add(new Box(TAIL, "tail2", -1.0, 3.3, -8.9, 1.0, 6.4, -5.1));
		all.add(new Box(TAIL, "tail5", -0.8, 2.4, -12.4, 0.8, 5.0, -8.9));
		all.add(new Box(TAIL, "tail8", -0.65, 1.6, -15.7, 0.65, 3.6, -12.4));
		all.add(new Box(TAIL, "tail11", -0.5, 0.9, -19.6, 0.5, 2.5, -15.7));
		all.add(new Box(TAIL, "ring", -0.4, 0.0, -23.1, 0.4, 2.4, -19.6));
		return List.copyOf(all);
	}

	private static void sided(final List<Box> all, final DragonQuarter of, final String bone, final int side, final double in, final double y0, final double z0,
		final double out, final double y1, final double z1) {
		all.add(new Box(of, bone, Math.min(in * side, out * side), y0, z0, Math.max(in * side, out * side), y1, z1));
	}

	/** A finger lying aslant, from one end of it to the other: so many boxes one after another, or the corners of a single one would stand far out in the air. */
	private static void slant(final List<Box> all, final DragonQuarter of, final String bone, final int side, final double x0, final double z0, final double x1, final double z1,
		final int many) {
		for (int i = 0; i < many; i++) {
			double from = x0 + (x1 - x0) * i / many;
			double to = x0 + (x1 - x0) * (i + 1) / many;
			double near = z0 + (z1 - z0) * i / many;
			double far = z0 + (z1 - z0) * (i + 1) / many;
			sided(all, of, bone, side, from - FINGER, 6.8, Math.min(near, far) - FINGER, to + FINGER, 7.4, Math.max(near, far) + FINGER);
		}
	}

	/** The bone each box goes with, by its place among them. */
	static int[] bones(final Skeleton bones) {
		return BOXES.stream().mapToInt(box -> bones.find(box.bone)).toArray();
	}

	/** How a dragon is struck: by all of that, and between two of its quarters sooner on the one that can be broken. */
	static Hands hands(final WhiteDragon dragon) {
		Skeleton bones = dragon.body().pose.bones;
		return new Hands(dragon, EDGES, OUTER.stream().mapToInt(box -> bones.find(box.bone)).toArray(), part -> named(part).breaksAt > 0.0F ? 0.0 : SHY);
	}

	/** Which quarter the box at this place in the list belongs to. */
	static DragonQuarter of(final int box) {
		return BOXES.get(box).of;
	}

	/** The one a box of this name belongs to. */
	static DragonQuarter of(final BeastPart part) {
		return named(part.id());
	}

	static DragonQuarter named(final String name) {
		for (DragonQuarter quarter : ALL) {
			if (quarter.id.equals(name)) {
				return quarter;
			}
		}
		return CHEST;
	}
}
