package life.shizune.mistinn.rouge;

import java.util.List;
import life.shizune.mistinn.hunt.BeastPart;
import life.shizune.mistinn.living.Build;
import life.shizune.mistinn.living.Carriage;
import life.shizune.mistinn.living.Skeleton;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * How the rougeveil is made: a long back no higher than its hips, on legs that are always a little bent; a neck that comes up
 * out of it and holds a narrow head over everything else; and as much of it again behind, lying along the ground.
 */
final class RougeFrame {
	static final Build BUILD = new Build(5.2F, 2.7F, 4.25F, 2.1F, 4.95F, 5.35F, 5.5F, 0.52F, 0.7F, 0.85F, 9.0F, 8.0F, 18.0F, 22.0F,
		80.0F, 34.0F, 190.0F, 0.73F, 0.28F, new float[] {0.0F, 0.24F, 0.5F, 0.74F}, 7.0F, new float[] {0.0F, 0.47F, 0.12F, 0.59F}, 1.2F,
		new float[][] {{0.45F, 9.0F, 14.0F, 0.0F}, {-0.45F, 9.0F, 14.0F, 0.0F}, {0.48F, 9.0F, 9.9F, 0.0F}, {-0.48F, 9.0F, 9.9F, 0.0F},
			{0.2F, 8.55F, 13.4F, 1.0F}, {-0.2F, 8.55F, 13.4F, 1.0F}, {0.35F, 8.55F, 11.4F, 1.0F}, {-0.35F, 8.55F, 11.4F, 1.0F}},
		new float[][] {{1.0F, 3.15F, 2.5F}, {-1.0F, 3.15F, 2.5F}, {0.9F, 3.05F, 4.0F}, {-0.9F, 3.05F, 4.0F}, {0.0F, 3.05F, 3.4F}},
		new float[][] {{0.8F, 3.6F, -4.0F}, {-0.8F, 3.6F, -4.0F}, {0.75F, 3.45F, -2.2F}, {-0.75F, 3.45F, -2.2F}});
	static final Carriage HOLDS = new Carriage(Carriage.joints("neck", 6), Carriage.joints("tail", 8), "plume5b", new Carriage.Swings(1.25F, 5.0F, 0.34F, 1.5F, 1.2F, 1.6F),
		0.72F, new Vector3f(0.0F, 5.3F, -0.5F),
		new Carriage.Head(new Vector3f(0.0F, 4.75F, 5.65F), new Vector3f(0.0F, 2.4F, 7.2F), new Vector3f(0.0F, 5.3F, 5.2F), new Vector3f(0.0F, 1.2F, 8.0F),
			new Vector3f(0.0F, -0.05F, 1.0F), new Vector3f(0.0F, -0.7F, 4.0F), 50.0F),
		new Carriage.Feet(new Vector3f(0.2F, -3.4F, 1.7F), new Vector3f(0.15F, -2.6F, -0.6F), new Vector3f(0.3F, -4.3F, 1.6F), new Vector3f(0.2F, -1.8F, -3.2F),
			new Vector3f(0.2F, -3.9F, 0.9F), 3.2F, 2.3F), false);

	/** The room it takes up, a box to each reach of it, and the bone each goes with. */
	private static final String[] BONES = {"head", "neck4", "neck2", "chest", "back1", "pelvis", "tail3", "tail6"};
	static final List<BeastPart> PARTS = List.of(box(-1.1, 8.4, 9.4, 1.1, 11.0, 14.4), box(-1.2, 5.6, 7.4, 1.2, 9.4, 9.6), box(-1.5, 3.4, 4.6, 1.5, 6.8, 7.8), box(-2.0, 3.0, 1.0, 2.0, 7.6, 4.6),
		box(-1.7, 3.4, -2.6, 1.7, 7.0, 1.0), box(-1.9, 3.6, -6.6, 1.9, 7.3, -2.6), box(-1.2, 3.0, -11.4, 1.2, 6.4, -6.6), box(-1.1, 2.0, -16.2, 1.1, 5.0, -11.4));

	private RougeFrame() {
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
