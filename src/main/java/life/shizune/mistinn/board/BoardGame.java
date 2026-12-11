package life.shizune.mistinn.board;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** One game: how it is played, where it has got to, who sat down on which side, and who is being pressed again. */
final class BoardGame {
	final Board.Mode mode;
	final UUID host;
	final Map<UUID, Board.Side> seats = new LinkedHashMap<>();
	final Map<UUID, Long> pressing = new HashMap<>();
	/** The kind of piece each hunter asked to play. */
	final Map<UUID, BoardKind.Choice> kinds = new HashMap<>();
	int stage = BoardService.SEATING;
	/** For tests: a game the board plays against itself, with nobody sat at it. */
	boolean unattended;
	long turns;
	Board.@Nullable Side won;

	BoardGame(final Board.Mode mode, final UUID host, final long turns) {
		this.mode = mode;
		this.host = host;
		this.turns = turns;
	}

	int count(final Board.Side side) {
		int count = 0;
		for (Board.Side seat : this.seats.values()) {
			if (seat == side) {
				count++;
			}
		}
		return count;
	}
}
