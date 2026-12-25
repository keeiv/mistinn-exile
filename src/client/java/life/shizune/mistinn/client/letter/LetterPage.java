package life.shizune.mistinn.client.letter;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.client.text.LineBreak;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * One page of the letter, laid out for the language it is read in: its rows, the slips pasted among them, and what is
 * stuck beside them. The words run down the left and the pictures down the right; the last page is signed. Pages past the
 * letter's own are what the hunter wrote in the book it was made of.
 */
final class LetterPage {
	/** The letter's own pages. */
	static final int PAGES = 12;
	/** The page about waiting for them, with nothing beside it. */
	private static final int WAITED = 6;
	/** Where the words are on the sheet, and the height they may take. */
	static final int LEFT = 24;
	static final int TOP = 20;
	static final int ROOM = 164;
	/** How wide a page's words run: beside two columns of stamps, beside one, and with nothing beside them. */
	private static final int SLIM = 168;
	private static final int NARROW = 184;
	private static final int OWN = 246;
	private static final int BESIDE_TAPE = 206;
	/** The two columns of stamps, and from one row of them to the next. */
	private static final int COLUMN = 202;
	private static final int COLUMNS = 36;
	private static final int STAMPS = 51;
	/** What a paragraph begins with that is on a slip of paper of its own. */
	private static final char SLIP = '▸';
	/** What a paragraph left empty leaves on the sheet, and how much longer the pen waits there. */
	private static final int BREATH = 24;
	private static final int WAITS = 1100;
	/** From one row to the next, and what is between two paragraphs besides: as much air as the page has room for. */
	private static final int[][] SPACED = {{14, 9}, {13, 8}, {12, 7}, {11, 6}, {10, 5}, {10, 3}, {9, 4}};
	/** The rows of the hunter's own pages. */
	private static final int ROW = 11;
	private static final int INK = 0xFF5B4636;
	private static final int OWN_INK = 0xFF3A5488;
	private static final int PASTED = 0xFF3F4A57;
	private static final int FAINT = 0xFF8A6B4C;
	private static final int SIGNED = 0xFFB9481F;
	/** Milliseconds from one row's ink to the next one's, and that a row takes to dry. */
	private static final int EACH = 110;
	private static final int DRIES = 380;
	/** What stands in the words for what the juice was spilt on. */
	private static final char SPILT = '■';

	/** A row of words, how far along and down the page it is, in what ink, and how many milliseconds in it is written. */
	private record Row(Component words, int x, int y, int ink, int at) {
	}

	/** A slip pasted on the page: its paper, where it is, and when it is put there. */
	private record Slip(LetterArt paper, int x, int y, int at) {
	}

	private final int number;
	private final List<Row> rows = new ArrayList<>();
	private final List<Slip> slips = new ArrayList<>();
	private int foot;
	/** When the next row is written. */
	private int clock;
	/** Where the juice is, in the middle of what it covers, or null. */
	private int @Nullable [] spill;
	/** Where the name is signed, on the last page. */
	private int signature;

	private LetterPage(final int number) {
		this.number = number;
	}

	/** Every page of the letter and, after it, of what was written in the book. One page is another for a hunter who had never fallen. */
	static List<LetterPage> all(final Font font, final List<String> written, final boolean unfallen) {
		List<LetterPage> pages = new ArrayList<>();
		for (int number = 1; number <= PAGES; number++) {
			pages.add(own(font, number, Language.getInstance().getOrDefault("letter.mistinn." + number + (number == WAITED && unfallen ? "b" : ""))));
		}
		for (String page : written) {
			if (!page.isBlank()) {
				copied(font, page, pages);
			}
		}
		return pages;
	}

	/** The airiest of {@link #SPACED} that leaves the page on the sheet. */
	private static LetterPage own(final Font font, final int number, final String words) {
		LetterPage page = own(font, number, words, SPACED[0]);
		for (int i = 1; i < SPACED.length && page.foot > ROOM; i++) {
			page = own(font, number, words, SPACED[i]);
		}
		return page;
	}

	private static LetterPage own(final Font font, final int number, final String words, final int[] spaced) {
		LetterPage page = new LetterPage(number);
		int y = 0;
		for (String paragraph : words.split("\n")) {
			if (paragraph.isBlank()) {
				y += BREATH;
				page.clock += WAITS;
			} else if (paragraph.charAt(0) == SLIP) {
				y = page.pasted(font, paragraph.substring(1), y) + spaced[1] / 2;
			} else {
				// words after a slip stand clear of its edge
				y += page.slips.isEmpty() ? 0 : spaced[1];
				for (String line : LineBreak.lines(font, paragraph, width(number))) {
					page.add(font, line, y, INK);
					y += spaced[0];
				}
				y += spaced[1];
			}
		}
		page.foot = y - spaced[1];
		if (number == PAGES) {
			page.signature = y + 2 * spaced[1];
			page.foot = page.signature + 18;
		}
		return page;
	}

