package life.shizune.mistinn.thorn;

import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.living.Build;
import life.shizune.mistinn.living.Carriage;
import life.shizune.mistinn.living.Channel;
import org.joml.Vector3f;

/**
 * How the thorncrown is made: twenty-odd paces of it from tusk to club, low in front, on forelegs as thick as gateposts and
 * set wide. It is a third lighter than the white dragon and has no wings to carry about, so it gathers way in half the time,
 * and stops in half the ground.
 */
public final class ThornFrame {
	public static final Build BUILD = new Build(4.9F, 2.95F, 3.55F, 2.1F, 3.5F, 6.15F, 4.95F, 0.57F, 0.72F, 0.95F, 8.5F, 8.0F, 19.0F, 19.0F,
		62.0F, 26.0F, 150.0F, 0.73F, 0.29F, new float[] {0.0F, 0.24F, 0.5F, 0.74F}, 6.8F, new float[] {0.0F, 0.47F, 0.11F, 0.58F}, 1.2F,
		new float[][] {{0.61F, 2.8F, 11.74F, 0.0F}, {-0.61F, 2.8F, 11.74F, 0.0F}, {0.79F, 3.4F, 10.77F, 0.0F}, {-0.79F, 3.4F, 10.77F, 0.0F},
			{0.43F, 2.89F, 9.14F, 1.0F}, {-0.43F, 2.89F, 9.14F, 1.0F}, {0.43F, 3.03F, 10.22F, 1.0F}, {-0.43F, 3.03F, 10.22F, 1.0F}},
		new float[][] {{1.24F, 3.42F, 2.33F}, {-1.24F, 3.42F, 2.33F}, {1.25F, 4.25F, 3.86F}, {-1.25F, 4.25F, 3.86F}, {0.0F, 3.6F, 2.68F}, {0.0F, 3.36F, 0.19F}},
		new float[][] {{1.36F, 3.41F, -1.56F}, {-1.36F, 3.41F, -1.56F}, {0.78F, 3.38F, -3.78F}, {-0.78F, 3.38F, -3.78F}});

	/** A short thick neck that carries the head level with the chest or under it, a club of wood on the end of its tail, and no wings. */
	public static final Carriage HOLDS = new Carriage(Carriage.joints("neck", 5), Carriage.joints("tail", 12), "club", new Carriage.Swings(1.45F, 10.0F, 0.3F, 0.75F, 0.42F, 1.0F),
		0.72F, new Vector3f(0.0F, 5.4F, -0.6F),
		new Carriage.Head(new Vector3f(0.0F, -0.95F, 3.95F), new Vector3f(0.0F, -0.55F, 4.1F), new Vector3f(0.0F, 0.9F, 3.75F), new Vector3f(0.0F, 0.1F, 4.05F),
			new Vector3f(0.0F, 0.05F, 1.0F), new Vector3f(0.0F, -1.6F, 3.7F), 24.0F),
		new Carriage.Feet(new Vector3f(0.2F, -3.5F, 1.6F), new Vector3f(0.15F, -2.8F, -0.8F), new Vector3f(0.3F, -4.5F, 1.5F), new Vector3f(0.2F, -1.8F, -3.3F),
			new Vector3f(0.2F, -4.0F, 0.8F), 2.85F, 1.95F), false);

	/** How it carries itself when nothing is asked of it, with its hands open if it means to strike with them. */
	static void bears(final Body body, final float open, final boolean hands) {
		body.bearing[ThornDress.OPEN_LEFT.ordinal()] = open;
		body.bearing[ThornDress.OPEN_RIGHT.ordinal()] = open;
		body.bearing[ThornDress.PAW_LEFT.ordinal()] = hands ? 1.0F : 0.0F;
		body.bearing[ThornDress.PAW_RIGHT.ordinal()] = hands ? 1.0F : 0.0F;
		body.bearing[Channel.TAIL_BALANCE.ordinal()] = 0.9F;
	}

	private ThornFrame() {
	}
}
