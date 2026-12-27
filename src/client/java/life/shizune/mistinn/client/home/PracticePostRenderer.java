package life.shizune.mistinn.client.home;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.home.PracticePost;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** Draws the {@link PracticePost}: straw does not redden, it rocks away from the blow and back. */
public class PracticePostRenderer extends LivingEntityRenderer<PracticePost, PracticePostRenderState, PracticePostModel> {
	private static final Identifier TEXTURE = Mistinn.id("textures/entity/practice_post.png");

	public PracticePostRenderer(final EntityRendererProvider.Context context) {
		super(context, new PracticePostModel(context.bakeLayer(PracticePostModel.LAYER)), 0.35F);
	}

	@Override
	public PracticePostRenderState createRenderState() {
		return new PracticePostRenderState();
	}

	@Override
	public void extractRenderState(final PracticePost post, final PracticePostRenderState state, final float partialTicks) {
		super.extractRenderState(post, state, partialTicks);
		state.hasRedOverlay = false;
		// away from where the blow came from, turned from the world's directions into the model's
		float lean = post.lean(partialTicks);
		float turn = (post.from() + 180.0F - state.bodyRot) * Mth.DEG_TO_RAD;
		state.leanX = lean * Mth.cos(turn);
		state.leanZ = -lean * Mth.sin(turn);
	}

	@Override
	public Identifier getTextureLocation(final PracticePostRenderState state) {
		return TEXTURE;
	}

	@Override
	protected boolean shouldShowName(final PracticePost post, final double distanceToCameraSq) {
		return post.hasCustomName() && super.shouldShowName(post, distanceToCameraSq);
	}
}
