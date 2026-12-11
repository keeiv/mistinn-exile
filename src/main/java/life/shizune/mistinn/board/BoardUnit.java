package life.shizune.mistinn.board;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

/** Anything on the board that belongs to a side: a post, a heart, a pawn, a piece. */
public interface BoardUnit {
	/** Whose it is. */
	Board.Side side();

	/** Whose side something on the board is on: a unit's own, a sat hunter's, or null for what belongs to neither. */
	static Board.@Nullable Side of(final @Nullable Entity entity) {
		return switch (entity) {
			case BoardUnit unit -> unit.side();
			case ServerPlayer player -> BoardService.playing(player) ? BoardService.side(player) : null;
			case null, default -> null;
		};
	}

	/** Whether these two are on the board on opposite sides. */
	static boolean foes(final @Nullable Entity one, final @Nullable Entity other) {
		Board.Side mine = of(one);
		Board.Side theirs = of(other);
		return mine != null && theirs != null && mine != theirs;
	}
}
