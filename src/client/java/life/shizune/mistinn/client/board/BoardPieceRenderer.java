package life.shizune.mistinn.client.board;

import java.util.EnumMap;
import java.util.Map;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.board.BoardPiece;
import life.shizune.mistinn.board.BoardSlot;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

/**
 * Draws the board's own pieces in the player model: people pressed from salt, pale all over, each kind with its own
 * build, in a coat and cap of its side's colour. The bow is drawn and the gun brought up while it takes aim.
 */
public class BoardPieceRenderer extends HumanoidMobRenderer<BoardPiece, AvatarRenderState, PlayerModel> {
	private static final Map<BoardSlot.Kind, PlayerSkin> SKINS = new EnumMap<>(BoardSlot.Kind.class);

	public BoardPieceRenderer(final EntityRendererProvider.Context context) {
		super(context, new PlayerModel(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
	}

	@Override
	public AvatarRenderState createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(final BoardPiece entity, final AvatarRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		if (state instanceof State piece) {
			piece.kind = entity.kind();
		}
		state.skin = skin(entity.kind());
		state.showHat = true;
		state.showJacket = true;
		state.showLeftPants = true;
		state.showRightPants = true;
		state.showLeftSleeve = true;
		state.showRightSleeve = true;
	}

	@Override
	protected HumanoidModel.ArmPose getArmPose(final BoardPiece entity, final HumanoidArm arm) {
		if (entity.aiming() && arm == entity.getMainArm()) {
			return entity.kind() == BoardSlot.Kind.BOW ? HumanoidModel.ArmPose.BOW_AND_ARROW : HumanoidModel.ArmPose.CROSSBOW_HOLD;
		}
		return super.getArmPose(entity, arm);
	}

	private static Identifier texture(final BoardSlot.Kind kind) {
		return Mistinn.id("textures/entity/board/piece_" + kind.id + ".png");
	}

	/** A kind's skin, as the player model reads it. */
	public static PlayerSkin skin(final BoardSlot.Kind kind) {
		return SKINS.computeIfAbsent(kind, k -> PlayerSkin.insecure(new ClientAsset.ResourceTexture(texture(k), texture(k)), null, null, PlayerModelType.WIDE));
	}

	@Override
	public Identifier getTextureLocation(final AvatarRenderState state) {
		return texture(state instanceof State piece ? piece.kind : BoardSlot.Kind.BLADE);
	}

	/** The player model's state, and which kind of piece wears it. */
	public static final class State extends AvatarRenderState {
		public BoardSlot.Kind kind = BoardSlot.Kind.BLADE;
	}
}
