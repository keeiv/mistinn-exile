package life.shizune.mistinn.client.shore;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.anim.Ease;
import life.shizune.mistinn.shore.MistHeron;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/** Draws a mist heron, standing or flying off. */
public class MistHeronRenderer extends MobRenderer<MistHeron, MistHeronRenderState, MistHeronModel> {
	private static final Identifier TEXTURE = Mistinn.id("textures/entity/mist_heron.png");

	public MistHeronRenderer(final EntityRendererProvider.Context context) {
		super(context, new MistHeronModel(context.bakeLayer(MistHeronModel.LAYER)), 0.35F);
	}

	@Override
	public MistHeronRenderState createRenderState() {
		return new MistHeronRenderState();
	}

	@Override
	public void extractRenderState(final MistHeron entity, final MistHeronRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.flying = Ease.toward(entity, 0, entity.flying() ? 1.0F : 0.0F, partialTicks, 0.2F);
	}

	@Override
	public Identifier getTextureLocation(final MistHeronRenderState state) {
		return TEXTURE;
	}
}
