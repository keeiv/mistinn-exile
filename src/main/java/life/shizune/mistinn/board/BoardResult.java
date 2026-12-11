package life.shizune.mistinn.board;

/** What someone who would open or join a game is told. */
public enum BoardResult {
	/** Sat: the count has begun, or goes on. */
	SEATED,
	/** Not somewhere a game can be sat down to: not the overworld, or a world of practice. */
	ELSEWHERE,
	/** Nothing fights anywhere on Peaceful. */
	PEACEFUL,
	/** Down, or out on an expedition. */
	UNFIT,
	/** A game is already being played. */
	BUSY,
	/** That side is full. */
	FULL,
	/** No game is open to sit down to. */
	NONE
}
