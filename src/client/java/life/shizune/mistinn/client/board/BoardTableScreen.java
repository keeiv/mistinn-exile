package life.shizune.mistinn.client.board;

import life.shizune.mistinn.board.Board;
import life.shizune.mistinn.board.BoardService;
import life.shizune.mistinn.board.BoardSlot;
import life.shizune.mistinn.board.BoardTable;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Setting the board. First the kind of piece to play, six in a row; under it how the game is to be played: alone
 * against the board, with everyone else in the world on one side of it, or across from them. A hunter already sat
 * to a game being opened sees who they sit with instead, and may still change their piece or, in a game played
 * across, their side.
 */
public class BoardTableScreen extends Screen {
	private static final int TEXT = 0xFFE4DED0;
	private static final int DIM = 0xFF8E887C;
	/** The kind picked last, kept for the next game. */
	private static BoardSlot.Kind picked = BoardSlot.Kind.BLADE;

	public BoardTableScreen() {
		super(Component.translatable("board.mistinn.table"));
	}

	private BoardService.View view() {
		return this.minecraft == null || this.minecraft.player == null ? BoardService.View.NONE
			: this.minecraft.player.getAttachedOrElse(BoardService.VIEW, BoardService.View.NONE);
	}

	@Override
	protected void init() {
		int mid = this.width / 2;
		int top = this.height / 2 - 70;
		BoardSlot.Kind[] kinds = BoardSlot.Kind.values();
		int each = Math.min(62, (this.width - 24) / kinds.length);
		for (int i = 0; i < kinds.length; i++) {
			BoardSlot.Kind kind = kinds[i];
			Button button = Button.builder(Component.translatable("board.mistinn.kind." + kind.id), b -> this.pick(kind))
				.bounds(mid - each * kinds.length / 2 + i * each + 1, top + 16, each - 2, 20).build();
			button.active = kind != picked;
			this.addRenderableWidget(button);
		}
		boolean seated = this.view().stage() == BoardService.SEATING;
		int others = this.minecraft == null || this.minecraft.getConnection() == null ? 0 : this.minecraft.getConnection().getOnlinePlayers().size() - 1;
		int y = top + 84;
		if (seated) {
			if (this.view().mode() == Board.Mode.ACROSS.ordinal()) {
				this.addRenderableWidget(Button.builder(Component.translatable("board.mistinn.cross"), b -> {
					ClientPlayNetworking.send(new BoardTable.BoxPayload(BoardTable.BoxPayload.CROSS));
				}).bounds(mid - 154, y, 150, 20).build());
			}
			this.addRenderableWidget(Button.builder(Component.translatable("board.mistinn.rise"), b -> {
				ClientPlayNetworking.send(new BoardTable.BoxPayload(BoardTable.BoxPayload.RISE));
				this.onClose();
			}).bounds(mid + 4, y, 150, 20).build());
			return;
		}
		Board.Mode[] modes = Board.Mode.values();
		for (int i = 0; i < modes.length; i++) {
			Board.Mode mode = modes[i];
			Button button = Button.builder(Component.translatable("board.mistinn.mode." + mode.name().toLowerCase(java.util.Locale.ROOT)), b -> this.sit(mode.ordinal()))
				.bounds(mid - 156 + i * 106, y, 100, 20).build();
			// the other two want someone else in the world to play with
			button.active = mode == Board.Mode.ALONE || others > 0;
			this.addRenderableWidget(button);
		}
		this.addRenderableWidget(Button.builder(Component.translatable("board.mistinn.join"), b -> this.sit(-1)).bounds(mid - 75, y + 26, 150, 20).build()).active = others > 0;
	}

	private void pick(final BoardSlot.Kind kind) {
		picked = kind;
		if (this.view().stage() == BoardService.SEATING) {
			// already sat: the piece is changed where they sit
			ClientPlayNetworking.send(new BoardTable.SitPayload(-1, kind.ordinal()));
		}
		this.rebuildWidgets();
	}

	/** Sits down as a click would: {@code mode} as the buttons have it, -1 to join the game being opened. */
	public void sit(final int mode) {
		ClientPlayNetworking.send(new BoardTable.SitPayload(mode, picked.ordinal()));
		this.onClose();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(g, mouseX, mouseY, a);
		int mid = this.width / 2;
		int top = this.height / 2 - 70;
		g.centeredText(this.font, this.getTitle(), mid, top - 14, TEXT);
		g.centeredText(this.font, Component.translatable("board.mistinn.kind"), mid, top + 2, DIM);
		int y = top + 42;
		for (net.minecraft.util.FormattedCharSequence line : this.font.split(Component.translatable("board.mistinn.kind." + picked.id + ".desc"), Math.min(320, this.width - 24))) {
			g.centeredText(this.font, line, mid, y, TEXT);
			y += 10;
		}
		BoardService.View view = this.view();
		if (view.stage() == BoardService.SEATING && this.minecraft != null && this.minecraft.level != null) {
			long left = Math.max(0L, (view.turns() - this.minecraft.level.getGameTime() + 19L) / 20L);
			g.centeredText(this.font, Component.translatable("board.mistinn.seated", Board.Side.byIndex(view.side()).title(), left), mid, top + 72, TEXT);
		} else {
			g.centeredText(this.font, Component.translatable("board.mistinn.mode"), mid, top + 72, DIM);
		}
	}
}
