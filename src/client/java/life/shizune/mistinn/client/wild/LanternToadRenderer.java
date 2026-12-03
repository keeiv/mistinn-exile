package life.shizune.mistinn.client.wild;

import com.mojang.blaze3d.vertex.PoseStack;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.wild.LanternToad;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** Draws a lantern toad, the moss sac on its stalk (and a glint in its eyes) shining in the dark; a toadlet is half its size. */
public class LanternToadRenderer extends MobRenderer<LanternToad, LivingEntityRenderState, LanternToadModel> {
	private static final Identifier TEXTURE = Mistinn.id("textures/entity/wild/lantern_toad.png");
	private static final RenderType GLOW = RenderTypes.eyes(Mistinn.id("textures/entity/wild/lantern_toad_glow.png"));

	public LanternToadRenderer(final EntityRendererProvider.Context context) {
		super(context, new LanternToadModel(context.bakeLayer(LanternToadModel.LAYER)), 0.35F);
		this.addLayer(new EyesLayer<>(this) {
			@Override
			public RenderType renderType() {
				return GLOW;
			}
		});
	}

	@Override
	public LivingEntityRenderState createRenderState() {
		return new LivingEntityRenderState();
	}

	@Override
	protected void scale(final LivingEntityRenderState state, final PoseStack poseStack) {
		if (state.isBaby) {
			poseStack.scale(0.5F, 0.5F, 0.5F);
		}
	}

	@Override
	public Identifier getTextureLocation(final LivingEntityRenderState state) {
		return TEXTURE;
	}
}
