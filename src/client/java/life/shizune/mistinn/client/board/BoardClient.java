package life.shizune.mistinn.client.board;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.board.Board;
import life.shizune.mistinn.board.BoardOrders;
import life.shizune.mistinn.board.BoardService;
import life.shizune.mistinn.board.BoardTable;
import life.shizune.mistinn.board.SaltPieceItem;
import life.shizune.mistinn.registry.MistinnSounds;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.Music;
import org.jspecify.annotations.Nullable;

/**
 * The board on a hunter's own screen: the table or the box when the salt piece is turned over, a line at the top
 * of the screen with how the game stands, the game's music, and the three short calls (a game opened, won, lost).
 */
public final class BoardClient {
	public static final Music PLAY = new Music(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(MistinnSounds.MUSIC_BOARD), 0, 0, true);
	public static final Music SIEGE = new Music(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(MistinnSounds.MUSIC_BOARD_SIEGE), 0, 0, true);
	/** A side with this few posts left has a road open to its heart, or nearly: the last push. */
	private static final int THIN = 8;
	private static final int TEXT = 0xFFEDE6D8;
	private static int stage;
	private static CameraType before = CameraType.FIRST_PERSON;

	private BoardClient() {
	}

	public static void register() {
		SaltPieceItem.opener = () -> {
			Minecraft mc = Minecraft.getInstance();
			if (mc.level == null || mc.player == null) {
				return;
			}
			mc.gui.setScreen(Board.is(mc.level) ? new BoardBoxScreen() : new BoardTableScreen());
		};
		HudElementRegistry.addLast(Mistinn.id("board"), BoardClient::draw);
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (BoardView.active()) {
				BoardHud.say(message);
			}
		});
		// and what other hunters say: the game's own chat is not drawn over the board, so it goes down the same column
		ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, received) -> {
			if (BoardView.active()) {
				BoardHud.say(message);
			}
		});
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.player == null) {
				stage = BoardService.IDLE;
				if (BoardView.watch(mc)) {
					leave(mc);
				}
				return;
			}
			if (BoardView.watch(mc)) {
				if (BoardView.active()) {
					enter(mc);
				} else {
					leave(mc);
				}
			}
			if (BoardView.active()) {
				if (!(mc.gui.screen() instanceof BoardFieldScreen)) {
					// the box, the chat or the pause menu over the board: the view still keeps after the hunter, who may be walking
					BoardView.follow(mc);
				}
				if (mc.gui.screen() == null) {
					mc.gui.setScreen(new BoardFieldScreen());
				}
				BoardLesson.tick(mc);
			}
			BoardService.View view = mc.player.getAttachedOrElse(BoardService.VIEW, BoardService.View.NONE);
			if (view.stage() != stage) {
				// the stage turned: sat down to a game, or the game decided
				if (view.stage() == BoardService.SEATING) {
					mc.getSoundManager().play(SimpleSoundInstance.forUI(MistinnSounds.BOARD_OPEN, 1.0F, 1.0F));
				} else if (view.stage() == BoardService.DONE) {
					mc.getSoundManager().play(SimpleSoundInstance.forUI(won(mc) ? MistinnSounds.BOARD_WON : MistinnSounds.BOARD_LOST, 1.0F, 1.0F));
				}
				stage = view.stage();
			}
		});
	}

	/** Sat down to play: the board is seen from above, with nothing of the game's usual drawn over it. */
	private static void enter(final Minecraft mc) {
		before = mc.options.getCameraType();
		mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		BoardHand.reset();
		BoardHud.reset();
		BoardLesson.begin(mc);
	}

	/** Got up: the view and everything drawn are the hunter's own again. */
	private static void leave(final Minecraft mc) {
		mc.options.setCameraType(before);
		if (mc.gui.screen() instanceof BoardFieldScreen || mc.gui.screen() instanceof BoardBoxScreen) {
			mc.gui.setScreen(null);
		}
	}

	/** Whether the game just decided went this hunter's way: the other side's heart is the one put out. */
	private static boolean won(final Minecraft mc) {
		BoardService.View view = mc.player.getAttachedOrElse(BoardService.VIEW, BoardService.View.NONE);
		return mc.player.getAttachedOrElse(BoardOrders.FIELD, BoardOrders.Field.NONE).get(BoardOrders.Field.WON) == view.side() + 1;
	}

	/** The board's music now, or null away from it: the game's own, the last push's once a heart lies open, nothing once it is decided. */
	public static @Nullable Music music() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null || !Board.is(mc.level)) {
			return null;
		}
		BoardService.View view = mc.player.getAttachedOrElse(BoardService.VIEW, BoardService.View.NONE);
		if (view.stage() != BoardService.PLAY) {
			return null;
		}
		BoardTable.Score score = mc.player.getAttached(BoardTable.SCORE);
		if (score != null && Math.min(score.get(BoardTable.Score.POSTS), score.get(BoardTable.Score.POSTS + 1)) <= THIN) {
			return SIEGE;
		}
		return PLAY;
	}

	private static void draw(final GuiGraphicsExtractor g, final DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null || mc.getDebugOverlay().showDebugScreen()) {
			return;
		}
		BoardService.View view = mc.player.getAttachedOrElse(BoardService.VIEW, BoardService.View.NONE);
		if (view.stage() == BoardService.IDLE) {
			return;
		}
		Font font = mc.font;
		long now = mc.level.getGameTime();
		Board.Side side = Board.Side.byIndex(view.side());
		if (view.stage() == BoardService.SEATING) {
			Component line = Component.translatable("hud.mistinn.board.seating", side.title(), Math.max(0L, (view.turns() - now + 19L) / 20L));
			bar(g, font, line, null, side.colour);
			return;
		}
		BoardTable.Score score = mc.player.getAttached(BoardTable.SCORE);
		if (score == null || !Board.is(mc.level) || BoardView.active()) {
			return;
		}
		long seconds = Math.max(0L, (now - score.began()) / 20L);
		Component top = Component.translatable("hud.mistinn.board.score", String.format("%d:%02d", seconds / 60L, seconds % 60L),
			Component.literal(String.valueOf(score.get(BoardTable.Score.POSTS))).withColor(Board.Side.LAMP.colour),
			Component.literal(String.valueOf(score.get(BoardTable.Score.POSTS + 1))).withColor(Board.Side.BELL.colour),
			Component.literal(String.valueOf(score.get(BoardTable.Score.SIDE_FELLED))).withColor(Board.Side.LAMP.colour),
			Component.literal(String.valueOf(score.get(BoardTable.Score.SIDE_FELLED + 1))).withColor(Board.Side.BELL.colour));
		int pressed = score.get(BoardTable.Score.PRESSED);
		Component own = pressed > 0 ? Component.translatable("hud.mistinn.board.pressed", (pressed + 19) / 20)
			: Component.translatable("hud.mistinn.board.own", score.get(BoardTable.Score.SALT), score.get(BoardTable.Score.GROWN),
				score.get(BoardTable.Score.FELLED), score.get(BoardTable.Score.FALLEN), score.get(BoardTable.Score.HELPED));
		bar(g, font, top, own, side.colour);
	}

	private static void bar(final GuiGraphicsExtractor g, final Font font, final Component top, final @Nullable Component under, final int colour) {
		int width = Math.max(font.width(top), under == null ? 0 : font.width(under)) + 16;
		int height = under == null ? 16 : 27;
		int x = (g.guiWidth() - width) / 2;
		int y = 4;
		g.fill(x, y, x + width, y + height, 0x90080A0E);
		g.fill(x, y + height - 1, x + width, y + height, 0xFF000000 | colour);
		g.centeredText(font, top, g.guiWidth() / 2, y + 4, TEXT);
		if (under != null) {
			g.centeredText(font, under, g.guiWidth() / 2, y + 15, 0xFFB9B2A4);
		}
	}
}
