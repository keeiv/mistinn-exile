package life.shizune.mistinn.client.shore;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.shore.RimeHermit;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** Draws a rime hermit, its eyes and the hearts of its ice crystals glinting in the dark. */
public class RimeHermitRenderer extends MobRenderer<RimeHermit, RimeHermitRenderState, RimeHermitModel> {
	private static final Identifier TEXTURE = Mistinn.id("textures/entity/rime_hermit.png");
	private static final RenderType GLOW = RenderTypes.eyes(Mistinn.id("textures/entity/rime_hermit_glow.png"));

	public RimeHermitRenderer(final EntityRendererProvider.Context context) {
		super(context, new RimeHermitModel(context.bakeLayer(RimeHermitModel.LAYER)), 0.55F);
		this.addLayer(new EyesLayer<>(this) {
			@Override
			public RenderType renderType() {
				return GLOW;
			}
		});
	}

	@Override
	public RimeHermitRenderState createRenderState() {
		return new RimeHermitRenderState();
	}

	@Override
	public void extractRenderState(final RimeHermit entity, final RimeHermitRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.up = entity.up(partialTicks);
		state.strike = entity.strike(partialTicks);
	}

	@Override
	public Identifier getTextureLocation(final RimeHermitRenderState state) {
		return TEXTURE;
	}
}
