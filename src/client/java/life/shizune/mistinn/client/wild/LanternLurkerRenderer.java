package life.shizune.mistinn.client.wild;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.wild.LanternLurker;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** Draws a lantern lurker, its lure pod (and a cold glint in its eyes) shining in the dark. */
public class LanternLurkerRenderer extends MobRenderer<LanternLurker, LanternLurkerRenderState, LanternLurkerModel> {
	private static final Identifier TEXTURE = Mistinn.id("textures/entity/wild/lantern_lurker.png");
	private static final RenderType GLOW = RenderTypes.eyes(Mistinn.id("textures/entity/wild/lantern_lurker_glow.png"));

	public LanternLurkerRenderer(final EntityRendererProvider.Context context) {
		super(context, new LanternLurkerModel(context.bakeLayer(LanternLurkerModel.LAYER)), 0.8F);
		this.addLayer(new EyesLayer<>(this) {
			@Override
			public RenderType renderType() {
				return GLOW;
			}
		});
	}

	@Override
	public LanternLurkerRenderState createRenderState() {
		return new LanternLurkerRenderState();
	}

	@Override
	public void extractRenderState(final LanternLurker entity, final LanternLurkerRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.jaw = entity.jaw(partialTicks);
	}

	@Override
	public Identifier getTextureLocation(final LanternLurkerRenderState state) {
		return TEXTURE;
	}
}
