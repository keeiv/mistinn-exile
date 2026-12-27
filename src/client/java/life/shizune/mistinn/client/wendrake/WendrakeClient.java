package life.shizune.mistinn.client.wendrake;

import life.shizune.mistinn.registry.MistinnEntities;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.renderer.entity.EntityRenderers;

/** What a client needs of the wendrake. */
public final class WendrakeClient {
	private WendrakeClient() {
	}

	public static void register() {
		ModelLayerRegistry.registerModelLayer(WendrakeModel.LAYER, WendrakeModel::createBodyLayer);
		EntityRenderers.register(MistinnEntities.WENDRAKE, WendrakeRenderer::new);
	}
}
