package life.shizune.mistinn.star;

import java.util.List;
import life.shizune.mistinn.hunt.BeastPart;
import life.shizune.mistinn.living.Build;
import life.shizune.mistinn.living.Carriage;
import life.shizune.mistinn.living.Skeleton;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * How the starwake is made: an arrow laid along the ground, deep in the breast and slight in the loins, on long lean legs; a
 * head carried low and far out before it, and a tail that goes on behind as straight as it can.
 */
final class StarFrame {
	static final Build BUILD = new Build(5.1F, 2.55F, 3.7F, 2.0F, 4.8F, 6.25F, 5.45F, 0.54F, 0.6F, 0.85F, 12.0F, 10.0F, 24.0F, 26.0F,
		90.0F, 30.0F, 210.0F, 0.72F, 0.26F, new float[] {0.0F, 0.24F, 0.5F, 0.74F}, 7.0F, new float[] {0.0F, 0.47F, 0.11F, 0.58F}, 1.25F,
		new float[][] {{0.13F, 6.3F, 15.36F, 0.0F}, {-0.13F, 6.3F, 15.36F, 0.0F}, {0.32F, 6.48F, 13.9F, 0.0F}, {-0.32F, 6.48F, 13.9F, 0.0F},
			{0.27F, 6.06F, 13.0F, 1.0F}, {-0.27F, 6.06F, 13.0F, 1.0F}, {0.4F, 6.17F, 11.9F, 1.0F}, {-0.4F, 6.17F, 11.9F, 1.0F}},
		new float[][] {{0.44F, 3.55F, 3.2F}, {-0.44F, 3.55F, 3.2F}, {0.0F, 3.42F, 3.7F}, {0.0F, 3.57F, 1.8F}},
		new float[][] {{0.74F, 3.42F, -1.1F}, {-0.74F, 3.42F, -1.1F}, {0.6F, 3.6F, -2.9F}, {-0.6F, 3.6F, -2.9F}});
	static final Carriage HOLDS = new Carriage(Carriage.joints("neck", 6), Carriage.joints("tail", 8), "veil2", new Carriage.Swings(1.35F, 4.0F, 0.30F, 1.3F, 0.5F, 1.1F),
		0.72F, new Vector3f(0.0F, 5.5F, -0.6F),
		new Carriage.Head(new Vector3f(0.0F, 1.5F, 6.6F), new Vector3f(0.0F, 0.5F, 7.0F), new Vector3f(0.0F, 2.9F, 6.0F), new Vector3f(0.0F, 0.7F, 7.0F),
			new Vector3f(0.0F, -0.07F, 1.0F), new Vector3f(0.0F, -0.85F, 3.9F), 50.0F),
		new Carriage.Feet(new Vector3f(0.2F, -3.6F, 1.5F), new Vector3f(0.15F, -2.6F, -0.9F), new Vector3f(0.3F, -4.5F, 1.4F), new Vector3f(0.2F, -1.8F, -3.4F),
			new Vector3f(0.2F, -3.8F, 0.9F), 2.9F, 2.4F), false);

	/** The room it takes up, a box to each reach of it, and the bone each goes with. */
	private static final String[] BONES = {"head", "neck4", "neck2", "chest", "back1", "pelvis", "tail3", "tail6"};
	static final List<BeastPart> PARTS = List.of(box(-1.2, 6.0, 10.4, 1.2, 8.9, 15.2), box(-1.3, 5.2, 7.4, 1.3, 8.2, 10.4), box(-1.6, 3.9, 4.6, 1.6, 7.7, 7.4), box(-2.1, 3.4, 1.0, 2.1, 8.6, 4.6),
		box(-1.7, 3.5, -2.6, 1.7, 7.6, 1.0), box(-1.9, 3.5, -6.6, 1.9, 7.2, -2.6), box(-1.2, 3.3, -11.4, 1.2, 6.6, -6.6), box(-0.9, 2.8, -16.9, 0.9, 5.2, -11.4));

	private StarFrame() {
	}

	private static BeastPart box(final double x0, final double y0, final double z0, final double x1, final double y1, final double z1) {
		return new BeastPart("body", new Vec3(x0, y0, z0), new Vec3(x1, y1, z1), Float.MAX_VALUE, List.of());
	}

	static int[] follows(final Skeleton bones) {
		int[] found = new int[BONES.length];
		for (int i = 0; i < BONES.length; i++) {
			found[i] = bones.find(BONES[i]);
		}
		return found;
	}
}
