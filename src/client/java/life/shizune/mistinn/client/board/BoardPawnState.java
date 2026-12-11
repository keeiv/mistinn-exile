package life.shizune.mistinn.client.board;

import life.shizune.mistinn.board.Board;
import life.shizune.mistinn.board.BoardPawn;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What a pawn's model needs to pose it: whose it is, which sort, and how far through a blow it is. */
public class BoardPawnState extends LivingEntityRenderState {
	public Board.Side side = Board.Side.LAMP;
	public BoardPawn.Kind kind = BoardPawn.Kind.FOOT;
	/** How far through a blow its arm is: 0 at rest. */
	public float blow;
}
