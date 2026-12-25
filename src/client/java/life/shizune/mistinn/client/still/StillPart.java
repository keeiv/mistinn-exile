package life.shizune.mistinn.client.still;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.jspecify.annotations.Nullable;

/** One stretch of the scene, run tick by tick on its own count from 0; {@link StillClient} plays them one after another. */
abstract class StillPart {
	/** How many ticks it runs. */
	abstract int length();

	void begin(final Minecraft mc) {
	}

	void tick(final Minecraft mc, final int t) {
	}

	/** Whatever way it is left: what it put into the world is taken out again. */
	void end(final Minecraft mc) {
	}

	/** Draws over everything the game has drawn, in the interface's own units. */
	void over(final GuiGraphicsExtractor g, final float t) {
	}

	/** Whether the game's own interface is put away. */
	boolean bare() {
		return true;
	}

	/** Where the view is, or null for the hunter's own eyes. */
	StillClient.@Nullable View view(final float t) {
		return null;
	}

	/** Whether the mouse and the keys are the scene's, and the hunter's legs with them. */
	boolean holds(final int t) {
		return true;
	}

	/** How fast the hunter walks ahead, 0 to 1. */
	float walks(final int t) {
		return 0.0F;
	}

	/** Whether a short press of Esc opens the game's menu here. */
	boolean pauses() {
		return true;
	}
}
