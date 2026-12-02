package life.shizune.mistinn.client.rift;

import com.mojang.blaze3d.vertex.PoseStack;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.rift.RiftChild;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/** Draws the rift's child, half again as large as its model, the rift's light burning in its cracks, its core and its tether. */
public class RiftChildRenderer extends MobRenderer<RiftChild, RiftChildRenderState, RiftChildModel> {
	private static final Identifier TEXTURE = Mistinn.id("textures/entity/rift/rift_child.png");
	private static final Identifier GLOW = Mistinn.id("textures/entity/rift/rift_child_glow.png");
	/** How much larger than its model it is drawn. */
	private static final float SCALE = 1.5F;

	public RiftChildRenderer(final EntityRendererProvider.Context context) {
		super(context, new RiftChildModel(context.bakeLayer(RiftChildModel.LAYER)), 0.0F);
		this.addLayer(new RiftGlowLayer<>(this, state -> GLOW));
	}

	@Override
	public RiftChildRenderState createRenderState() {
		return new RiftChildRenderState();
	}

	@Override
	public void extractRenderState(final RiftChild entity, final RiftChildRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.move = entity.move();
		state.moveAge = entity.moveAge() + partialTicks;
	}

	@Override
	protected void scale(final RiftChildRenderState state, final PoseStack poseStack) {
		poseStack.scale(SCALE, SCALE, SCALE);
	}

	@Override
	public Identifier getTextureLocation(final RiftChildRenderState state) {
		return TEXTURE;
	}
}
