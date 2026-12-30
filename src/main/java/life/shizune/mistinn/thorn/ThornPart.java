package life.shizune.mistinn.thorn;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.hunt.BeastPart;
import life.shizune.mistinn.living.Hands;
import life.shizune.mistinn.living.Skeleton;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The parts of the thorncrown a hunter may work at, in the order they are told by. Each is made of boxes that follow its
 * bones; what is done to any of them is done to the part, and to whatever thorns grow there.
 */
public enum ThornPart {
	/** Shares of its whole health: what it takes to break the part (0 for one that never does), and how a blow there tells. */
	LEFT("left", 0.13F, 1.0F, ThornQuarter.LEFT_CROWN),
	RIGHT("right", 0.13F, 1.0F, ThornQuarter.RIGHT_CROWN),
	TAIL("tail", 0.15F, 1.0F, ThornQuarter.TAIL),
	HEAD("head", 0.17F, 1.3F, null),
	BODY("body", 0.0F, 0.78F, ThornQuarter.BACK),
	LEFT_ARM("left_arm", 0.12F, 0.9F, ThornQuarter.LEFT_ARM),
	RIGHT_ARM("right_arm", 0.12F, 0.9F, ThornQuarter.RIGHT_ARM);

	private static final ThornPart[] ALL = values();
	public final String id;
	public final float breaksAt;
	public final float tells;
	/** The thorns that grow there, if any do. */
	public final @Nullable ThornQuarter thorns;

	/** One box of a part, as it lies at rest, and the bone it goes with. */
	private record Box(ThornPart of, String bone, double x0, double y0, double z0, double x1, double y1, double z1) {
	}

	private static final List<Box> BOXES = boxes();
	/** The same as the beast's own list of parts asks for them, in the same order. */
	static final List<BeastPart> PARTS = parts(BOXES);
	/** What sticks out past those: blows meet it, and nothing else goes by it. */
	private static final List<Box> OUTER = outer();
	private static final List<BeastPart> EDGES = parts(OUTER);
	/** How many degrees sooner a blow that passes between two goes to one that can be broken. */
	private static final double SHY = 6.0;

	ThornPart(final String id, final float breaksAt, final float tells, final @Nullable ThornQuarter thorns) {
		this.id = id;
		this.breaksAt = breaksAt;
		this.tells = tells;
		this.thorns = thorns;
	}

	private static List<BeastPart> parts(final List<Box> boxes) {
		return boxes.stream().map(box -> new BeastPart(box.of.id, new Vec3(box.x0, box.y0, box.z0), new Vec3(box.x1, box.y1, box.z1), Float.MAX_VALUE, List.of())).toList();
	}

	private static List<Box> boxes() {
		List<Box> all = new ArrayList<>();
		all.add(new Box(HEAD, "head", -1.9, 3.4, 7.6, 1.9, 7.4, 12.6));
		all.add(new Box(BODY, "neck3", -1.8, 4.1, 3.8, 1.8, 8.2, 7.8));
		all.add(new Box(BODY, "chest", -2.4, 3.5, 0.8, 2.4, 8.9, 4.2));
		all.add(new Box(BODY, "back1", -2.1, 3.5, -2.3, 2.1, 8.2, 0.8));
		all.add(new Box(BODY, "pelvis", -2.1, 3.5, -6.0, 2.1, 7.0, -2.3));
		for (int side = 1; side >= -1; side -= 2) {
			boolean left = side > 0;
			String s = left ? "_l" : "_r";
			ThornPart arm = left ? LEFT_ARM : RIGHT_ARM;
			ThornPart crown = left ? LEFT : RIGHT;
			sided(all, arm, "arm" + s, side, 1.8, 3.0, 1.0, 4.2, 6.2, 4.3);
			sided(all, arm, "fore" + s, side, 1.9, 1.2, 1.1, 4.1, 3.8, 3.9);
			sided(all, arm, "hoof1" + s, side, 1.8, 0.0, 2.6, 4.2, 1.2, 4.6);
			sided(all, BODY, "thigh" + s, side, 0.9, 2.4, -5.4, 3.4, 6.2, -1.7);
			sided(all, BODY, "hoof2" + s, side, 1.2, 0.0, -4.0, 3.0, 1.0, -1.4);
			sided(all, crown, "bough1" + s, side, 1.7, 8.0, -1.2, 4.2, 10.8, 1.5);
			sided(all, crown, "bough2" + s, side, 3.8, 9.8, -1.2, 7.2, 12.8, 1.8);
		}
		all.add(new Box(TAIL, "tail2", -1.0, 3.0, -9.3, 1.0, 5.6, -6.0));
		all.add(new Box(TAIL, "tail6", -0.9, 2.2, -12.2, 0.9, 4.2, -9.3));
		all.add(new Box(TAIL, "tail9", -0.7, 1.4, -15.3, 0.7, 3.2, -12.2));
		all.add(new Box(TAIL, "club", -1.8, 0.2, -20.0, 1.8, 3.4, -15.3));
		return List.copyOf(all);
	}

