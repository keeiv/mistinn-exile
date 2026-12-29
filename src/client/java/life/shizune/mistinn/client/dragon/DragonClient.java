package life.shizune.mistinn.client.dragon;

import life.shizune.mistinn.client.living.BodyRenderer;
import life.shizune.mistinn.registry.DragonEntities;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.renderer.entity.EntityRenderers;

/** What a client needs of the white dragon and the lamps about it. */
public final class DragonClient {
	private DragonClient() {
	}

	public static void register() {
		EntityRenderers.register(DragonEntities.WHITE_DRAGON, BodyRenderer::new);
		EntityRenderers.register(DragonEntities.GHOST_FIRE, GhostFireRenderer::new);
		ClientTickEvents.END_CLIENT_TICK.register(DragonSoundscape::tick);
		SaltFires.register();
	}
}
