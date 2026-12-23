package life.shizune.mistinn.client.title;

import life.shizune.mistinn.Mistinn;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;
import org.joml.Vector2f;

/**
 * One tile of the title screen's terminal: a thick plate of pale paper standing out of the screen, its side and its
 * shadow beneath it, its name large and dark, its English small under it, its number in a corner and a faint drawing of
 * what it opens behind the words. The tiles stand in a cluster turned into the screen, so a tile lives in the
 * cluster's own space: the screen draws it there ({@link #draw}), and asks the cluster ({@link Space}) where the pointer
 * falls in that space, so the tile answers to the pointer where it is seen. Under the pointer a tile rises off the
 * screen a little, its shadow deepens and its accent line runs the whole way along.
 */
public class TerminalTile extends AbstractButton {
	/** Where a point of the screen falls in the cluster's space. */
	public interface Space {
		Vector2f toLocal(double x, double y);
	}

	/** How a tile is drawn: the large one, a plain one, one filled with the accent, or one showing a picture. */
	public enum Kind {
		LARGE,
		PLAIN,
		ACCENT,
		PICTURE
	}

	private static final Identifier FACE = Mistinn.id("textures/gui/title/terminal/tile_light.png");
	private static final Identifier SIDE = Mistinn.id("textures/gui/title/terminal/tile_side.png");
	private static final int FACE_SIZE = 48;
	private static final int FACE_BORDER = 6;
	/** How thick a tile stands, and how far it rises under the pointer. */
	private static final int DEPTH = 4;
	private static final int RISE = 3;
	private static final int INK = 0xFF15171C;
	private static final int INK_SOFT = 0xFF5C5A62;

	private final Runnable action;
	private final Space space;
	private final String number;
	private final String english;
	private final Kind kind;
	private final int accent;
	private final @Nullable Identifier icon;
	/** For a picture tile: the picture, and the part of it shown. */
	private final @Nullable Identifier picture;
	private float hover;
	private long last = System.nanoTime();

	/**
	 * A tile at a place and size in the cluster's space, with its number ("01"), its name, its English, how it is drawn,
	 * the edition's accent (0xRRGGBB), the faint drawing behind its words (or none), the picture a picture tile shows
	 * (or none), the cluster it stands in and what it does.
	 */
	public TerminalTile(final int x, final int y, final int width, final int height, final String number, final Component message, final String english,
		final Kind kind, final int accent, final @Nullable Identifier icon, final @Nullable Identifier picture, final Space space, final Runnable action) {
		super(x, y, width, height, message);
		this.number = number;
		this.english = english;
		this.kind = kind;
		this.accent = accent;
		this.icon = icon;
		this.picture = picture;
		this.space = space;
		this.action = action;
	}

	@Override
	public void onPress(final InputWithModifiers input) {
		this.action.run();
	}

	/** Whether the pointer is on the tile as it is seen: the point is taken into the cluster's space first. */
	@Override
	public boolean isMouseOver(final double mouseX, final double mouseY) {
		Vector2f local = this.space.toLocal(mouseX, mouseY);
		return this.active && this.visible && local.x >= this.getX() && local.y >= this.getY() && local.x < this.getX() + this.getWidth()
			&& local.y < this.getY() + this.getHeight();
	}

	/** The screen draws the tile in the cluster's space, not the game: nothing is drawn here. */
	@Override
	protected void extractContents(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
	}

