package life.shizune.mistinn.client.letter;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import life.shizune.mistinn.client.anim.Motion;
import life.shizune.mistinn.registry.MistinnComponents;
import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.WritableBookContent;

/**
 * The letter, read. It is an envelope first, with the hunter's name on it; a click turns it over and opens it, and the
 * sheet comes up out of it. Its pages are turned with the paper darts under it, the wheel or the arrow keys. The world
 * behind it is a summer's day for as long as it is open, and in a world of one's own it waits.
 */
public final class LetterScreen extends Screen {
	/** What is on the screen: the envelope's face, its turning over, its opening, and the sheet. */
	private enum Stage {
		FACE, TURNS, OPENS, SHEET
	}

	private static final int TURNS_FOR = 420;
	private static final int OPENS_FOR = 1150;
	/** Of that, what the seal's breaking takes. */
	private static final int BREAKS_FOR = 300;
	/** What the darts and the dots between them take under the sheet. */
	private static final int UNDER = 20;
	private static final int PETALS = 16;
	/** More pages than this are counted in figures, not in dots. */
	private static final int DOTS = 24;
	private static final int ADDRESS = 0xFF5B4636;
	private static final int FAINT = 0xFF8A6B4C;
	private static final int HINT = 0xFFFFFDF4;
	private static final int SKY = 0xFF6CC3E6;
	private static final int SUN = 0xFFFFE3AE;
	private static final int DOT = 0x90FFFDF4;
	private static final int DOT_ON = 0xFFF2742B;

	private final List<String> written;
	/** Whether it came to someone who had never fallen. */
	private final boolean unfallen;
	private List<LetterPage> pages = List.of();
	private Stage stage = Stage.FACE;
	private long since = Util.getMillis();
	private final long opened = Util.getMillis();
	private int page;

	public LetterScreen(final ItemStack letter) {
		super(letter.getHoverName());
		WritableBookContent content = letter.getOrDefault(DataComponents.WRITABLE_BOOK_CONTENT, WritableBookContent.EMPTY);
		this.written = content.getPages(false).toList();
		this.unfallen = letter.has(MistinnComponents.UNFALLEN);
	}

	@Override
	protected void init() {
		this.pages = LetterPage.all(this.font, this.written, this.unfallen);
		this.page = Math.min(this.page, this.pages.size() - 1);
	}

	/** How many pages there are, the hunter's own with them. */
	public int pages() {
		return this.pages.size();
	}

	/** Whether every page's words end above the foot of the sheet. */
	public boolean fits() {
		return this.feet().stream().allMatch(foot -> foot <= LetterPage.ROOM);
	}

	/** How far down the sheet each page's words end. */
	public List<Integer> feet() {
		return this.pages.stream().map(LetterPage::foot).toList();
	}

	/** Past the envelope, straight to a page with its ink dry. */
	public void show(final int which) {
		this.stage = Stage.SHEET;
		this.page = Mth.clamp(which, 0, this.pages.size() - 1);
		this.since = Util.getMillis() - this.pages.get(this.page).dry();
	}

	/** On with it: the envelope is turned and opened; a page still being written is finished, one that is done is turned. */
	public void advance() {
		if (this.stage == Stage.FACE) {
			this.enter(Stage.TURNS);
			// played here: a world that waits while this is open would hold back a sound of its own
			this.sound(MistinnSounds.LETTER_OPEN, 1.0F, 0.7F);
		} else if (this.stage == Stage.SHEET) {
			long dry = this.pages.get(this.page).dry();
			if (Util.getMillis() - this.since < dry) {
				this.since = Util.getMillis() - dry;
			} else {
				this.turn(1);
			}
		}
	}

	private void enter(final Stage next) {
		this.stage = next;
		this.since = Util.getMillis();
	}

	private void turn(final int by) {
		int to = Mth.clamp(this.page + by, 0, this.pages.size() - 1);
		if (this.stage == Stage.SHEET && to != this.page) {
			this.page = to;
			this.since = Util.getMillis();
			this.sound(SoundEvents.BOOK_PAGE_TURN, 1.0F + 0.05F * by, 0.5F);
		}
	}

	private void sound(final SoundEvent sound, final float pitch, final float volume) {
		this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
	}

	private int left() {
		return (this.width - LetterArt.SHEET.width) / 2;
	}

	private int top() {
		return Math.max(2, (this.height - LetterArt.SHEET.height - UNDER) / 2);
	}

	/** Whether the mouse is on the dart that turns forward, or back. */
	private boolean onDart(final double mouseX, final double mouseY, final boolean forward) {
		int x = forward ? this.left() + LetterArt.SHEET.width - LetterArt.NEXT.width - 8 : this.left() + 8;
		int y = this.top() + LetterArt.SHEET.height + 2;
		return mouseX >= x - 4 && mouseX < x + LetterArt.NEXT.width + 4 && mouseY >= y - 2 && mouseY < y + LetterArt.NEXT.height + 4;
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		if (this.stage == Stage.SHEET && this.onDart(event.x(), event.y(), false)) {
			this.turn(-1);
		} else if (this.stage == Stage.SHEET && this.onDart(event.x(), event.y(), true)) {
			this.turn(1);
		} else {
			this.advance();
		}
		return true;
	}

