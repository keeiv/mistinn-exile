package life.shizune.mistinn.client.board;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Locale;
import life.shizune.mistinn.board.BoardSlot;
import life.shizune.mistinn.board.BoardTable;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * A hunter's own box at the board, drawn the board's way: the salt in it, the four things it buys (each five times
 * over, dearer each time, and only while standing in one's own court), and the way to get up from the game. The
 * board goes on behind it, and what is drawn over the board stays.
 */
public class BoardBoxScreen extends Screen {
	private static final int WIDE = 230;
	private static final int ROW = 24;
	private boolean sure;

	public BoardBoxScreen() {
		super(Component.translatable("board.mistinn.box"));
	}

	private BoardTable.Score score() {
		return BoardHud.score(this.minecraft);
	}

	private int left() {
		return (this.width - WIDE) / 2;
	}

	private int top() {
		return Math.max(20, this.height / 2 - 92);
	}

	/** Which row a pointer is over: 0 to 3 the four things, 4 getting up, or -1. */
	private int rowAt(final double x, final double y) {
		if (x < this.left() + 6 || x >= this.left() + WIDE - 6) {
			return -1;
		}
		for (int row = 0; row < 5; row++) {
			int at = this.top() + 30 + row * (ROW + 2) + (row == 4 ? 8 : 0);
			if (y >= at && y < at + (row == 4 ? 16 : ROW)) {
				return row;
			}
		}
		return -1;
	}

	/** Buys as a click would. */
	public void buy(final BoardSlot.Buy what) {
		ClientPlayNetworking.send(new BoardTable.BoxPayload(what.ordinal()));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		// the board goes on behind the box
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubled) {
		int row = this.rowAt(event.x(), event.y());
		if (row >= 0 && row < 4) {
			this.buy(BoardSlot.Buy.values()[row]);
		} else if (row == 4) {
			if (this.sure) {
				ClientPlayNetworking.send(new BoardTable.BoxPayload(BoardTable.BoxPayload.RISE));
				this.onClose();
			} else {
				this.sure = true;
			}
		} else if (event.x() < this.left() || event.x() >= this.left() + WIDE || event.y() < this.top() || event.y() >= this.top() + 176) {
			this.onClose();
		}
		return true;
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (event.key() == InputConstants.KEY_P) {
			this.onClose();
			return true;
		}
		if (event.key() >= InputConstants.KEY_1 && event.key() <= InputConstants.KEY_4) {
			this.buy(BoardSlot.Buy.values()[event.key() - InputConstants.KEY_1]);
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		if (BoardView.active()) {
			BoardHud.draw(g, this.minecraft, -100, -100, this.minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false));
		}
		BoardTable.Score score = this.score();
		int x = this.left();
		int y = this.top();
		g.fill(x - 1, y - 1, x + WIDE + 1, y + 177, BoardHud.EDGE);
		g.fill(x, y, x + WIDE, y + 176, 0xF4090B10);
		g.text(this.font, Component.translatable("board.mistinn.box.title", Component.translatable("board.mistinn.kind." + BoardSlot.Kind.byIndex(score.get(BoardTable.Score.KIND)).id),
			score.get(BoardTable.Score.GROWN)), x + 8, y + 6, BoardHud.TEXT);
		Component salt = Component.translatable("board.mistinn.salt", score.get(BoardTable.Score.SALT));
		g.text(this.font, salt, x + WIDE - 8 - this.font.width(salt), y + 6, 0xFFE9D9A0);
		g.text(this.font, Component.translatable("board.mistinn.box.hint"), x + 8, y + 18, BoardHud.DIM);
		int over = this.rowAt(mouseX, mouseY);
		for (BoardSlot.Buy buy : BoardSlot.Buy.values()) {
			int row = buy.ordinal();
			int at = y + 30 + row * (ROW + 2);
			int have = score.get(BoardTable.Score.BOUGHT + row);
			boolean full = have >= BoardSlot.Buy.TIERS;
			boolean can = !full && score.get(BoardTable.Score.SALT) >= BoardSlot.Buy.cost(have);
			String key = "board.mistinn.buy." + buy.name().toLowerCase(Locale.ROOT);
			g.fill(x + 6, at, x + WIDE - 6, at + ROW, row == over && can ? 0xFF2A313C : 0xFF161A20);
			g.fill(x + 6, at, x + 8, at + ROW, can ? 0xFFE9D9A0 : BoardHud.EDGE);
			g.text(this.font, String.valueOf(row + 1), x + 13, at + 8, BoardHud.DIM);
			g.text(this.font, Component.translatable(key), x + 26, at + 3, can ? BoardHud.TEXT : BoardHud.DIM);
			g.text(this.font, Component.translatable(key + ".tip"), x + 26, at + 13, BoardHud.DIM);
			for (int tier = 0; tier < BoardSlot.Buy.TIERS; tier++) {
				g.fill(x + WIDE - 92 + tier * 8, at + 4, x + WIDE - 86 + tier * 8, at + 9, tier < have ? 0xFFE9D9A0 : 0xFF2A2E36);
			}
			Component cost = full ? Component.translatable("board.mistinn.buy.top") : Component.translatable("board.mistinn.salt", BoardSlot.Buy.cost(have));
			g.text(this.font, cost, x + WIDE - 12 - this.font.width(cost), at + 13, can ? 0xFFE9D9A0 : BoardHud.DIM);
		}
		int at = y + 30 + 4 * (ROW + 2) + 8;
		g.fill(x + 6, at, x + WIDE - 6, at + 16, over == 4 ? 0xFF3A2222 : 0xFF161A20);
		g.centeredText(this.font, Component.translatable(this.sure ? "board.mistinn.rise.sure" : "board.mistinn.rise"), x + WIDE / 2, at + 4, this.sure ? 0xFFD9534A : BoardHud.DIM);
	}
}
