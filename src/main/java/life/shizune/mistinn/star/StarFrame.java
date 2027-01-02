package life.shizune.mistinn.star;

import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.living.Build;
import life.shizune.mistinn.living.Carriage;
import life.shizune.mistinn.living.Channel;
import org.joml.Vector3f;

/**
 * How the starwake is made: an arrow laid along the ground, deep in the breast and slight in the loins, on long lean legs; a
 * head carried low and far out before it, and a tail that goes on behind as straight as it can.
 */
public final class StarFrame {
	public static final Build BUILD = new Build(5.1F, 2.55F, 3.7F, 2.0F, 4.8F, 6.25F, 5.45F, 0.54F, 0.6F, 0.85F, 12.0F, 10.0F, 24.0F, 26.0F,
		90.0F, 30.0F, 210.0F, 0.72F, 0.26F, new float[] {0.0F, 0.24F, 0.5F, 0.74F}, 7.0F, new float[] {0.0F, 0.47F, 0.11F, 0.58F}, 1.25F,
		new float[][] {{0.13F, 6.3F, 15.36F, 0.0F}, {-0.13F, 6.3F, 15.36F, 0.0F}, {0.32F, 6.48F, 13.9F, 0.0F}, {-0.32F, 6.48F, 13.9F, 0.0F},
			{0.27F, 6.06F, 13.0F, 1.0F}, {-0.27F, 6.06F, 13.0F, 1.0F}, {0.4F, 6.17F, 11.9F, 1.0F}, {-0.4F, 6.17F, 11.9F, 1.0F}},
		new float[][] {{0.44F, 3.55F, 3.2F}, {-0.44F, 3.55F, 3.2F}, {0.0F, 3.42F, 3.7F}, {0.0F, 3.57F, 1.8F}},
		new float[][] {{0.74F, 3.42F, -1.1F}, {-0.74F, 3.42F, -1.1F}, {0.6F, 3.6F, -2.9F}, {-0.6F, 3.6F, -2.9F}});
	public static final Carriage HOLDS = new Carriage(Carriage.joints("neck", 6), Carriage.joints("tail", 8), "veil2", new Carriage.Swings(1.35F, 4.0F, 0.30F, 1.3F, 0.5F, 1.1F),
		0.72F, new Vector3f(0.0F, 5.5F, -0.6F),
		new Carriage.Head(new Vector3f(0.0F, 1.5F, 6.6F), new Vector3f(0.0F, 0.5F, 7.0F), new Vector3f(0.0F, 2.9F, 6.0F), new Vector3f(0.0F, 0.7F, 7.0F),
			new Vector3f(0.0F, -0.07F, 1.0F), new Vector3f(0.0F, -0.85F, 3.9F), 50.0F),
		new Carriage.Feet(new Vector3f(0.2F, -3.6F, 1.5F), new Vector3f(-0.15F, -1.35F, -3.3F), new Vector3f(0.3F, -4.5F, 1.4F), new Vector3f(-0.1F, -0.9F, -4.7F),
			new Vector3f(0.2F, -3.8F, 0.9F), 2.9F, 2.4F), false, true);

	/** How much lower it hangs in the air than it stands, in metres. */
	private static final float SINKS = -2.2F;

	private StarFrame() {
	}

	/** How it carries itself when nothing is asked of it. */
	public static void bears(final Body body) {
		body.breaths = 7.0F;
		body.bearing[Channel.TAIL_BALANCE.ordinal()] = 0.8F;
	}

	/** The same off the ground: as low as its legs let it, drawn out along the one line, and both its arms blowing behind it. */
	public static void flies(final Body body, final float borne) {
		body.breaths = 7.0F + 9.0F * borne;
		body.bearing[Channel.TAIL_BALANCE.ordinal()] = 0.8F;
		body.bearing[Channel.HEAVE.ordinal()] = SINKS * borne;
		body.bearing[StarDress.JET_LEFT.ordinal()] = borne;
		body.bearing[StarDress.JET_RIGHT.ordinal()] = borne;
		body.bearing[StarDress.BLOWS.ordinal()] = borne;
	}
}
