package life.shizune.mistinn.client.wild;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.wild.ChalkScorpion;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/** Draws a chalk scorpion, flat on the ground or, on a pillar, turned belly to the chalk with its head up. */
public class ChalkScorpionRenderer extends MobRenderer<ChalkScorpion, ChalkScorpionRenderState, ChalkScorpionModel> {
	private static final Identifier TEXTURE = Mistinn.id("textures/entity/wild/chalk_scorpion.png");
	/** The height of the body's middle, that it turns about to lie against a wall, and how far it then sits in to touch it. */
	private static final float MIDDLE = 0.25F;
	private static final float IN = 0.2F;

	public ChalkScorpionRenderer(final EntityRendererProvider.Context context) {
		super(context, new ChalkScorpionModel(context.bakeLayer(ChalkScorpionModel.LAYER)), 0.6F);
	}

	@Override
	public ChalkScorpionRenderState createRenderState() {
		return new ChalkScorpionRenderState();
	}

	@Override
	public void extractRenderState(final ChalkScorpion entity, final ChalkScorpionRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.clinging = entity.clinging();
		state.climbing = state.clinging && entity.getY() - entity.yo > 0.01;
		state.warned = entity.warning() ? entity.warned() : 0.0F;
		int strike = entity.strike();
		float progress = entity.strikeProgress();
		state.pinch = strike > 0 ? progress : 0.0F;
		state.sting = strike < 0 ? progress : 0.0F;
	}

	@Override
	protected void setupRotations(final ChalkScorpionRenderState state, final PoseStack poseStack, final float bodyRot, final float entityScale) {
		super.setupRotations(state, poseStack, bodyRot, entityScale);
		if (state.clinging) {
			// it faces the wall: tip it nose up about the body's middle, so its belly lies on the chalk and its head points up
			poseStack.translate(0.0F, MIDDLE, -IN);
			poseStack.rotateDegrees(Axis.XP, 90.0F);
			poseStack.translate(0.0F, -MIDDLE, 0.0F);
		}
	}

	@Override
	protected float getShadowRadius(final ChalkScorpionRenderState state) {
		return state.clinging ? 0.0F : super.getShadowRadius(state);
	}

	@Override
	public Identifier getTextureLocation(final ChalkScorpionRenderState state) {
		return TEXTURE;
	}
}