	private static List<Box> outer() {
		List<Box> all = new ArrayList<>();
		for (int side = 1; side >= -1; side -= 2) {
			boolean left = side > 0;
			String s = left ? "_l" : "_r";
			ThornPart arm = left ? LEFT_ARM : RIGHT_ARM;
			ThornPart crown = left ? LEFT : RIGHT;
			sided(all, HEAD, "head", side, 1.9, 5.4, 7.4, 4.4, 8.4, 12.8);
			sided(all, arm, "digit2" + s, side, 1.7, 0.1, 4.3, 4.2, 0.9, 6.8);
			sided(all, arm, "guard" + s, side, 3.2, 5.5, 0.4, 5.0, 8.4, 3.6);
			sided(all, arm, "brace" + s, side, 3.3, 1.5, -0.1, 5.0, 4.2, 2.8);
			sided(all, BODY, "shin" + s, side, 1.5, 1.6, -3.9, 2.9, 3.6, -1.6);
			sided(all, crown, "ray1a" + s, side, 6.0, 11.4, 0.6, 7.9, 14.4, 2.8);
			sided(all, crown, "ray2a" + s, side, 6.0, 11.2, 0.2, 9.4, 13.3, 1.5);
			sided(all, crown, "ray3a" + s, side, 5.0, 10.7, -1.7, 7.9, 12.9, 0.9);
			sided(all, crown, "ray4a" + s, side, 3.9, 10.1, -3.2, 5.8, 12.4, 0.1);
			sided(all, crown, "ray5a" + s, side, 3.3, 9.6, -3.6, 4.2, 11.7, 0.0);
			sided(all, crown, "ray6a" + s, side, 2.2, 8.7, -2.5, 3.2, 10.5, 0.7);
		}
		all.add(new Box(BODY, "mane3", -1.6, 8.6, -0.6, 1.6, 10.3, 3.4));
		all.add(new Box(BODY, "mane2", -1.6, 8.0, 3.4, 1.6, 9.9, 5.8));
		return List.copyOf(all);
	}

	private static void sided(final List<Box> all, final ThornPart of, final String bone, final int side, final double in, final double y0, final double z0,
		final double out, final double y1, final double z1) {
		all.add(new Box(of, bone, Math.min(in * side, out * side), y0, z0, Math.max(in * side, out * side), y1, z1));
	}

	/** The bone each box goes with, by its place among them. */
	static int[] bones(final Skeleton bones) {
		return BOXES.stream().mapToInt(box -> bones.find(box.bone)).toArray();
	}

	/** How it is struck: by all of that, and between two of its parts sooner on the one that can be broken. */
	static Hands hands(final Thorncrown crown) {
		Skeleton bones = crown.body().pose.bones;
		return new Hands(crown, EDGES, OUTER.stream().mapToInt(box -> bones.find(box.bone)).toArray(), part -> named(part).breaksAt > 0.0F ? 0.0 : SHY);
	}

	/** The one a box of this name belongs to. */
	static ThornPart of(final BeastPart part) {
		return named(part.id());
	}

	static ThornPart named(final String name) {
		for (ThornPart part : ALL) {
			if (part.id.equals(name)) {
				return part;
			}
		}
		return BODY;
	}
}
