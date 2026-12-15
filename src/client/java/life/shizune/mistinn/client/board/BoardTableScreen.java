package life.shizune.mistinn.client.board;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import life.shizune.mistinn.board.Board;
import life.shizune.mistinn.board.BoardService;
import life.shizune.mistinn.board.BoardSkill;
import life.shizune.mistinn.board.BoardSlot;
import life.shizune.mistinn.board.BoardTable;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;

/**
 * Setting the board, drawn the board's way. Six pieces in a row to take one of, what the one taken does and the three
 * things it learns as it grows; under them how the game is to be played (alone against the board, with everyone else
 * in the world on one side of it, or across from them), each saying what it means, and a way to sit down to a game
 * somebody else has just set out. A hunter already sat to a game being opened sees where they sit and how long until
 * it begins instead, and may still change their piece, cross over in a game played across, or get up again.
 */
public class BoardTableScreen extends Screen {
	private static final int KINDS = BoardSlot.Kind.values().length;
	private static final int SALT = 0xFFE9D9A0;
	private static final int CELL = 0xFF161A20;
	private static final int LIT = 0xFF2A313C;
	/** How tall each part of the table is, top to bottom. */
	private static final int TILE = 34;
	private static final int CHIP = 22;
	private static final int CARD = 34;
	private static final int BAR = 16;
	private static final int SEATED_BAR = 18;
	/** What the pointer can be over besides the pieces and the ways of playing (0 to 2). */
	public static final int JOIN = 3;
	public static final int CROSS = 4;
	public static final int RISE = 5;
	/** The kind picked last, kept for the next game. */
	private static BoardSlot.Kind picked = BoardSlot.Kind.BLADE;

	public BoardTableScreen() {
		super(Component.translatable("board.mistinn.table"));
	}

	private BoardService.View view() {
		return this.minecraft == null || this.minecraft.player == null ? BoardService.View.NONE
			: this.minecraft.player.getAttachedOrElse(BoardService.VIEW, BoardService.View.NONE);
	}

	/** Whether this hunter already sits at a game being opened. */
	private boolean seated() {
		return this.view().stage() == BoardService.SEATING;
	}

	/** The side whose colour the table wears: where the hunter sits, or where a game they open puts them. */
	private Board.Side side() {
		return this.seated() ? Board.Side.byIndex(this.view().side()) : Board.Side.LAMP;
	}

	/** How many other hunters are in the world to play with. */
	private int others() {
		return this.minecraft == null || this.minecraft.getConnection() == null ? 0 : Math.max(0, this.minecraft.getConnection().getOnlinePlayers().size() - 1);
	}

	private int wide() {
		return Math.min(404, this.width - 12);
	}

	private int left() {
		return (this.width - this.wide()) / 2;
	}

	private int high() {
		return this.seated() ? 178 : 214;
	}

	private int top() {
		return Math.max(4, (this.height - this.high()) / 2);
	}

	private int tilesY() {
		return this.top() + 31;
	}

	private int tileW() {
		return (this.wide() - 12 - (KINDS - 1) * 4) / KINDS;
	}

	private int tileX(final int i) {
		return this.left() + 6 + i * (this.tileW() + 4);
	}

	private int descY() {
		return this.tilesY() + TILE + 5;
	}

	private int chipsY() {
		return this.descY() + 32;
	}

	/** The width of a third of the table: a skill, or a way of playing. */
	private int thirdW() {
		return (this.wide() - 12 - 2 * 4) / 3;
	}

	private int thirdX(final int i) {
		return this.left() + 6 + i * (this.thirdW() + 4);
	}

	private int lowerY() {
		return this.chipsY() + CHIP + 6;
	}

	private int cardsY() {
		return this.lowerY() + 11;
	}

	private int joinY() {
		return this.cardsY() + CARD + 4;
	}

	/** The bars a seated hunter has, left to right: crossing over (only in a game played across) and getting up. */
	private int[] seatedBars() {
		return this.view().mode() == Board.Mode.ACROSS.ordinal() ? new int[] {CROSS, RISE} : new int[] {RISE};
	}

	private int seatedBarW(final int count) {
		return (this.wide() - 12 - (count - 1) * 4) / count;
	}

	/** Which of the six pieces the pointer is over, or -1. */
	private int tileAt(final double x, final double y) {
		if (y < this.tilesY() || y >= this.tilesY() + TILE) {
			return -1;
		}
		for (int i = 0; i < KINDS; i++) {
			if (x >= this.tileX(i) && x < this.tileX(i) + this.tileW()) {
				return i;
			}
		}
		return -1;
	}

	/** Which of the picked piece's three skills the pointer is over, or -1. */
	private int chipAt(final double x, final double y) {
		return this.thirdAt(x, y, this.chipsY(), CHIP);
	}

