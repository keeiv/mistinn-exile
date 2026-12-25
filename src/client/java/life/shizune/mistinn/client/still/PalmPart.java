package life.shizune.mistinn.client.still;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Inside the shut hand there is nothing to see but the interface. The figure on it comes up to fill the picture; it has
 * always had its back to the hunter. It turns round.
 */
final class PalmPart extends StillPart {
	static final Identifier FACE = Mistinn.id("textures/gui/still/face.png");
	private static final int FACE_WIDTH = 320;
	private static final int FACE_HEIGHT = 180;
	private static final int NEARS = 30;
	private static final int TURNS = 118;
	private static final int EACH = 13;
	private static final int SPEAKS = 206;
	private static final int GONE = 292;
	private static final int STINGS = 338;
	private static final int CUT = 358;
	private static final int LENGTH = 402;

	@Override
	int length() {
		return LENGTH;
	}

	@Override
	void begin(final Minecraft mc) {
		StillWorld.clear(mc);
		StillClient.sound(MistinnSounds.STILL_HEART, 0.9F, 1.0F);
	}

	@Override
	void tick(final Minecraft mc, final int t) {
		StillInput.taken();
		StillHud.near = Track.part(t, NEARS, NEARS + 60);
		if (t >= TURNS && (t - TURNS) % EACH == 0 && StillHud.head < StillHud.HEAD_FRAMES - 1) {
			StillHud.head++;
			StillHud.knock(life.shizune.mistinn.body.BodyPart.HEAD, 1.2F);
			StillClient.sound(MistinnSounds.STILL_BONE, 0.7F, 1.0F - StillHud.head * 0.06F);
		}
		String said = Component.translatable("message.mistinn.still.place").getString();
		int pace = pace(said);
		int letter = (t - SPEAKS) / pace;
		if (t >= SPEAKS && (t - SPEAKS) % pace == 0 && letter < said.length()) {
			StillClient.sound(MistinnSounds.STILL_KEY, 0.5F, 0.7F);
		}
		if (t == GONE) {
			StillHud.seen = 0.0F;
			StillClient.silence();
		} else if (t == STINGS) {
			StillClient.sound(MistinnSounds.STILL_SCREAM, 1.0F, 1.0F);
			StillClient.sound(MistinnSounds.STILL_STING, 1.0F, 0.8F);
		} else if (t == CUT) {
			StillClient.silence();
		}
	}

	/** Ticks to a letter: all of it is there, in any language, a good while before it goes. */
	private static int pace(final String said) {
		return Math.clamp(48 / Math.max(1, said.length()), 1, 5);
	}

	@Override
	void over(final GuiGraphicsExtractor g, final float t) {
		StillText.dark(g, 1.0F);
		if (t < GONE) {
			StillHud.draw(g, t - (int) t);
			if (t >= SPEAKS) {
				String said = Component.translatable("message.mistinn.still.place").getString();
				StillText.draw(g, Component.literal(said.substring(0, Math.min(said.length(), 1 + (int) (t - SPEAKS) / pace(said)))), g.guiHeight() * 0.9F, 1.0F);
			}
		}
		if (t >= STINGS && t < CUT) {
			int beat = (int) (t * 1.5F);
			float hard = 10.0F * (1.0F - Track.part(t, STINGS, CUT)) + 2.0F;
			StillText.fill(g, FACE, FACE_WIDTH, FACE_HEIGHT, 1.12F + 0.5F * Track.ease(Track.part(t, STINGS, STINGS + 4)), (Track.chance(beat) - 0.5F) * hard,
				(Track.chance(beat + 90) - 0.5F) * hard);
		}
	}
}
