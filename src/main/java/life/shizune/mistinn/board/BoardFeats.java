package life.shizune.mistinn.board;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * What a game of 鹽棋 leaves a hunter to remember. Nothing done on the board is an achievement while it is played,
 * so what a decided game earned is written down the moment it is decided, and handed over once the hunter has got
 * up and is themselves again. None of it pays salt: the board gives nothing a hunter could play it for.
 */
final class BoardFeats {
	private static final Map<UUID, List<Achievement>> OWED = new HashMap<>();

	private BoardFeats() {
	}

	/** The game is decided for {@code won}: everyone still sat at it is owed what it earned them. */
	static void decided(final BoardGame game, final Board.Side won) {
		boolean faced = game.count(Board.Side.LAMP) > 0 && game.count(Board.Side.BELL) > 0;
		for (Map.Entry<UUID, Board.Side> seat : game.seats.entrySet()) {
			List<Achievement> owed = new ArrayList<>();
			owed.add(Achievement.BOARD_GAME);
			if (seat.getValue() == won) {
				BoardSlot slot = held(seat.getKey());
				if (slot != null && slot.fallen == 0) {
					owed.add(Achievement.BOARD_WHOLE);
				}
				if (game.mode == Board.Mode.TOGETHER && game.count(won) > 1) {
					owed.add(Achievement.BOARD_LAMP);
				}
				if (faced) {
					owed.add(Achievement.BOARD_ACROSS);
				}
			}
			OWED.put(seat.getKey(), owed);
		}
	}

	/**
	 * A hunter who has got up, and is back where they sat down, is handed what the game owed them. Gives whether they
	 * were sat at it when it was decided: a game left before then (got up from, or gone from with the connection) owes nothing.
	 */
	static boolean pay(final ServerPlayer player) {
		List<Achievement> owed = OWED.remove(player.getUUID());
		if (owed == null) {
			return false;
		}
		for (Achievement achievement : owed) {
			AchievementService.grant(player, achievement);
		}
		return true;
	}

	/** The world is closed: whatever was still owed in it goes with it. */
	static void clear() {
		OWED.clear();
	}

	private static @Nullable BoardSlot held(final UUID hunter) {
		for (BoardSlot slot : BoardPlay.SLOTS) {
			if (hunter.equals(slot.hunter)) {
				return slot;
			}
		}
		return null;
	}
}
