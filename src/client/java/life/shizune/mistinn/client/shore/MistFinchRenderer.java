package life.shizune.mistinn.client.shore;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.anim.Ease;
import life.shizune.mistinn.shore.MistFinch;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/** Draws the mist finch. */
public class MistFinchRenderer extends MobRenderer<MistFinch, MistFinchRenderState, MistFinchModel> {
	private static final Identifier TEXTURE = Mistinn.id("textures/entity/mist_finch.png");

	public MistFinchRenderer(final EntityRendererProvider.Context context) {
		super(context, new MistFinchModel(context.bakeLayer(MistFinchModel.LAYER)), 0.15F);
	}

	@Override
	public MistFinchRenderState createRenderState() {
		return new MistFinchRenderState();
	}

	@Override
	public void extractRenderState(final MistFinch entity, final MistFinchRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.flying = Ease.toward(entity, 0, entity.flying() ? 1.0F : 0.0F, partialTicks, 0.34F);
		state.climb = (float) (entity.getY() - entity.yo);
		state.own = entity.getId() * 2.4F % 6.283F;
	}

	@Override
	public Identifier getTextureLocation(final MistFinchRenderState state) {
		return TEXTURE;
	}
}