	/** Draws the tile, the pose already turned into the cluster's space; the pointer is given in screen space. */
	public void draw(final GuiGraphicsExtractor g, final double mouseX, final double mouseY) {
		long now = System.nanoTime();
		float dt = Math.min(0.1F, (now - this.last) / 1.0E9F);
		this.last = now;
		float target = this.isMouseOver(mouseX, mouseY) || this.isFocused() ? 1.0F : 0.0F;
		this.hover += (target - this.hover) * Math.min(1.0F, dt * (target > this.hover ? 12.0F : 6.0F));
		float h = this.hover;
		Font font = Minecraft.getInstance().font;
		int rise = Math.round(RISE * h);
		int x = this.getX() - rise;
		int y = this.getY() - rise;
		int w = this.getWidth();
		int ht = this.getHeight();

		// its shadow on the scene, deeper the higher it stands
		int shadow = DEPTH + 2 + rise * 2;
		g.fill(x + shadow, y + shadow, x + w + shadow, y + ht + shadow, (int) (0x50 + 0x30 * h) << 24);
		// its thickness: the right side and the underside of the plate
		g.blit(RenderPipelines.GUI_TEXTURED, SIDE, x + w, y + DEPTH, 0.0F, 0.0F, DEPTH, ht, 8, 48, 8, 48, this.active ? 0xFFFFFFFF : 0xFF8A8A8A);
		g.fill(x + DEPTH, y + ht, x + w + DEPTH, y + ht + DEPTH, this.kind == Kind.ACCENT ? darker(this.accent) : 0xFF56545C);
		// its face
		int tint = switch (this.kind) {
			case ACCENT -> 0xFF000000 | this.accent;
			default -> this.active ? 0xFFFFFFFF : 0xFFA8A6AE;
		};
		face(g, x, y, w, ht, tint);
		if (this.kind == Kind.PICTURE && this.picture != null) {
			// the picture fills the face inside a margin, darkened toward its foot where the name sits
			g.blit(RenderPipelines.GUI_TEXTURED, this.picture, x + 3, y + 3, 120.0F, 40.0F, w - 6, ht - 6, 240, 135, 480, 270);
			g.fillGradient(x + 3, y + ht / 3, x + w - 3, y + ht - 3, 0x00000000, 0xD0101216);
		}
		boolean light = this.kind == Kind.LARGE || this.kind == Kind.PLAIN;
		// the faint drawing of what it opens, large at its right
		if (this.icon != null && this.kind != Kind.PICTURE) {
			int size = Math.min(ht - 8, 64);
			g.blit(RenderPipelines.GUI_TEXTURED, this.icon, x + w - size - 6, y + (ht - size) / 2, 0.0F, 0.0F, size, size, 40, 40, 40, 40,
				light ? 0x58FFFFFF : 0x60FFFFFF);
		}
		// the accent line along its foot: a stub, the whole way under the pointer
		int line = Math.round(22 + (w - 22) * h);
		g.fill(x, y + ht - 3, x + line, y + ht - 1, this.kind == Kind.ACCENT ? 0xFFFFFFFF : 0xFF000000 | this.accent);

		int ink = light ? INK : 0xFFFFFFFF;
		int soft = light ? INK_SOFT : 0xD0FFFFFF;
		if (!this.active) {
			ink = 0xFF8A8890;
			soft = 0xFF8A8890;
		}
		g.text(font, this.number, x + 6, y + 5, light ? 0xFF000000 | this.accent : soft, false);
		String english = this.english.equalsIgnoreCase(this.getMessage().getString().replace("...", "").replace("…", "").trim()) ? "" : this.english;
		float scale = this.kind == Kind.LARGE ? 3.0F : ht >= 40 ? 2.0F : 1.0F;
		// a long name in a small window: only as large as the tile holds
		scale = Mth.clamp((w - 12.0F) / Math.max(1, font.width(this.getMessage())), 1.0F, scale);
		int nameY = ht >= 40 ? y + ht - 16 - Math.round(9 * scale) : y + (ht - 8) / 2;
		g.pose().pushMatrix();
		g.pose().translate(x + 7, nameY);
		g.pose().scale(scale, scale);
		g.text(font, this.getMessage(), 0, 0, ink, false);
		g.pose().popMatrix();
		if (ht >= 40) {
			g.text(font, english, x + 8, y + ht - 14, soft, false);
		} else {
			g.text(font, english, x + w - 8 - font.width(english), nameY, soft, false);
		}
	}

	/** The paper face stretched over the tile, its border kept whole (nine slices), tinted. */
	private static void face(final GuiGraphicsExtractor g, final int x, final int y, final int w, final int h, final int tint) {
		int b = FACE_BORDER;
		int mid = FACE_SIZE - 2 * b;
		int iw = w - 2 * b;
		int ih = h - 2 * b;
		slice(g, x, y, b, b, 0, 0, b, b, tint);
		slice(g, x + w - b, y, b, b, FACE_SIZE - b, 0, b, b, tint);
		slice(g, x, y + h - b, b, b, 0, FACE_SIZE - b, b, b, tint);
		slice(g, x + w - b, y + h - b, b, b, FACE_SIZE - b, FACE_SIZE - b, b, b, tint);
		slice(g, x + b, y, iw, b, b, 0, mid, b, tint);
		slice(g, x + b, y + h - b, iw, b, b, FACE_SIZE - b, mid, b, tint);
		slice(g, x, y + b, b, ih, 0, b, b, mid, tint);
		slice(g, x + w - b, y + b, b, ih, FACE_SIZE - b, b, b, mid, tint);
		slice(g, x + b, y + b, iw, ih, b, b, mid, mid, tint);
	}

	private static void slice(final GuiGraphicsExtractor g, final int x, final int y, final int w, final int h, final int u, final int v, final int uw,
		final int vh, final int tint) {
		if (w > 0 && h > 0) {
			g.blit(RenderPipelines.GUI_TEXTURED, FACE, x, y, u, v, w, h, uw, vh, FACE_SIZE, FACE_SIZE, tint);
		}
	}

	private static int darker(final int rgb) {
		int r = (rgb >> 16 & 0xFF) * 3 / 5;
		int gr = (rgb >> 8 & 0xFF) * 3 / 5;
		int b = (rgb & 0xFF) * 3 / 5;
		return 0xFF000000 | r << 16 | gr << 8 | b;
	}

	@Override
	protected void updateWidgetNarration(final NarrationElementOutput output) {
		this.defaultButtonNarrationText(output);
	}
}
