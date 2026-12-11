package life.shizune.mistinn.board;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/** What happens on the board while a game is played: the roads, what walks them, and how a side comes to win. */
final class BoardPlay {
	private BoardPlay() {
	}

	/** Sets the board for a game just begun. */
	static void begin(final ServerLevel board, final BoardService.Game game, final long now) {
	}

	/** Goes on with the game; gives the side that has just won, or null while it is still played. */
	static Board.@Nullable Side tick(final ServerLevel board, final BoardService.Game game, final long now) {
		return null;
	}

	/** How long this hunter waits to be pressed again. */
	static long pressTicks(final BoardService.Game game, final ServerPlayer player, final int base) {
		return base;
	}

	/** A hunter crumbled: whoever brought them down is paid for it. */
	static void crumbled(final BoardService.Game game, final ServerPlayer player) {
	}
}
