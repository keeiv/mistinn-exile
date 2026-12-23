package life.shizune.mistinn.client.text;

import net.minecraft.util.Mth;

/**
 * How long words take to read, whatever they are written in. A letter of the alphabet says far less than a Chinese
 * character does, so a line counted letter by letter would come up slowly and stand on screen for twice as long in
 * English as in Chinese; here every line is measured in the characters it reads like.
 */
public final class Reading {
	/** How much of a character one letter of an alphabet is worth. */
	private static final float LETTER = 0.45F;
	/** From here on are the scripts read a character at a time: kana, the characters themselves, and their marks. */
	private static final char WHOLE = '\u2E80';

	private Reading() {
	}

	/** How many characters {@code text} reads like. */
	public static float weight(final String text) {
		float weight = 0.0F;
		for (int i = 0; i < text.length(); i++) {
			weight += text.charAt(i) >= WHOLE ? 1.0F : LETTER;
		}
		return weight;
	}

	/** Ticks until all of {@code text} is typed out at this many characters a second. */
	public static int ticks(final String text, final float perSecond) {
		return Math.round(weight(text) / perSecond * 20.0F);
	}

	/** How many letters of {@code text} are there after so many seconds at this many characters a second. */
	public static int typed(final String text, final float seconds, final float perSecond) {
		return text.isEmpty() ? 0 : Mth.clamp((int) (seconds * perSecond * text.length() / weight(text)), 0, text.length());
	}
}
