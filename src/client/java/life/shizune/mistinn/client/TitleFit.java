package life.shizune.mistinn.client;

import life.shizune.mistinn.client.text.Reading;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** How large the words across the middle of the screen can be drawn and still be read from end to end. */
public final class TitleFit {
	/** What is kept clear at each side of the screen. */
	private static final int MARGIN = 10;
	/** From one row of a long notice to the next. */
	public static final int ROW = 12;
	/** The most ticks a notice stays, however long it is. */
	private static final int LONGEST = 160;

	private TitleFit() {
	}

	/** How wide a line may be on a screen this wide. */
	public static int room(final int screen) {
		return screen - 2 * MARGIN;
	}

	/** How many ticks a line over the hotbar needs to be read, up to {@link #LONGEST}: a moment to see it, and then as long as its words take. */
	public static int stay(final Component words) {
		return Math.min(LONGEST, 40 + Reading.ticks(words.getString(), 9.0F));
	}

	/** The scale the game asked for, or as much of it as {@code room} allows. */
	public static float scale(final @Nullable Component words, final float asked, final int room) {
		int width = words == null ? 0 : Minecraft.getInstance().font.width(words);
		return width == 0 ? asked : Math.min(asked, (float) room(room) / width);
	}
}