	@Override
	public boolean mouseScrolled(final double mouseX, final double mouseY, final double scrollX, final double scrollY) {
		this.turn(scrollY > 0.0 ? -1 : 1);
		return true;
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		int key = event.key();
		if (key == InputConstants.KEY_RIGHT || key == InputConstants.KEY_PAGEDOWN) {
			this.turn(1);
			return true;
		}
		if (key == InputConstants.KEY_LEFT || key == InputConstants.KEY_PAGEUP) {
			this.turn(-1);
			return true;
		}
		if (key == InputConstants.KEY_SPACE || key == InputConstants.KEY_RETURN) {
			this.advance();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		g.fillGradient(0, 0, this.width, this.height, SKY, SUN);
		this.petals(g, 0);
		if (this.stage == Stage.SHEET) {
			// none of them over the words
			this.petals(g, 1);
		}
	}

	/** Petals going by on the wind: half of them behind the envelope, half of them before it. */
	private void petals(final GuiGraphicsExtractor g, final int layer) {
		float time = (Util.getMillis() - this.opened) / 1000.0F;
		for (int i = layer; i < PETALS; i += 2) {
			float speed = 9.0F + i * 37 % 11;
			float x = (i * 97 % 101 / 101.0F * (this.width + 40) + time * speed * 1.7F) % (this.width + 40) - 20.0F;
			float y = (i * 53 % 89 / 89.0F * (this.height + 30) + time * speed + 9.0F * Mth.sin(time * 0.9F + i)) % (this.height + 30) - 15.0F;
			LetterArt.petal((int) (time * 2.2F + i)).at(g, Math.round(x), Math.round(y), layer == 0 ? 0.55F : 0.9F);
		}
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(g, mouseX, mouseY, a);
		long time = Util.getMillis() - this.since;
		if (this.stage == Stage.TURNS && time >= TURNS_FOR) {
			this.enter(Stage.OPENS);
			time = 0;
		} else if (this.stage == Stage.OPENS && time >= OPENS_FOR) {
			this.enter(Stage.SHEET);
			time = 0;
		}
		switch (this.stage) {
			case FACE -> {
				this.envelope(g, 0.0F, true, 1.0F);
				Component hint = Component.translatable("letter.mistinn.hint");
				g.text(this.font, hint, (this.width - this.font.width(hint)) / 2, (this.height + LetterArt.ENVELOPE.height) / 2 + 10, HINT, true);
			}
			case TURNS -> {
				float turned = time / (float) TURNS_FOR;
				this.envelope(g, 0.0F, turned < 0.5F, Math.abs(1.0F - 2.0F * turned));
			}
			case OPENS -> this.opens(g, time);
			case SHEET -> this.sheet(g, mouseX, mouseY, time);
		}
		if (this.stage != Stage.SHEET) {
			this.petals(g, 1);
		}
	}

	/** The sheet comes up from behind the envelope as that goes down and away. */
	private void opens(final GuiGraphicsExtractor g, final long time) {
		float out = Motion.outCubic(Mth.clamp((time - BREAKS_FOR) / (float) (OPENS_FOR - BREAKS_FOR), 0.0F, 1.0F));
		if (out > 0.0F) {
			LetterArt.SHEET.at(g, this.left(), this.top() + Math.round((1.0F - out) * 60.0F), out);
		}
		this.envelope(g, out * this.height, false, 1.0F);
	}

	/** The envelope, {@code down} from the middle of the screen, on its face or its back, and turned edge on as {@code wide} goes to none. */
	private void envelope(final GuiGraphicsExtractor g, final float down, final boolean face, final float wide) {
		LetterArt art = face ? LetterArt.ENVELOPE : LetterArt.BACK;
		int y = (this.height - art.height) / 2;
		float bob = this.stage == Stage.FACE ? 2.0F * Mth.sin((Util.getMillis() - this.opened) / 900.0F) : 0.0F;
		g.pose().pushMatrix();
		g.pose().translate(this.width / 2.0F, y + down + Math.round(bob));
		g.pose().scale(Math.max(0.02F, wide), 1.0F);
		g.pose().translate(-art.width / 2.0F, 0.0F);
		art.at(g, 0, 0);
		if (face) {
			LetterArt.STAMP.stamp(g, this.font, LetterArt.then("salt"), 180, 14, "");
			LetterArt.POSTMARK.at(g, 140, 18);
			g.text(this.font, Component.translatable("letter.mistinn.to1"), 30, 64, ADDRESS, false);
			g.text(this.font, Component.translatable("letter.mistinn.to2"), 30, 82, ADDRESS, false);
			g.text(this.font, Component.translatable("letter.mistinn.to3"), 30, 100, FAINT, false);
		} else {
			LetterArt.SEAL.at(g, 103, 70);
		}
		g.pose().popMatrix();
	}

	private void sheet(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final long time) {
		int x = this.left();
		int y = this.top();
		LetterArt.SHEET.at(g, x, y);
		this.pages.get(this.page).draw(g, this.font, x, y, time);
		int under = y + LetterArt.SHEET.height + 2;
		if (this.page > 0) {
			(this.onDart(mouseX, mouseY, false) ? LetterArt.PREVIOUS_ON : LetterArt.PREVIOUS).at(g, x + 8, under);
		}
		if (this.page < this.pages.size() - 1) {
			(this.onDart(mouseX, mouseY, true) ? LetterArt.NEXT_ON : LetterArt.NEXT).at(g, x + LetterArt.SHEET.width - LetterArt.NEXT.width - 8, under);
		}
		if (this.pages.size() > DOTS) {
			String count = this.page + 1 + " / " + this.pages.size();
			g.text(this.font, count, x + (LetterArt.SHEET.width - this.font.width(count)) / 2, under + 4, HINT, true);
			return;
		}
		int step = 8;
		int dots = x + (LetterArt.SHEET.width - this.pages.size() * step) / 2;
		for (int i = 0; i < this.pages.size(); i++) {
			g.fill(dots + i * step, under + 6, dots + i * step + 3, under + 9, i == this.page ? DOT_ON : DOT);
		}
	}
}