	private int thirdAt(final double x, final double y, final int top, final int tall) {
		if (y < top || y >= top + tall) {
			return -1;
		}
		for (int i = 0; i < 3; i++) {
			if (x >= this.thirdX(i) && x < this.thirdX(i) + this.thirdW()) {
				return i;
			}
		}
		return -1;
	}

	/**
	 * What below the pieces the pointer is over: a way of playing (0 to 2), sitting down to another's game, crossing
	 * over or getting up; or -1.
	 */
	private int choiceAt(final double x, final double y) {
		if (this.seated()) {
			int[] bars = this.seatedBars();
			int each = this.seatedBarW(bars.length);
			if (y < this.cardsY() || y >= this.cardsY() + SEATED_BAR) {
				return -1;
			}
			for (int i = 0; i < bars.length; i++) {
				int at = this.left() + 6 + i * (each + 4);
				if (x >= at && x < at + each) {
					return bars[i];
				}
			}
			return -1;
		}
		int mode = this.thirdAt(x, y, this.cardsY(), CARD);
		if (mode >= 0) {
			return mode;
		}
		boolean onJoin = y >= this.joinY() && y < this.joinY() + BAR && x >= this.left() + 6 && x < this.left() + this.wide() - 6;
		return onJoin && this.others() > 0 ? JOIN : -1;
	}

	private boolean open(final int mode) {
		return mode == Board.Mode.ALONE.ordinal() || this.others() > 0;
	}

	private void pick(final BoardSlot.Kind kind) {
		if (kind == picked) {
			return;
		}
		picked = kind;
		this.click(1.3F);
		if (this.seated()) {
			// already sat: the piece is changed where they sit
			ClientPlayNetworking.send(new BoardTable.SitPayload(-1, kind.ordinal()));
		}
	}

