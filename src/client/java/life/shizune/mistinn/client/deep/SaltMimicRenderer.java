package life.shizune.mistinn.client.deep;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.deep.SaltMimic;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/**
 * Draws a salt mimic. Its eyes and the embers in its mouth glow even while it lies hidden, faint as the embers in the
 * salt round it: the one thing a watchful hunter can catch before it rises.
 */
public class SaltMimicRenderer extends MobRenderer<SaltMimic, SaltMimicRenderState, SaltMimicModel> {
	private static final Identifier TEXTURE = Mistinn.id("textures/entity/salt_mimic.png");
	private static final RenderType GLOW = RenderTypes.eyes(Mistinn.id("textures/entity/salt_mimic_glow.png"));

	public SaltMimicRenderer(final EntityRendererProvider.Context context) {
		super(context, new SaltMimicModel(context.bakeLayer(SaltMimicModel.LAYER)), 0.45F);
		this.addLayer(new EyesLayer<>(this) {
			@Override
			public RenderType renderType() {
				return GLOW;
			}
		});
	}

	@Override
	public SaltMimicRenderState createRenderState() {
		return new SaltMimicRenderState();
	}

	@Override
	public void extractRenderState(final SaltMimic entity, final SaltMimicRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.risen = entity.risen(partialTicks);
		state.bite = entity.bite(partialTicks);
	}

	@Override
	public Identifier getTextureLocation(final SaltMimicRenderState state) {
		return TEXTURE;
	}
}
