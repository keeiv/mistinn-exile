package life.shizune.mistinn.client.wild;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.wild.OchreVulture;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** Draws an ochre vulture, tipping its nose down as it comes down and up as it climbs. */
public class OchreVultureRenderer extends MobRenderer<OchreVulture, OchreVultureRenderState, OchreVultureModel> {
	private static final Identifier TEXTURE = Mistinn.id("textures/entity/wild/ochre_vulture.png");
	/** The height of the body's middle, that it pitches about. */
	private static final float MIDDLE = 0.4F;

	public OchreVultureRenderer(final EntityRendererProvider.Context context) {
		super(context, new OchreVultureModel(context.bakeLayer(OchreVultureModel.LAYER)), 0.5F);
	}

	@Override
	public OchreVultureRenderState createRenderState() {
		return new OchreVultureRenderState();
	}

	@Override
	public void extractRenderState(final OchreVulture entity, final OchreVultureRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.mode = entity.mode();
		double rise = entity.getY() - entity.yo;
		double ahead = Math.sqrt((entity.getX() - entity.xo) * (entity.getX() - entity.xo) + (entity.getZ() - entity.zo) * (entity.getZ() - entity.zo));
		// it beats its wings when it climbs, or hangs nearly still in the air
		float labour = (float) Mth.clamp(rise * 12.0, 0.0, 1.0);
		float slow = ahead < 0.08 && state.mode != OchreVulture.Mode.PERCH ? 0.6F : 0.0F;
		state.flap = Math.max(labour, slow);
		float pitch = (float) (Mth.atan2(-rise, Math.max(ahead, 0.05)) * Mth.RAD_TO_DEG);
		state.pitch = state.mode == OchreVulture.Mode.PERCH ? 0.0F : Mth.clamp(pitch, -25.0F, 60.0F);
	}

	@Override
	protected void setupRotations(final OchreVultureRenderState state, final PoseStack poseStack, final float bodyRot, final float entityScale) {
		super.setupRotations(state, poseStack, bodyRot, entityScale);
		if (state.pitch != 0.0F) {
			poseStack.translate(0.0F, MIDDLE, 0.0F);
			poseStack.rotateDegrees(Axis.XP, state.pitch);
			poseStack.translate(0.0F, -MIDDLE, 0.0F);
		}
	}

	@Override
	protected float getShadowRadius(final OchreVultureRenderState state) {
		return state.mode == OchreVulture.Mode.PERCH ? super.getShadowRadius(state) : 0.0F;
	}

	@Override
	public Identifier getTextureLocation(final OchreVultureRenderState state) {
		return TEXTURE;
	}
}
