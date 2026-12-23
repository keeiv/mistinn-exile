package life.shizune.mistinn.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** How large the words across the middle of the screen can be drawn and still be read from end to end. */
public final class TitleFit {
	/** What is kept clear at each side of the screen. */
	private static final int MARGIN = 10;

	private TitleFit() {
	}

	/** The scale the game asked for, or as much of it as {@code room} allows. */
	public static float scale(final @Nullable Component words, final float asked, final int room) {
		int width = words == null ? 0 : Minecraft.getInstance().font.width(words);
		return width == 0 ? asked : Math.min(asked, (float) (room - 2 * MARGIN) / width);
	}
}
