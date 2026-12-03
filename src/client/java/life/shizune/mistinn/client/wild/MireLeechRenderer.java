package life.shizune.mistinn.client.wild;

import com.mojang.blaze3d.vertex.PoseStack;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.wild.MireLeech;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

/** Draws a mire leech, sunk half into the mud when it lies still, or on a hunter's leg. */
public class MireLeechRenderer extends MobRenderer<MireLeech, MireLeechRenderState, MireLeechModel> {
	private static final Identifier TEXTURE = Mistinn.id("textures/entity/wild/mire_leech.png");
	/** How far it sinks into the mud when it lies still: only the ridge of its back shows. */
	private static final float SINKS = 0.13F;

	public MireLeechRenderer(final EntityRendererProvider.Context context) {
		super(context, new MireLeechModel(context.bakeLayer(MireLeechModel.LAYER)), 0.25F);
	}

	@Override
	public MireLeechRenderState createRenderState() {
		return new MireLeechRenderState();
	}

	@Override
	public void extractRenderState(final MireLeech entity, final MireLeechRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.sunk = entity.sunk();
		state.holding = entity.holding() != null;
		// the mire looks a full block but is trodden only to its ankle-deep top: lift it to the mud's face
		BlockPos at = entity.blockPosition();
		state.lift = !state.holding && entity.level().getBlockState(at).is(MistinnBlocks.FEN_MIRE)
			? (float) (at.getY() + 1.0 - entity.getY()) : 0.0F;
	}

	@Override
	protected void setupRotations(final MireLeechRenderState state, final PoseStack poseStack, final float bodyRot, final float entityScale) {
		super.setupRotations(state, poseStack, bodyRot, entityScale);
		poseStack.translate(0.0F, state.lift - (state.sunk ? SINKS : 0.0F), 0.0F);
	}

	@Override
	protected int getBlockLightLevel(final MireLeech entity, final BlockPos pos) {
		return super.getBlockLightLevel(entity, face(entity, pos));
	}

	@Override
	protected int getSkyLightLevel(final MireLeech entity, final BlockPos pos) {
		return super.getSkyLightLevel(entity, face(entity, pos));
	}

	/** Inside the mire's block it would read the mud's own darkness: it is lit as the mud's face is. */
	private static BlockPos face(final MireLeech entity, final BlockPos pos) {
		return entity.level().getBlockState(pos).is(MistinnBlocks.FEN_MIRE) ? pos.above() : pos;
	}

	@Override
	protected float getShadowRadius(final MireLeechRenderState state) {
		return state.sunk || state.holding ? 0.0F : super.getShadowRadius(state);
	}

	@Override
	public Identifier getTextureLocation(final MireLeechRenderState state) {
		return TEXTURE;
	}
}
