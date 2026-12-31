package life.shizune.mistinn.client.hunt;

import life.shizune.mistinn.Mistinn;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/**
 * A letter that asks for a hunt and is signed by nobody: two pages of three passages each, what is to be hunted at the foot of
 * both, and a drawing down the side where a signature should be. What is written in it is kept under the letter's own name.
 */
public abstract class LetterScreen extends Screen {
	/** What every one of these letters has in the same words. */
	private static final String SHARED = "gui.mistinn.thorncrown.";
	private static final int WIDTH = 310;
	private static final int HEIGHT = 216;
	private static final int ART = 96;
	private static final int COLUMN = 108;
	private static final int WIDE = 190;
	/** Where the passages end, and what is to be hunted begins. */
	private static final int FOOT = 145;
	private static final int LINE = 10;
	private static final int GAP = 4;

	/** The colours of one: the edge of its paper, the paper, its ink, what is written in red or whatever it has for that, and its rules. */
	protected record Paper(int edge, int sheet, int ink, int accent, int rule) {
	}

	private final String key;
	private final Paper paper;
	private final @Nullable Screen before;
	private boolean last;
	private int left;
	private int top;

	/** {@code key} is what its words are kept under, as in {@code gui.mistinn.<key>.line1}, and {@code before} the page it was opened from. */
	protected LetterScreen(final String key, final Paper paper, final @Nullable Screen before) {
		super(Component.translatable("gui.mistinn." + key + ".title").withStyle(ChatFormatting.ITALIC));
		this.key = key;
		this.paper = paper;
		this.before = before;
	}

	/** The name of the drawing down its side. */
	protected abstract String art();

	/** Its title in the reader's own words, under the title as it was written; null where there is no need of that. */
	protected @Nullable Component gloss() {
		return null;
	}

	/** Whether there is anybody to say yes to. */
	protected boolean open() {
		return true;
	}

	/** Somebody has said yes. */
	protected abstract void accept();

	@Override
	protected void init() {
		this.left = (this.width - WIDTH) / 2;
		this.top = (this.height - HEIGHT) / 2;
		this.addRenderableWidget(Button.builder(Component.translatable("gui.back"), b -> {
			if (this.last) {
				this.last = false;
				this.rebuildWidgets();
			} else {
				this.onClose();
			}
		})
			.bounds(this.left + COLUMN, this.top + 185, 72, 20).build());
		Button on = Button.builder(Component.translatable(SHARED + (this.last ? "accept" : "next")), b -> {
			if (!this.last) {
				this.turn();
				return;
			}
			this.accept();
			this.minecraft.gui.setScreen(null);
		}).bounds(this.left + 184, this.top + 185, 114, 20).build();
		on.active = !this.last || this.open();
		this.addRenderableWidget(on);
	}

	public void turn() {
		this.last = true;
		this.rebuildWidgets();
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(this.before);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float partial) {
		int x = this.left + COLUMN;
		int y = this.top;
		g.fill(this.left - 2, y - 2, this.left + WIDTH + 2, y + HEIGHT + 2, this.paper.edge);
		g.fill(this.left, y, this.left + WIDTH, y + HEIGHT, this.paper.sheet);
		g.blit(RenderPipelines.GUI_TEXTURED, Mistinn.id("textures/gui/" + this.art() + ".png"), this.left, y, 0.0F, 0.0F, ART, HEIGHT, ART, HEIGHT);
		Component gloss = this.gloss();
		g.text(this.font, this.title, x, gloss == null ? y + 12 : y + 5, this.paper.accent, false);
		if (gloss != null) {
			g.text(this.font, gloss, x, y + 16, this.paper.ink, false);
		}
		g.fill(x, y + 26, x + WIDE, y + 27, this.paper.rule);
		g.text(this.font, Component.translatable(SHARED + "sender"), x, y + 34, this.paper.ink, false);
		g.text(this.font, this.last ? "II" : "I", x + 180, y + 34, this.paper.accent, false);
		int next = y + 50;
		for (int i = 1; i <= 3; i++) {
			next = this.lines(g, "line" + (this.last ? i + 3 : i), next, this.paper.ink) + GAP;
		}
		g.fill(x, y + FOOT, x + WIDE, y + FOOT + 1, this.paper.rule);
		g.text(this.font, Component.translatable(SHARED + "slay"), x, y + 150, this.paper.ink, false);
		Component kin = Component.translatable(SHARED + "kin");
		g.text(this.font, kin, x + WIDE - this.font.width(kin), y + 150, this.paper.ink, false);
		this.lines(g, "target", y + 161, this.paper.accent);
		super.extractRenderState(g, mouseX, mouseY, partial);
	}

	private int lines(final GuiGraphicsExtractor g, final String of, final int y, final int colour) {
		int atY = y;
		for (FormattedCharSequence line : this.font.split(Component.translatable("gui.mistinn." + this.key + "." + of), WIDE)) {
			g.text(this.font, line, this.left + COLUMN, atY, colour, false);
			atY += LINE;
		}
		return atY;
	}

	/** Whether three passages in these words have room on a page. */
	public static boolean fits(final Font font, final String... passages) {
		int tall = 50 - GAP;
		for (String each : passages) {
			tall += font.split(Component.literal(each), WIDE).size() * LINE + GAP;
		}
		return tall <= FOOT;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
