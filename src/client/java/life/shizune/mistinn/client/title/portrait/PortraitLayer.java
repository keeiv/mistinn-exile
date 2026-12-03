package life.shizune.mistinn.client.title.portrait;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * Draws the hunter's own picture into the title scene, in the hunter's place between the deck and the railing: its feet
 * where the picture says, its height a share of the screen's, its width from its own shape, moving with the pointer as
 * the painted hunter does.
 */
public final class PortraitLayer {
	/** How far a breath lifts the hunter, as a share of its height, and how long one takes, in seconds. */
	private static final float BREATH = 0.007F;
	private static final float BREATH_SECONDS = 4.2F;

	private PortraitLayer() {
	}

	/** Where a picture stands on a screen, in screen units. */
	public record Placed(int x, int y, int w, int h) {
		public boolean contains(final double px, final double py) {
			return px >= this.x && px < this.x + this.w && py >= this.y && py < this.y + this.h;
		}
	}

	/** Where the picture stands, its feet moved by the pointer's offset times the layer's depth; null when it cannot be read. */
	public static @Nullable Placed place(final Portrait portrait, final int width, final int height, final float dx, final float dy) {
		String file = portrait.file();
		if (file == null) {
			return null;
		}
		int h = Math.max(1, Math.round(portrait.height() * height));
		PortraitImages.Image image = PortraitImages.get(file, h * pixelsPerUnit(height));
		if (image == null) {
			return null;
		}
		int w = Math.max(1, Math.round(h * image.width() / (float) image.height()));
		int x = Math.round(portrait.x() * width - w / 2.0F + dx);
		int y = Math.round(portrait.y() * height - h + dy);
		return new Placed(x, y, w, h);
	}

	private static float pixelsPerUnit(final int height) {
		return Minecraft.getInstance().getWindow().getHeight() / (float) Math.max(1, height);
	}

	/**
	 * Draws the picture with the pointer's offset, in the scene's light, breathing if asked, at a time in seconds;
	 * returns false when it cannot be read, so the painted hunter can stand in.
	 */
	public static boolean draw(final GuiGraphicsExtractor g, final Portrait portrait, final int width, final int height, final float dx, final float dy,
		final int light, final float time) {
		Placed placed = place(portrait, width, height, dx, dy);
		String file = portrait.file();
		PortraitImages.Image image = file == null || placed == null ? null : PortraitImages.get(file, placed.h() * pixelsPerUnit(height));
		if (placed == null || image == null) {
			return false;
		}
		int tint = Portraits.light() ? light : 0xFFFFFFFF;
		g.pose().pushMatrix();
		breathe(g, placed.x() + placed.w() / 2.0F, placed.y() + placed.h(), time);
		// mirrored by reading the texture right to left; a mirrored pose turns the quad's back to the screen and it is culled
		boolean flip = portrait.flip();
		g.blit(RenderPipelines.GUI_TEXTURED, image.texture(), placed.x(), placed.y(), flip ? image.width() : 0.0F, 0.0F, placed.w(), placed.h(),
			flip ? -image.width() : image.width(), image.height(), image.width(), image.height(), tint);
		g.pose().popMatrix();
		return true;
	}

	/** A slow breath about the feet: a little taller and a hair narrower in, back out; nothing when breathing is off. */
	public static void breathe(final GuiGraphicsExtractor g, final float feetX, final float feetY, final float time) {
		if (!Portraits.breathe()) {
			return;
		}
		float s = (Mth.sin(time * Mth.TWO_PI / BREATH_SECONDS) + 1.0F) * 0.5F;
		g.pose().translate(feetX, feetY);
		g.pose().scale(1.0F - BREATH * 0.4F * s, 1.0F + BREATH * s);
		g.pose().translate(-feetX, -feetY);
	}
}
