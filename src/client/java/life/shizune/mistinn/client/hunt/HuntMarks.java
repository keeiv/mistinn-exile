package life.shizune.mistinn.client.hunt;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.hunt.HuntLog;
import life.shizune.mistinn.hunt.HuntMark;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import org.jspecify.annotations.Nullable;

/** How the marks of a kind are drawn, each a small picture: in full once earned, and barely there until then. */
public final class HuntMarks {
	public static final int SIZE = 9;
	private static final int GAP = 3;
	/** How wide all of them are beside each other. */
	public static final int WIDTH = HuntMark.values().length * (SIZE + GAP) - GAP;
	private static final int EARNED = 0xFFFFFFFF;
	private static final int WANTING = 0x38FFFFFF;
	/** What a row of them lies on: some of them are dark. */
	private static final int PAPER = 0xFFD8C8A0;

	private HuntMarks() {
	}

	public static void draw(final GuiGraphicsExtractor g, final HuntMark mark, final boolean earned, final int x, final int y) {
		g.blit(RenderPipelines.GUI_TEXTURED, Mistinn.id("textures/gui/mark/" + mark.id() + ".png"), x, y, 0.0F, 0.0F, SIZE, SIZE, SIZE, SIZE, earned ? EARNED : WANTING);
	}

	/** All of a kind's marks in a row from here, on a strip of paper. */
	public static void row(final GuiGraphicsExtractor g, final HuntLog.Line line, final int x, final int y) {
		g.fill(x - 3, y - 2, x + WIDTH + 3, y + SIZE + 2, PAPER);
		int at = x;
		for (HuntMark mark : HuntMark.values()) {
			draw(g, mark, mark.on(line), at, y);
			at += SIZE + GAP;
		}
	}

	/** The mark of a row that begins here which the mouse is on, or null for none. */
	public static @Nullable HuntMark under(final int x, final int y, final double mouseX, final double mouseY) {
		int i = (int) Math.floor((mouseX - x) / (SIZE + GAP));
		return mouseX >= x && i < HuntMark.values().length && mouseY >= y - 1 && mouseY < y + SIZE + 1 ? HuntMark.values()[i] : null;
	}
}
