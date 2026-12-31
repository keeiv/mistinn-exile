package life.shizune.mistinn.dawn;

import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.living.Build;
import life.shizune.mistinn.living.Carriage;
import life.shizune.mistinn.living.Channel;
import org.joml.Vector3f;

/**
 * How the dawnmane is made: a mass of shoulder on two forelegs set wide, and behind it a pair of hind legs that never quite
 * stand up straight. It is as heavy as it looks, and it is off its mark before anybody thinks that it could be.
 */
public final class DawnFrame {
	public static final Build BUILD = new Build(5.2F, 3.25F, 3.75F, 2.45F, 3.65F, 7.35F, 5.7F, 0.58F, 0.8F, 1.0F, 13.0F, 11.0F, 26.0F, 26.0F,
		88.0F, 38.0F, 230.0F, 0.71F, 0.27F, new float[] {0.0F, 0.24F, 0.5F, 0.74F}, 7.6F, new float[] {0.0F, 0.47F, 0.12F, 0.59F}, 1.3F,
		new float[][] {{0.5F, 5.5F, 13.4F, 0.0F}, {-0.5F, 5.5F, 13.4F, 0.0F}, {0.95F, 5.2F, 11.0F, 0.0F}, {-0.95F, 5.2F, 11.0F, 0.0F},
			{0.6F, 4.4F, 12.7F, 1.0F}, {-0.6F, 4.4F, 12.7F, 1.0F}, {0.9F, 4.6F, 10.6F, 1.0F}, {-0.9F, 4.6F, 10.6F, 1.0F}},
		new float[][] {{1.6F, 4.05F, 2.3F}, {-1.6F, 4.05F, 2.3F}, {1.4F, 4.6F, 4.1F}, {-1.4F, 4.6F, 4.1F}, {0.0F, 3.75F, 3.2F}},
		new float[][] {{1.3F, 3.9F, -4.0F}, {-1.3F, 3.9F, -4.0F}, {1.1F, 4.45F, -1.8F}, {-1.1F, 4.45F, -1.8F}});
	/** A neck no longer than it need be, a great head carried under the line of its back, and a tail that stands up over it. */
	public static final Carriage HOLDS = new Carriage(Carriage.joints("neck", 5), Carriage.joints("tail", 12), "blade", new Carriage.Swings(1.7F, 9.0F, 0.34F, 1.3F, 0.6F, 1.7F),
		0.72F, new Vector3f(0.0F, 5.9F, -0.6F),
		new Carriage.Head(new Vector3f(0.0F, -0.70F, 3.75F), new Vector3f(0.0F, -0.40F, 3.85F), new Vector3f(0.0F, 1.3F, 3.45F), new Vector3f(0.0F, 0.2F, 3.85F),
			new Vector3f(0.0F, 0.05F, 1.0F), new Vector3f(0.0F, -0.75F, 4.85F), 26.0F),
		new Carriage.Feet(new Vector3f(0.2F, -3.8F, 1.9F), new Vector3f(0.15F, -3.0F, -0.6F), new Vector3f(0.3F, -4.9F, 1.7F), new Vector3f(0.2F, -1.9F, -3.3F),
			new Vector3f(0.2F, -4.3F, 0.9F), 3.0F, 2.4F), false);

	private DawnFrame() {
	}

	/** How it carries itself when nothing is asked of it: how far its ears are laid back, how far its plate stands off, and its claws out if it means to use them. */
	static void bears(final Body body, final float ears, final float plates, final boolean claws) {
		body.bearing[DawnDress.EARS.ordinal()] = ears;
		body.bearing[DawnDress.PLATES.ordinal()] = plates;
		body.bearing[DawnDress.PAW_LEFT.ordinal()] = claws ? 1.0F : 0.0F;
		body.bearing[DawnDress.PAW_RIGHT.ordinal()] = claws ? 1.0F : 0.0F;
		body.bearing[Channel.TAIL_BALANCE.ordinal()] = 0.8F;
	}
}
