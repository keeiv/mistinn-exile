package life.shizune.mistinn.client.wild;

import com.mojang.blaze3d.vertex.PoseStack;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.wild.ChalkTortoise;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/** Draws a chalk tortoise; a hatchling is under half its size. */
public class ChalkTortoiseRenderer extends MobRenderer<ChalkTortoise, ChalkTortoiseRenderState, ChalkTortoiseModel> {
	private static final Identifier TEXTURE = Mistinn.id("textures/entity/wild/chalk_tortoise.png");

	public ChalkTortoiseRenderer(final EntityRendererProvider.Context context) {
		super(context, new ChalkTortoiseModel(context.bakeLayer(ChalkTortoiseModel.LAYER)), 0.6F);
	}

	@Override
	public ChalkTortoiseRenderState createRenderState() {
		return new ChalkTortoiseRenderState();
	}

	@Override
	public void extractRenderState(final ChalkTortoise entity, final ChalkTortoiseRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.tuck = entity.tuck(partialTicks);
	}

	@Override
	protected void scale(final ChalkTortoiseRenderState state, final PoseStack poseStack) {
		if (state.isBaby) {
			poseStack.scale(0.45F, 0.45F, 0.45F);
		}
	}

	@Override
	public Identifier getTextureLocation(final ChalkTortoiseRenderState state) {
		return TEXTURE;
	}
}
