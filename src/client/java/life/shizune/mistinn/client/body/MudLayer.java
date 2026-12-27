package life.shizune.mistinn.client.body;

import com.mojang.blaze3d.vertex.PoseStack;
import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;

/** 身上的泥: the mud a hunter has rubbed on, over their own skin in every view, and under all they wear. */
public final class MudLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	/** Set on a hunter who has any on. */
	public static final RenderStateDataKey<Boolean> KEY = RenderStateDataKey.create(() -> "mistinn:mud");
	private static final Identifier TEXTURE = Mistinn.id("textures/entity/gear/mud_smear.png");

	public MudLayer(final RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
		super(parent);
	}

	@Override
	public void submit(final PoseStack poseStack, final SubmitNodeCollector collector, final int light, final AvatarRenderState state, final float yRot, final float xRot) {
		if (Boolean.TRUE.equals(state.getData(KEY))) {
			coloredCutoutModelCopyLayerRender(this.getParentModel(), TEXTURE, poseStack, collector, light, state, -1, 1);
		}
	}
}
