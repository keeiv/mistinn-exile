package life.shizune.mistinn.client.guide;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import life.shizune.mistinn.Mistinn;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ARGB;

/**
 * The loose sheet, read one side at a time. Some of its words are written over in another hand's red ink, some are
 * blacked out, and some lie under a crawl of grey like a radio that has lost its station; every one of them can still
 * be read: the pointer held over red ink lifts it off what was under it, held over black scrapes it away, and the grey
 * draws back from the pointer.
 */
public final class GuideLeafScreen extends Screen {
	public static final int W = 176;
	public static final int H = 216;
	/** Where the words run on the sheet, and how wide. */
	public static final int TEXT_X = 16;
	public static final int TEXT_Y = 14;
	public static final int TEXT_W = 144;
	/** How far down the words may run before the arrows. */
	public static final int TEXT_BOTTOM = 194;
	private static final int ROW = 10;
	private static final int INK = HunterGuideScreen.INK;
	private static final int FADED = HunterGuideScreen.FADED;
	/** The other hand's ink: a dried red, near the guide's own but redder. */
	private static final int TAMPERED = 0xFF9C1E1A;
	private static final int[] GREY = {0xFF231E1A, 0xFF4A423B, 0xFF7C7268, 0xFFB5AA98};
	private static final Identifier SHEET = Mistinn.id("textures/gui/guide/leaf_sheet.png");
	/** How far in from the sheet's picture its paper begins. */
	private static final int PAPER = 12;
	/** What never opens a row. */
	private static final String CLOSING = "，。、；：！？」』）》〉…,.;:!?)";
	private static final Pattern SPAN = Pattern.compile("\\[([rxn]):([^\\]|]*)(?:\\|([^\\]]*))?\\]");

	private final Screen guide;
	private final List<String> sides;
	private int side;
	private Laid laid;
	private int ticks;
	private int sideTicks;
	/** Where the pointer was at the last frame, for what it lifts between frames. */
	private int mouseX;
	private int mouseY;

