package life.shizune.mistinn.client.deep;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.anim.Ease;
import life.shizune.mistinn.deep.RustJelly;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** Draws a rust jelly, the dim lamp inside its bell burning in the dark. */
public class RustJellyRenderer extends MobRenderer<RustJelly, RustJellyRenderState, RustJellyModel> {
	private static final Identifier TEXTURE = Mistinn.id("textures/entity/rust_jelly.png");
	private static final RenderType GLOW = RenderTypes.eyes(Mistinn.id("textures/entity/rust_jelly_glow.png"));

	public RustJellyRenderer(final EntityRendererProvider.Context context) {
		super(context, new RustJellyModel(context.bakeLayer(RustJellyModel.LAYER)), 0.0F);
		this.addLayer(new EyesLayer<>(this) {
			@Override
			public RenderType renderType() {
				return GLOW;
			}
		});
	}

	@Override
	public RustJellyRenderState createRenderState() {
		return new RustJellyRenderState();
	}

	@Override
	public void extractRenderState(final RustJelly entity, final RustJellyRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.hold = Ease.toward(entity, 0, entity.holding() > 0 ? 1.0F : 0.0F, partialTicks, 0.2F);
	}

	@Override
	public Identifier getTextureLocation(final RustJellyRenderState state) {
		return TEXTURE;
	}
}