	private static int width(final int number) {
		return switch (number) {
			case 2, 3, 4, 5, 9 -> SLIM;
			case WAITED, 7, 8 -> OWN;
			default -> NARROW;
		};
	}

	/** One slip with its words on it; how far down the page the next thing may go. */
	private int pasted(final Font font, final String words, final int y) {
		List<String> lines = LineBreak.lines(font, words, LetterArt.SLIP.width - 28);
		boolean odd = this.slips.size() % 2 == 1;
		LetterArt paper = lines.size() > 1 ? odd ? LetterArt.SLIP_B : LetterArt.SLIP : odd ? LetterArt.SLIP_SHORT_B : LetterArt.SLIP_SHORT;
		int x = odd ? 8 : 0;
		this.clock += EACH;
		this.slips.add(new Slip(paper, x, y, this.clock));
		for (int i = 0; i < lines.size(); i++) {
			this.rows.add(new Row(Component.literal(lines.get(i)), x + 14, y + (lines.size() > 1 ? 5 : 4) + i * 10, PASTED, this.clock));
		}
		this.clock += EACH * 3;
		return y + paper.height + 1;
	}

	private void add(final Font font, final String line, final int y, final int ink) {
		int from = line.indexOf(SPILT);
		if (from < 0) {
			this.write(Component.literal(line), y, ink);
			return;
		}
		int to = line.lastIndexOf(SPILT) + 1;
		int left = font.width(line.substring(0, from));
		// the letters under the juice keep their place, and are not there to be read
		StringBuilder under = new StringBuilder("·");
		while (font.width(under.toString()) < font.width(line.substring(from, to))) {
			under.append('·');
		}
		MutableComponent words = Component.literal(line.substring(0, from)).append(Component.literal(under.toString()).withColor(0xF2A23C));
		this.spill = new int[] {left + font.width(under.toString()) / 2, y + 4};
		this.write(words.append(line.substring(to)), y, ink);
	}

	private void write(final Component words, final int y, final int ink) {
		this.rows.add(new Row(words, 0, y, ink, this.clock));
		this.clock += EACH;
	}

	/** A page of the hunter's own, over as many of the letter's as it takes. A word from whoever carried it stands over the first. */
	private static void copied(final Font font, final String text, final List<LetterPage> pages) {
		LetterPage page = new LetterPage(0);
		int y = 0;
		if (pages.size() == PAGES) {
			for (String line : LineBreak.lines(font, Language.getInstance().getOrDefault("letter.mistinn.yours"), BESIDE_TAPE)) {
				page.write(Component.literal(line), y, FAINT);
				y += ROW;
			}
			y += 6;
		}
		for (String paragraph : text.split("\n", -1)) {
			List<String> lines = paragraph.isBlank() ? List.of("") : LineBreak.lines(font, paragraph, OWN);
			for (String line : lines) {
				if (y + ROW > ROOM) {
					page.foot = y;
					pages.add(page);
					page = new LetterPage(0);
					y = 0;
				}
				page.write(Component.literal(line), y, OWN_INK);
				y += ROW;
			}
		}
		page.foot = y;
		pages.add(page);
	}

	/** How far down the sheet its last row ends, from the first. */
	int foot() {
		return this.foot;
	}

	/** Milliseconds until the last of it is dry. */
	int dry() {
		return this.clock + DRIES * 2;
	}

	private static float ink(final long since, final int at) {
		return Mth.clamp((since - at) / (float) DRIES, 0.0F, 1.0F);
	}

	private static int inked(final int colour, final float share) {
		return Math.max(4, Math.round(share * 255.0F)) << 24 | colour & 0xFFFFFF;
	}

	/** Draws the page on a sheet whose corner is at {@code x}, {@code y}, {@code since} milliseconds after it was turned to. */
	void draw(final GuiGraphicsExtractor g, final Font font, final int x, final int y, final long since) {
		this.beside(g, font, x, y);
		// a short page sits a little above the middle of the sheet
		int top = y + TOP + (this.number == 0 ? 0 : Math.max(0, (ROOM - this.foot) * 2 / 5));
		for (Slip slip : this.slips) {
			float share = ink(since, slip.at());
			if (share > 0.0F) {
				slip.paper().at(g, x + LEFT + slip.x(), top + slip.y() - Math.round((1.0F - share) * 3.0F), share);
			}
		}
		for (Row row : this.rows) {
			float share = ink(since, row.at());
			if (share > 0.0F) {
				g.text(font, row.words(), x + LEFT + row.x(), top + row.y(), inked(row.ink(), share), false);
			}
			if (this.spill != null && row.y() == this.spill[1] - 4 && share > 0.3F) {
				LetterArt.STAIN.at(g, x + LEFT + this.spill[0] - LetterArt.STAIN.width / 2, top + this.spill[1] - LetterArt.STAIN.height / 2);
			}
		}
		if (this.number == PAGES) {
			this.sign(g, font, x + LEFT, top + this.signature, ink(since, this.clock));
		}
	}