	private void click(final float pitch) {
		if (this.minecraft != null) {
			this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.CALCITE_HIT, pitch, 0.6F));
		}
	}

	/** The kind of piece the table has taken. */
	public static BoardSlot.Kind taken() {
		return picked;
	}

	/** Where the middle of a piece's tile is on the screen, for a pointer sent there. */
	public double[] tileCentre(final int i) {
		return new double[] {this.tileX(i) + this.tileW() / 2.0, this.tilesY() + TILE / 2.0};
	}

	/** Where the middle of a choice below the pieces is: a way of playing (0 to 2), {@link #JOIN}, {@link #CROSS} or {@link #RISE}. */
	public double[] choiceCentre(final int which) {
		if (this.seated()) {
			int[] bars = this.seatedBars();
			int each = this.seatedBarW(bars.length);
			for (int i = 0; i < bars.length; i++) {
				if (bars[i] == which) {
					return new double[] {this.left() + 6 + i * (each + 4) + each / 2.0, this.cardsY() + SEATED_BAR / 2.0};
				}
			}
			return new double[] {-1.0, -1.0};
		}
		if (which == JOIN) {
			return new double[] {this.left() + this.wide() / 2.0, this.joinY() + BAR / 2.0};
		}
		return new double[] {this.thirdX(which) + this.thirdW() / 2.0, this.cardsY() + CARD / 2.0};
	}

	/** Sits down as a click would: {@code mode} as the ways of playing are numbered, -1 to join the game being opened. */
	public void sit(final int mode) {
		ClientPlayNetworking.send(new BoardTable.SitPayload(mode, picked.ordinal()));
		this.onClose();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubled) {
		if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
			return super.mouseClicked(event, doubled);
		}
		int tile = this.tileAt(event.x(), event.y());
		if (tile >= 0) {
			this.pick(BoardSlot.Kind.values()[tile]);
			return true;
		}
		int choice = this.choiceAt(event.x(), event.y());
		if (choice == CROSS) {
			this.click(0.9F);
			ClientPlayNetworking.send(new BoardTable.BoxPayload(BoardTable.BoxPayload.CROSS));
		} else if (choice == RISE) {
			this.click(0.7F);
			ClientPlayNetworking.send(new BoardTable.BoxPayload(BoardTable.BoxPayload.RISE));
			this.onClose();
		} else if (choice == JOIN) {
			this.sit(-1);
		} else if (choice >= 0 && this.open(choice)) {
			this.sit(choice);
		} else {
			return super.mouseClicked(event, doubled);
		}
		return true;
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (event.key() >= InputConstants.KEY_1 && event.key() < InputConstants.KEY_1 + KINDS) {
			this.pick(BoardSlot.Kind.values()[event.key() - InputConstants.KEY_1]);
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		// the world dimmed behind the table, never the game's own menu backdrop
		g.fillGradient(0, 0, this.width, this.height, 0xC8050608, 0xE6050608);
		this.minecraft.gui.hud.extractDeferredSubtitles();
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		int x = this.left();
		int y = this.top();
		int wide = this.wide();
		Board.Side side = this.side();
		int colour = 0xFF000000 | side.colour;
		g.fill(x - 1, y - 1, x + wide + 1, y + this.high() + 1, BoardHud.EDGE);
		g.fill(x, y, x + wide, y + this.high(), 0xF4090B10);
		g.fill(x, y, x + wide, y + 2, colour);
		g.text(this.font, this.getTitle(), x + 8, y + 7, BoardHud.TEXT);
		Component aside = this.seated() ? side.title() : this.others() > 0 ? Component.translatable("board.mistinn.others", this.others()) : null;
		if (aside != null) {
			g.text(this.font, aside, x + wide - 8 - this.font.width(aside), y + 7, BoardHud.DIM);
		}
		g.text(this.font, Component.translatable("board.mistinn.kind"), x + 8, y + 20, BoardHud.DIM);
		this.tiles(g, side, mouseX, mouseY);
		List<FormattedCharSequence> lines = this.capped(Component.translatable("board.mistinn.kind." + picked.id + ".desc"), wide - 16, 3);
		for (int i = 0; i < lines.size(); i++) {
			g.text(this.font, lines.get(i), x + 8, this.descY() + i * 10, BoardHud.TEXT);
		}
		int tipped = this.chipAt(mouseX, mouseY);
		for (int i = 0; i < 3; i++) {
			BoardSkill.Skill skill = BoardSkill.of(picked, i);
			int at = this.thirdX(i);
			int each = this.thirdW();
			g.fill(at, this.chipsY(), at + each, this.chipsY() + CHIP, i == tipped ? LIT : CELL);
			g.fill(at, this.chipsY(), at + 2, this.chipsY() + CHIP, colour);
			this.fitted(g, Component.translatable("board.mistinn.skill." + picked.id + "." + skill.id()), at + 6, this.chipsY() + 3, each - 9, BoardHud.TEXT);
			g.text(this.font, Component.translatable("board.mistinn.skill.from", skill.from()), at + 6, this.chipsY() + 12, BoardHud.DIM);
		}
		int over = this.choiceAt(mouseX, mouseY);
		if (this.seated()) {
			this.seatedPart(g, over);
		} else {
			this.modes(g, over);
		}
		g.centeredText(this.font, Component.translatable("board.mistinn.table.keys"), x + wide / 2, y + this.high() - 12, 0xFF6E685E);
		if (tipped >= 0) {
			BoardSkill.Skill skill = BoardSkill.of(picked, tipped);
			String key = "board.mistinn.skill." + picked.id + "." + skill.id();
			int at = Math.min(this.thirdX(tipped), this.width - 248);
			BoardHud.tip(g, this.font, Math.max(4, at), this.chipsY() - 3, Component.translatable(key), Component.translatable(key + ".tip"),
				Component.translatable("board.mistinn.skill.rest", skill.rest() / 20, skill.from()));
		}
	}

	/** The six pieces, the one taken lit in its side's colour. */
	private void tiles(final GuiGraphicsExtractor g, final Board.Side side, final int mouseX, final int mouseY) {
		int over = this.tileAt(mouseX, mouseY);
		int colour = 0xFF000000 | side.colour;
		int each = this.tileW();
		int top = this.tilesY();
		int longest = 1;
		for (BoardSlot.Kind kind : BoardSlot.Kind.values()) {
			longest = Math.max(longest, this.font.width(Component.translatable("board.mistinn.kind." + kind.id)));
		}
		// one size for all six, in whole and half steps so the letters stay sharp where they can
		float fits = (each - 8.0F) / longest;
		float large = fits >= 2.0F ? 2.0F : fits >= 1.5F ? 1.5F : Math.min(1.0F, fits);
		// names long enough to reach the number in the corner sit lower, under it
		float middle = longest * large > each - 22 ? top + 21.5F : top + TILE / 2.0F;
		for (int i = 0; i < KINDS; i++) {
			BoardSlot.Kind kind = BoardSlot.Kind.values()[i];
			boolean mine = kind == picked;
			int at = this.tileX(i);
			g.fill(at, top, at + each, top + TILE, mine ? colour : i == over ? 0xFF6A6458 : BoardHud.EDGE);
			g.fill(at + 1, top + 1, at + each - 1, top + TILE - 1, mine ? 0xFF000000 | BoardHud.mix(side.colour, 0x14171D, 0.72F) : i == over ? 0xFF22262E : 0xFF14171D);
			Component named = Component.translatable("board.mistinn.kind." + kind.id);
			g.pose().pushMatrix();
			g.pose().translate(at + each / 2.0F, middle - 4.0F * large);
			g.pose().scale(large, large);
			g.centeredText(this.font, named, 0, 0, mine ? colour : BoardHud.TEXT);
			g.pose().popMatrix();
			g.text(this.font, String.valueOf(i + 1), at + 3, top + 3, mine ? colour : 0xFF6E685E, false);
		}
	}

	/** The three ways of playing, each saying what it means, and sitting down to somebody else's game. */
	private void modes(final GuiGraphicsExtractor g, final int over) {
		g.text(this.font, Component.translatable("board.mistinn.mode"), this.left() + 8, this.lowerY(), BoardHud.DIM);
		for (Board.Mode mode : Board.Mode.values()) {
			int i = mode.ordinal();
			boolean can = this.open(i);
			int at = this.thirdX(i);
			int each = this.thirdW();
			int top = this.cardsY();
			g.fill(at, top, at + each, top + CARD, i == over && can ? LIT : CELL);
			g.fill(at, top, at + 2, top + CARD, can ? SALT : BoardHud.EDGE);
			String key = "board.mistinn.mode." + mode.name().toLowerCase(Locale.ROOT);
			g.text(this.font, Component.translatable(key), at + 6, top + 4, can ? BoardHud.TEXT : BoardHud.DIM);
			// the other two want someone else in the world to play with
			List<FormattedCharSequence> says = this.capped(Component.translatable(can ? key + ".desc" : "board.mistinn.mode.lonely"), each - 9, 2);
			for (int line = 0; line < says.size(); line++) {
				g.text(this.font, says.get(line), at + 6, top + 15 + line * 9, BoardHud.DIM);
			}
		}
		if (this.others() > 0) {
			int x = this.left();
			int top = this.joinY();
			g.fill(x + 6, top, x + this.wide() - 6, top + BAR, over == JOIN ? LIT : CELL);
			Component join = Component.translatable("board.mistinn.join").withColor(BoardHud.TEXT)
				.append(Component.literal("  ")).append(Component.translatable("board.mistinn.join.desc").withColor(BoardHud.DIM));
			g.centeredText(this.font, join, x + this.wide() / 2, top + 4, BoardHud.TEXT);
		}
	}

	/** Where a seated hunter sits, how long until the game begins, and crossing over or getting up. */
	private void seatedPart(final GuiGraphicsExtractor g, final int over) {
		BoardService.View view = this.view();
		long left = this.minecraft == null || this.minecraft.level == null ? 0L : Math.max(0L, (view.turns() - this.minecraft.level.getGameTime() + 19L) / 20L);
		g.text(this.font, Component.translatable("board.mistinn.seated", Board.Side.byIndex(view.side()).title(), left), this.left() + 8, this.lowerY(), BoardHud.TEXT);
		int[] bars = this.seatedBars();
		int each = this.seatedBarW(bars.length);
		for (int i = 0; i < bars.length; i++) {
			int at = this.left() + 6 + i * (each + 4);
			int top = this.cardsY();
			boolean rise = bars[i] == RISE;
			g.fill(at, top, at + each, top + SEATED_BAR, over == bars[i] ? rise ? 0xFF3A2222 : LIT : CELL);
			g.centeredText(this.font, Component.translatable(rise ? "board.mistinn.rise" : "board.mistinn.cross"), at + each / 2, top + 5, rise ? BoardHud.DIM : BoardHud.TEXT);
		}
	}

	/** The text wrapped to the width in at most so many lines, the last ending in an ellipsis where any was left out. */
	private List<FormattedCharSequence> capped(final Component text, final int width, final int most) {
		List<FormattedText> parts = this.font.getSplitter().splitLines(text, width, Style.EMPTY);
		List<FormattedCharSequence> lines = new ArrayList<>();
		for (int i = 0; i < Math.min(most, parts.size()); i++) {
			String line = parts.get(i).getString();
			if (i == most - 1 && parts.size() > most) {
				line = this.font.plainSubstrByWidth(line, width - this.font.width("…")).stripTrailing() + "…";
			}
			lines.add(FormattedCharSequence.forward(line, Style.EMPTY));
		}
		return lines;
	}

	/** Writes a line, made smaller where it would not otherwise fit in {@code most}. */
	private void fitted(final GuiGraphicsExtractor g, final Component text, final int x, final int y, final int most, final int colour) {
		int width = this.font.width(text);
		if (width <= most) {
			g.text(this.font, text, x, y, colour);
			return;
		}
		float scale = most / (float) width;
		g.pose().pushMatrix();
		g.pose().translate(x, y + 4.5F * (1.0F - scale));
		g.pose().scale(scale, scale);
		g.text(this.font, text, 0, 0, colour);
		g.pose().popMatrix();
	}
}