	public GuideLeafScreen(final Screen guide, final List<String> sides) {
		super(Component.empty());
		this.guide = guide;
		this.sides = sides.isEmpty() ? List.of("") : sides;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	protected void init() {
		super.init();
		if (this.laid == null) {
			this.laid = lay(this.font, this.sides.get(this.side));
			HunterGuideScreen.sound(SoundEvents.BOOK_PAGE_TURN);
		}
	}

	/** Which side is open (test hook). */
	public int side() {
		return this.side;
	}

	/** How many sides the sheet has (test hook). */
	public int sides() {
		return this.sides.size();
	}

	/** Turns to a side (test hook as well as the arrows). */
	public void turn(final int to) {
		int next = Math.max(0, Math.min(this.sides.size() - 1, to));
		if (next != this.side) {
			this.side = next;
			this.laid = lay(this.font, this.sides.get(next));
			this.sideTicks = 0;
			HunterGuideScreen.sound(SoundEvents.BOOK_PAGE_TURN);
		}
	}

	/** Lifts and scrapes everything on the open side at once (test hook, for a picture of what is under it all). */
	public void uncover() {
		for (Run run : this.laid.runs) {
			run.shown = run.length();
		}
	}

	/** How far down the open side's words run, from the top of the sheet (test hook). */
	public int bottom() {
		return this.laid.bottom;
	}

	/**
	 * The test hook: the middle of the first stretch of a kind on this side ('r' red over, 'x' blacked out, 'n' under the
	 * grey), on screen; empty if the side has none.
	 */
	public int[] spot(final char kind) {
		for (Run run : this.laid.runs) {
			if (run.kind == kind && !run.pieces.isEmpty()) {
				Piece piece = run.pieces.getFirst();
				return new int[] {this.left() + piece.x() + piece.w() / 2, this.top() + piece.y() + 4};
			}
		}
		return new int[0];
	}

	private int left() {
		return (this.width - W) / 2;
	}

	private int top() {
		return (this.height - H) / 2;
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(this.guide);
	}

	@Override
	public void tick() {
		this.ticks++;
		this.sideTicks++;
		int x = this.left();
		int y = this.top();
		for (Run run : this.laid.runs) {
			if (run.kind != 'p' && run.kind != 'n' && run.under(this.mouseX - x, this.mouseY - y)) {
				// red lifts in about half a second; black comes away a couple of letters a tick
				run.shown = Math.min(run.length(), run.shown + (run.kind == 'r' ? run.length() / 10.0F + 0.1F : 0.6F));
			}
		}
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		int x = this.left();
		int y = this.top();
		if (this.side > 0 && HunterGuideScreen.inside(event.x(), event.y(), x + 16, y + H - 21, 18, 12)) {
			this.turn(this.side - 1);
			return true;
		}
		if (this.side < this.sides.size() - 1 && HunterGuideScreen.inside(event.x(), event.y(), x + W - 34, y + H - 21, 18, 12)) {
			this.turn(this.side + 1);
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		int key = event.key();
		if (key == InputConstants.KEY_LEFT || key == InputConstants.KEY_A) {
			this.turn(this.side - 1);
			return true;
		}
		if (key == InputConstants.KEY_RIGHT || key == InputConstants.KEY_D) {
			this.turn(this.side + 1);
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		this.mouseX = mouseX;
		this.mouseY = mouseY;
		int x = this.left();
		int y = this.top();
		g.blit(RenderPipelines.GUI_TEXTURED, SHEET, x, y, 0.0F, 0.0F, W, H, W, H);
		Random grain = new Random(this.ticks / 2 * 31L + this.side);
		for (Picture picture : this.laid.pictures) {
			int px = x + TEXT_X;
			int py = y + picture.y;
			g.blit(RenderPipelines.GUI_TEXTURED, picture.texture, px, py, 0.0F, 0.0F, TEXT_W, 80, 288, 160, 288, 160);
		}
		for (Run run : this.laid.runs) {
			this.run(g, grain, run, x, y, mouseX, mouseY);
		}
		this.creep(g, grain, x, y, mouseX, mouseY);
		if (this.side > 0) {
			boolean hover = HunterGuideScreen.inside(mouseX, mouseY, x + 16, y + H - 21, 18, 12);
			g.blit(RenderPipelines.GUI_TEXTURED, HunterGuideScreen.ARROWS, x + 16, y + H - 21, 0.0F, hover ? 12 : 0, 18, 12, 36, 24);
		}
		if (this.side < this.sides.size() - 1) {
			boolean hover = HunterGuideScreen.inside(mouseX, mouseY, x + W - 34, y + H - 21, 18, 12);
			g.blit(RenderPipelines.GUI_TEXTURED, HunterGuideScreen.ARROWS, x + W - 34, y + H - 21, 18.0F, hover ? 12 : 0, 18, 12, 36, 24);
		}
		String count = (this.side + 1) + "/" + this.sides.size();
		g.text(this.font, count, x + W / 2 - this.font.width(count) / 2, y + H - 19, FADED, false);
		super.extractRenderState(g, mouseX, mouseY, a);
	}

	private void run(final GuiGraphicsExtractor g, final Random grain, final Run run, final int x, final int y, final int mouseX, final int mouseY) {
		switch (run.kind) {
			case 'r' -> {
				float lifted = run.length() == 0 ? 0.0F : run.shown / run.length();
				for (Piece piece : run.pieces) {
					float alpha = piece.under ? lifted : 1.0F - lifted;
					if (alpha > 0.02F) {
						int colour = piece.under ? INK : TAMPERED;
						g.text(this.font, piece.text, x + piece.x, y + piece.y, ARGB.color(Math.round(alpha * 255.0F), colour), false);
					}
				}
			}
			case 'x' -> {
				int left = Math.round(run.shown);
				for (Piece piece : run.pieces) {
					int px = x + piece.x;
					for (int i = 0; i < piece.text.length(); i++) {
						String letter = piece.text.substring(i, i + 1);
						int w = this.font.width(letter);
						if (piece.from + i < left) {
							g.text(this.font, letter, px, y + piece.y, INK, false);
						} else if (!letter.isBlank()) {
							// one block to a letter, as a hand blacking it out would lay them
							g.fill(px, y + piece.y - 1, px + Math.max(2, w - 1), y + piece.y + 8, 0xFF16110E);
						}
						px += w;
					}
				}
			}
			case 'n' -> {
				for (Piece piece : run.pieces) {
					g.text(this.font, piece.text, x + piece.x, y + piece.y, INK, false);
					int w = this.font.width(piece.text);
					this.grey(g, grain, x + piece.x - 1, y + piece.y - 2, w + 2, 11, mouseX, mouseY, 0.85F);
				}
			}
			default -> {
				for (Piece piece : run.pieces) {
					g.text(this.font, piece.text, x + piece.x, y + piece.y, run.faded ? FADED : INK, false);
				}
			}
		}
	}

	/**
	 * Grey crawl over a box: densest far from the pointer, thinning to nothing where it rests, so whatever it covers
	 * can be read by drawing the pointer along it.
	 */
	private void grey(final GuiGraphicsExtractor g, final Random grain, final int bx, final int by, final int bw, final int bh,
		final int mouseX, final int mouseY, final float most) {
		for (int py = by - 3; py < by + bh + 3; py++) {
			for (int px = bx - 4; px < bx + bw + 4; px++) {
				// the clearing runs along the row the pointer rests on, a few letters either way, and hardly up or down
				double far = Math.hypot((px - mouseX) / 2.4, py - mouseY);
				// thinning past the box's edge, so the grey frays out into the paper instead of stopping square
				double outside = Math.max(Math.max(bx - px, px - (bx + bw - 1)), Math.max(by - py, py - (by + bh - 1)));
				double edge = outside > 0 ? Math.max(0.0, 0.5 - outside * 0.14) : 1.0;
				double density = most * edge * Math.min(1.0, Math.max(0.0, (far - 8.0) / 22.0));
				if (grain.nextFloat() < density) {
					g.fill(px, py, px + 1, py + 1, GREY[grain.nextInt(GREY.length)]);
				}
			}
		}
	}

	/**
	 * The grey that clings to the sheet itself: it gathers at the inner edge the longer a side is held open, more on
	 * the later sides, and draws back from the pointer like the rest.
	 */
	private void creep(final GuiGraphicsExtractor g, final Random grain, final int x, final int y, final int mouseX, final int mouseY) {
		float grown = Math.min(1.0F, this.sideTicks / 400.0F) * (this.side + 1.0F) / this.sides.size();
		if (grown <= 0.05F) {
			return;
		}
		int reach = Math.round(10 + 34 * grown);
		int from = y + H - 30 - Math.round(120 * grown);
		for (int py = from; py < y + H - 24; py++) {
			int edge = Math.round(reach * (0.6F + 0.4F * (float) Math.sin((py + this.ticks * 0.15) * 0.21)));
			// from just inside the paper's torn edge (the sheet's picture has a clear margin round it)
			for (int px = x + PAPER; px < x + PAPER + edge; px++) {
				double fall = 1.0 - (px - x - (double) PAPER) / edge;
				double far = Math.hypot(px - mouseX, py - mouseY);
				if (grain.nextFloat() < fall * fall * 0.7 * Math.min(1.0, Math.max(0.0, (far - 6.0) / 26.0))) {
					g.fill(px, py, px + 1, py + 1, GREY[grain.nextInt(GREY.length)]);
				}
			}
		}
	}

	// ── Laying the words out ──────────────────────────────────────

	/** One stretch of words: plain, written over in red ('r'), blacked out ('x') or under the grey ('n'). */
	public static final class Run {
		final char kind;
		final boolean faded;
		final List<Piece> pieces = new ArrayList<>();
		/** How much has been lifted or scraped away: letters for black, a share of the letters for red. */
		float shown;
		private int letters;

		Run(final char kind, final boolean faded) {
			this.kind = kind;
			this.faded = faded;
		}

		float length() {
			return this.letters;
		}

		boolean under(final double mx, final double my) {
			for (Piece piece : this.pieces) {
				if (mx >= piece.x - 1 && mx <= piece.x + piece.w + 1 && my >= piece.y - 2 && my <= piece.y + 9) {
					return true;
				}
			}
			return false;
		}
	}

	/** A piece of a run on one row, where it sits on the sheet; for red, whether it is the words under the ink. */
	public record Piece(String text, int x, int y, int w, int from, boolean under) {
	}

	/** A drawing pasted on the side, and how far down it sits. */
	public record Picture(Identifier texture, int y) {
	}

	/** A side laid out: its runs, its pictures, and how far down it reaches. */
	public record Laid(List<Run> runs, List<Picture> pictures, int bottom) {
	}

	/** Lays a side's words out on the sheet, row by row, with the pictures in their places. */
	public static Laid lay(final Font font, final String side) {
		List<Run> runs = new ArrayList<>();
		List<Picture> pictures = new ArrayList<>();
		int y = TEXT_Y;
		for (String raw : side.split("\n", -1)) {
			if (raw.isBlank()) {
				y += ROW / 2;
				continue;
			}
			if (raw.startsWith("[img:")) {
				String[] parts = raw.substring(5, raw.length() - 1).split("\\|", 2);
				pictures.add(new Picture(Mistinn.id("textures/gui/guide/leaf_" + parts[0] + ".png"), y));
				y += 82;
				if (parts.length > 1) {
					Run caption = new Run('p', true);
					caption.pieces.add(new Piece(parts[1], TEXT_X + TEXT_W / 2 - font.width(parts[1]) / 2, y, font.width(parts[1]), 0, false));
					runs.add(caption);
					y += ROW;
				}
				continue;
			}
			boolean faded = raw.startsWith("~");
			boolean right = raw.startsWith(">>");
			String line = faded ? raw.substring(1).strip() : right ? raw.substring(2).strip() : raw;
			if (right) {
				Run signed = new Run('p', false);
				signed.pieces.add(new Piece(line, TEXT_X + TEXT_W - font.width(line), y, font.width(line), 0, false));
				runs.add(signed);
				y += ROW;
				continue;
			}
			int[] at = {TEXT_X, y};
			Matcher m = SPAN.matcher(line);
			int last = 0;
			while (m.find()) {
				if (m.start() > last) {
					runs.add(flow(font, new Run('p', faded), line.substring(last, m.start()), at, false));
				}
				char kind = m.group(1).charAt(0);
				Run run = new Run(kind, faded);
				if (kind == 'r') {
					int[] start = {at[0], at[1]};
					int[] red = {at[0], at[1]};
					flow(font, run, m.group(2), red, false);
					int[] under = {start[0], start[1]};
					flow(font, run, m.group(3) == null ? "" : m.group(3), under, true);
					// the words go on after whichever of the two ran further
					boolean redFurther = red[1] > under[1] || red[1] == under[1] && red[0] >= under[0];
					at[0] = redFurther ? red[0] : under[0];
					at[1] = redFurther ? red[1] : under[1];
				} else {
					flow(font, run, m.group(2), at, false);
				}
				runs.add(run);
				last = m.end();
			}
			if (last < line.length()) {
				runs.add(flow(font, new Run('p', faded), line.substring(last), at, false));
			}
			y = at[1] + ROW;
		}
		return new Laid(runs, pictures, y);
	}

	/** Lays words into a run from where the row stands, wrapping at the sheet's width; {@code at} moves on with them. */
	private static Run flow(final Font font, final Run run, final String text, final int[] at, final boolean under) {
		int from = run.letters;
		StringBuilder row = new StringBuilder();
		int rowX = at[0];
		int rowFrom = from;
		int i = 0;
		while (i < text.length()) {
			int end = unit(text, i);
			String unit = text.substring(i, end);
			int w = font.width(unit);
			// a stop or a comma hangs at the end of its row rather than open the next one
			if (at[0] + w > TEXT_X + TEXT_W && at[0] > TEXT_X && CLOSING.indexOf(unit.charAt(0)) < 0) {
				if (!row.isEmpty()) {
					run.pieces.add(new Piece(row.toString(), rowX, at[1], font.width(row.toString()), rowFrom, under));
				}
				row.setLength(0);
				at[0] = TEXT_X;
				at[1] += ROW;
				rowX = TEXT_X;
				rowFrom = from + i;
				if (unit.isBlank()) {
					i = end;
					rowFrom = from + i;
					continue;
				}
			}
			row.append(unit);
			at[0] += w;
			i = end;
		}
		if (!row.isEmpty()) {
			run.pieces.add(new Piece(row.toString(), rowX, at[1], font.width(row.toString()), rowFrom, under));
		}
		if (!under) {
			run.letters = from + text.length();
		}
		return run;
	}

	/** Where a unit of wrapping ends: one letter of Chinese or Japanese, a whole word otherwise, a space on its own. */
	private static int unit(final String text, final int i) {
		char c = text.charAt(i);
		if (c == ' ' || c >= 0x2E80) {
			return i + 1;
		}
		int end = i;
		while (end < text.length() && text.charAt(end) != ' ' && text.charAt(end) < 0x2E80) {
			end++;
		}
		return end;
	}
}
