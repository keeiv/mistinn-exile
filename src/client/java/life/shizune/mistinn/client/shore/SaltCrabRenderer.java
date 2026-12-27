package life.shizune.mistinn.client.shore;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.anim.Ease;
import life.shizune.mistinn.shore.SaltCrab;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/** Draws the salt crab. */
public class SaltCrabRenderer extends MobRenderer<SaltCrab, SaltCrabRenderState, SaltCrabModel> {
	private static final Identifier TEXTURE = Mistinn.id("textures/entity/salt_crab.png");

	public SaltCrabRenderer(final EntityRendererProvider.Context context) {
		super(context, new SaltCrabModel(context.bakeLayer(SaltCrabModel.LAYER)), 0.25F);
	}

	@Override
	public SaltCrabRenderState createRenderState() {
		return new SaltCrabRenderState();
	}

	@Override
	public void extractRenderState(final SaltCrab entity, final SaltCrabRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.buried = Ease.toward(entity, 0, entity.buried() ? 1.0F : 0.0F, partialTicks, 0.14F);
		state.sideways = Ease.toward(entity, 1, state.walkAnimationSpeed > 0.12F ? 1.0F : 0.0F, partialTicks, 0.2F);
		state.side = (entity.getId() & 1) == 0 ? 1.0F : -1.0F;
		state.own = entity.getId() * 2.4F % 6.283F;
	}

	@Override
	protected float getShadowRadius(final SaltCrabRenderState state) {
		return super.getShadowRadius(state) * (1.0F - state.buried);
	}

	@Override
	public Identifier getTextureLocation(final SaltCrabRenderState state) {
		return TEXTURE;
	}
}
