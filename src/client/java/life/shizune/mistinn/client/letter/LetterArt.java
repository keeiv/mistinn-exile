package life.shizune.mistinn.client.letter;

import life.shizune.mistinn.Mistinn;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** The letter's paper, and all that is stuck on it. The pictures are drawn at their own size, one pixel to a pixel of the screen's scale. */
enum LetterArt {
	SHEET("sheet", 296, 204),
	ENVELOPE("envelope", 232, 148),
	BACK("letter_back", 232, 148),
	SEAL("seal", 26, 26),
	STAMP("stamp", 34, 38),
	STAMP_SKY("stamp_sky", 34, 38),
	POSTMARK("postmark", 58, 40),
	TAPE_ORANGE("tape_orange", 38, 12),
	TAPE_SKY("tape_sky", 38, 12),
	SLICE("slice", 44, 44),
	HALF("half", 30, 22),
	BLOSSOM("blossom", 26, 26),
	SPRIG("sprig", 64, 40),
	PEEL("peel", 40, 34),
	STAIN("stain", 30, 20),
	CHIME("chime", 34, 84),
	SODA("soda", 34, 52),
	SLIP("slip", 240, 28),
	SLIP_B("slip_b", 240, 28),
	SLIP_SHORT("slip_short", 240, 17),
	SLIP_SHORT_B("slip_short_b", 240, 17),
	NEXT("next", 24, 14),
	NEXT_ON("next_on", 24, 14),
	PREVIOUS("back", 24, 14),
	PREVIOUS_ON("back_on", 24, 14),
	PETAL_0("petal_0", 8, 8),
	PETAL_1("petal_1", 8, 8),
	PETAL_2("petal_2", 8, 8),
	PETAL_3("petal_3", 8, 8);

	private static final LetterArt[] PETALS = {PETAL_0, PETAL_1, PETAL_2, PETAL_3};
	private static final int CAPTION = 0xFF8A6B4C;
	private static final int ICON = 16;

	final int width;
	final int height;
	private final Identifier texture;

	LetterArt(final String name, final int width, final int height) {
		this.texture = Mistinn.id("textures/gui/letter/" + name + ".png");
		this.width = width;
		this.height = height;
	}

	void at(final GuiGraphicsExtractor g, final int x, final int y) {
		this.at(g, x, y, 1.0F);
	}

	void at(final GuiGraphicsExtractor g, final int x, final int y, final float alpha) {
		g.blit(RenderPipelines.GUI_TEXTURED, this.texture, x, y, 0.0F, 0.0F, this.width, this.height, this.width, this.height, Math.round(alpha * 255.0F) << 24 | 0xFFFFFF);
	}

	/** One of the four turns of a petal. */
	static LetterArt petal(final int turn) {
		return PETALS[Math.floorMod(turn, PETALS.length)];
	}

	/** A picture as it once was, kept with the letter. */
	static Identifier then(final String name) {
		return Mistinn.id("textures/gui/letter/then/" + name + ".png");
	}

	/** A picture as it is in the game. */
	static Identifier now(final String name) {
		return Mistinn.id("textures/item/" + name + ".png");
	}

	/** A stamp of this frame with a picture in it, and a few words under it. */
	void stamp(final GuiGraphicsExtractor g, final Font font, final Identifier picture, final int x, final int y, final String caption) {
		this.at(g, x, y);
		icon(g, picture, x + 9, y + 9);
		if (!caption.isEmpty()) {
			Component words = Component.translatable("letter.mistinn.cap_" + caption);
			g.text(font, words, x + (this.width - font.width(words)) / 2, y + this.height + 1, CAPTION, false);
		}
	}

	private static void icon(final GuiGraphicsExtractor g, final Identifier picture, final int x, final int y) {
		g.blit(RenderPipelines.GUI_TEXTURED, picture, x, y, 0.0F, 0.0F, ICON, ICON, ICON, ICON);
	}
}