	private void sign(final GuiGraphicsExtractor g, final Font font, final int x, final int y, final float share) {
		if (share <= 0.0F) {
			return;
		}
		g.pose().pushMatrix();
		g.pose().translate(x + 6, y);
		g.pose().scale(2.0F, 2.0F);
		g.text(font, Component.literal("keeiv").withStyle(style -> style.withItalic(true)), 0, 0, inked(SIGNED, share), false);
		g.pose().popMatrix();
	}

	/** What is stuck on this page. */
	private void beside(final GuiGraphicsExtractor g, final Font font, final int x, final int y) {
		switch (this.number) {
			case 1 -> {
				LetterArt.BLOSSOM.at(g, x + 240, y + 26);
				LetterArt.SPRIG.at(g, x + 208, y + 138);
			}
			case 2 -> {
				stamps(g, font, x, y + 44, "anchor_blade", "", "mist_spear", "", "salt_fang", "", "bell_greatsword", "");
				LetterArt.POSTMARK.at(g, x + 208, y + 22);
			}
			case 3 -> {
				stamps(g, font, x, y + 44, "salt", "salt", "backpack_1", "pack", "hunter_guide", "guide", "diamond_greatsword", "sword");
				LetterArt.TAPE_ORANGE.at(g, x + 236, y + 39);
			}
			case 4 -> stamps(g, font, x, y + 21, "dunecoil_fang", "fang", "greatpincer_claw", "claw", "stormhide_horn", "horn", "scorchwing_sac", "sac",
				"frostmane_fist", "fist", "rockjaw_jaw", "jaw");
			case 5 -> {
				stamps(g, font, x, y + 21, "refined_diamond", "diamond", "grindmaw_gizzard", "stomach", "cinder_heart", "heart");
				LetterArt.STAMP_SKY.stamp(g, font, LetterArt.now("cinder_heart"), x + COLUMN + COLUMNS, y + 21 + STAMPS, "heart_now");
				LetterArt.STAMP.stamp(g, font, LetterArt.then("bell_salve"), x + COLUMN + COLUMNS / 2, y + 21 + 2 * STAMPS, "salve");
			}
			case WAITED, 7, 8 -> {
			}
			case 10 -> {
				LetterArt.STAMP.stamp(g, font, LetterArt.now("backpack_1"), x + 226, y + 48, "parcel");
				LetterArt.POSTMARK.at(g, x + 214, y + 24);
				LetterArt.POSTMARK.at(g, x + 206, y + 36);
				LetterArt.POSTMARK.at(g, x + 218, y + 46);
				LetterArt.SODA.at(g, x + 230, y + 124);
			}
			case 9 -> {
				LetterArt.STAMP.stamp(g, font, LetterArt.then("splint"), x + COLUMN, y + 34, "splint");
				LetterArt.STAMP_SKY.stamp(g, font, LetterArt.now("splint"), x + COLUMN + COLUMNS, y + 34, "heart_now");
				LetterArt.SLICE.at(g, x + 219, y + 116);
			}
			case 11 -> {
				LetterArt.PEEL.at(g, x + 222, y + 44);
				LetterArt.HALF.at(g, x + 232, y + 148);
			}
			case PAGES -> LetterArt.CHIME.at(g, x + 228, y + 34);
			default -> LetterArt.TAPE_SKY.at(g, x + 236, y + 12);
		}
	}

	/** Old pictures on stamps, two to a row, each followed by what is written under it. */
	private static void stamps(final GuiGraphicsExtractor g, final Font font, final int x, final int y, final String... pictures) {
		for (int i = 0; i < pictures.length / 2; i++) {
			LetterArt frame = (i + i / 2) % 2 == 0 ? LetterArt.STAMP : LetterArt.STAMP_SKY;
			frame.stamp(g, font, LetterArt.then(pictures[2 * i]), x + COLUMN + i % 2 * COLUMNS, y + i / 2 * STAMPS, pictures[2 * i + 1]);
		}
	}
}
