package life.shizune.mistinn.dragon;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.hunt.BeastPart;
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
	static final List<BeastPart> PARTS = BOXES.stream()
		.map(box -> new BeastPart(box.of.id, new Vec3(box.x0, box.y0, box.z0), new Vec3(box.x1, box.y1, box.z1), Float.MAX_VALUE, List.of())).toList();

	DragonQuarter(final String id, final float breaksAt, final float tells) {
		this.id = id;
		this.breaksAt = breaksAt;
		this.tells = tells;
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
			sided(all, fore, "arm" + s, side, 1.4, 2.8, 0.9, 2.9, 5.3, 4.0);
			sided(all, fore, "hand" + s, side, 1.4, 0.0, 2.2, 2.9, 3.0, 5.2);
			sided(all, HIND, "thigh" + s, side, 0.95, 3.0, -4.6, 2.8, 5.6, -1.3);
			sided(all, HIND, "ankle" + s, side, 1.1, 0.0, -5.0, 2.7, 3.1, -1.2);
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

	/** The bone each box goes with, by its place among them. */
	static int[] bones(final Skeleton bones) {
		return BOXES.stream().mapToInt(box -> bones.find(box.bone)).toArray();
	}

	/** Which quarter the box at this place in the list belongs to. */
	static DragonQuarter of(final int box) {
		return BOXES.get(box).of;
	}

	/** The one a box of this name belongs to. */
	static DragonQuarter of(final BeastPart part) {
		for (DragonQuarter quarter : ALL) {
			if (quarter.id.equals(part.id())) {
				return quarter;
			}
		}
		return CHEST;
	}
}
