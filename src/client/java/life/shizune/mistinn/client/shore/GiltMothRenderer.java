package life.shizune.mistinn.client.shore;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.shore.GiltMoth;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** Draws a gilt moth, the bell eye-spots on its wings and its gold dust shining in the dark. */
public class GiltMothRenderer extends MobRenderer<GiltMoth, GiltMothRenderState, GiltMothModel> {
	private static final Identifier TEXTURE = Mistinn.id("textures/entity/gilt_moth.png");
	private static final RenderType GLOW = RenderTypes.eyes(Mistinn.id("textures/entity/gilt_moth_glow.png"));

	public GiltMothRenderer(final EntityRendererProvider.Context context) {
		super(context, new GiltMothModel(context.bakeLayer(GiltMothModel.LAYER)), 0.2F);
		this.addLayer(new EyesLayer<>(this) {
			@Override
			public RenderType renderType() {
				return GLOW;
			}
		});
	}

	@Override
	public GiltMothRenderState createRenderState() {
		return new GiltMothRenderState();
	}

	@Override
	public void extractRenderState(final GiltMoth entity, final GiltMothRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.beat = entity.beat();
		state.seed = (entity.getId() % 17) * 0.37F;
	}

	@Override
	public Identifier getTextureLocation(final GiltMothRenderState state) {
		return TEXTURE;
	}
}
