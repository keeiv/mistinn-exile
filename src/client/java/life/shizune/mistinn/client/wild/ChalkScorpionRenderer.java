package life.shizune.mistinn.client.wild;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.anim.Ease;
import life.shizune.mistinn.wild.ChalkScorpion;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/**
 * Draws a chalk scorpion, flat on the ground or, on a pillar, turned belly to the chalk with its head up; by night its pale
 * plates glow faintly.
 */
public class ChalkScorpionRenderer extends MobRenderer<ChalkScorpion, ChalkScorpionRenderState, ChalkScorpionModel> {
	private static final Identifier TEXTURE = Mistinn.id("textures/entity/wild/chalk_scorpion.png");
	/** Its pale plates, glowing faintly blue-green under the night sky. */
	private static final RenderType GLOW = RenderTypes.eyes(Mistinn.id("textures/entity/wild/chalk_scorpion_glow.png"));
	/** The height of the body's middle, that it turns about to lie against a wall, and how far it then sits in to touch it. */
	private static final float MIDDLE = 0.25F;
	private static final float IN = 0.2F;

	public ChalkScorpionRenderer(final EntityRendererProvider.Context context) {
		super(context, new ChalkScorpionModel(context.bakeLayer(ChalkScorpionModel.LAYER)), 0.6F);
		this.addLayer(new EyesLayer<>(this) {
			@Override
			public void submit(final PoseStack poseStack, final SubmitNodeCollector collector, final int light,
				final ChalkScorpionRenderState state, final float yRot, final float xRot) {
				if (state.glowing) {
					super.submit(poseStack, collector, light, state, yRot, xRot);
				}
			}

			@Override
			public RenderType renderType() {
				return GLOW;
			}
		});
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
		state.warned = Ease.toward(entity, 0, entity.warning() ? entity.warned() : 0.0F, partialTicks, 0.2F);
		int strike = entity.strike();
		float progress = entity.strikeProgress(partialTicks);
		state.pinch = strike > 0 ? progress : 0.0F;
		state.sting = strike < 0 ? progress : 0.0F;
		state.glowing = entity.glowing();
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
