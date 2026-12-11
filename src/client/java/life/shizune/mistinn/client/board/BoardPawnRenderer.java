package life.shizune.mistinn.client.board;

import com.mojang.blaze3d.vertex.PoseStack;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.board.Board;
import life.shizune.mistinn.board.BoardPawn;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/** Draws a pawn in its side's salt: warm for the lamp's, green-grey for the bell's; the heavy ones a third bigger. */
public class BoardPawnRenderer extends MobRenderer<BoardPawn, BoardPawnState, BoardPawnModel> {
	private static final Identifier LAMP = Mistinn.id("textures/entity/board/pawn_lamp.png");
	private static final Identifier BELL = Mistinn.id("textures/entity/board/pawn_bell.png");

	public BoardPawnRenderer(final EntityRendererProvider.Context context) {
		super(context, new BoardPawnModel(context.bakeLayer(BoardPawnModel.LAYER)), 0.3F);
	}

	@Override
	public BoardPawnState createRenderState() {
		return new BoardPawnState();
	}

	@Override
	public void extractRenderState(final BoardPawn entity, final BoardPawnState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.side = entity.side();
		state.kind = entity.kind();
		state.blow = entity.isSwinging() ? entity.getSwingAnimation(partialTicks) : 0.0F;
	}

	@Override
	protected void scale(final BoardPawnState state, final PoseStack pose) {
		if (state.kind == BoardPawn.Kind.HEAVY) {
			pose.scale(1.35F, 1.35F, 1.35F);
		}
	}

	@Override
	public Identifier getTextureLocation(final BoardPawnState state) {
		return state.side == Board.Side.LAMP ? LAMP : BELL;
	}
}
