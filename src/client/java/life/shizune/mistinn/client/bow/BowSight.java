package life.shizune.mistinn.client.bow;

import life.shizune.mistinn.weapon.bow.BowDraw;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/** What a hunter drawing a hunting bow sees of it: the string coming back with the pictures of the bow, and the view drawing in. */
public final class BowSight {
	/** When each picture of the drawn bow comes up, in ticks of an ordinary draw, as its item definition has it. */
	private static final float[] SHOWN = {2.0F, 14.0F, 28.0F};
	/** Where the string crosses the picture's diagonal, from its middle, slack and in each of the three. */
	private static final float[] STRING = {0.75F, 2.25F, 3.25F, 4.75F};
	/** The ticks before a picture in which the hand goes to where it has the string. */
	private static final float PULL = 5.0F;
	/** How much of the view a full draw takes in. */
	private static final float NARROWED = 0.18F;

	private BowSight() {
	}

	/** Where the hand on the string is on the picture. */
	public static float string(final LocalPlayer hunter, final float partial) {
		return string(BowDraw.drawn(hunter, partial));
	}

	/** The same for a bow drawn as far as in so many ticks of an ordinary draw. */
	public static float string(final float drawn) {
		float at = STRING[0];
		for (int i = 0; i < SHOWN.length; i++) {
			float pulled = Mth.clamp((drawn - SHOWN[i]) / Math.min(PULL, SHOWN[i]) + 1.0F, 0.0F, 1.0F);
			at += (STRING[i + 1] - STRING[i]) * pulled * pulled;
		}
		return at;
	}

	/** What is left of the width of the view of a hunter drawing. */
	public static float view(final Player hunter) {
		return 1.0F - NARROWED * Mth.square(Math.min(1.0F, BowDraw.drawn(hunter, 0.0F) / BowDraw.ticks(BowDraw.FULL)));
	}
}
