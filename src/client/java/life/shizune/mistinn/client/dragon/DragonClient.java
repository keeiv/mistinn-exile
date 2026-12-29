package life.shizune.mistinn.client.dragon;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.comrade.ComradeArrowRenderer;
import life.shizune.mistinn.client.comrade.ComradeChord;
import life.shizune.mistinn.client.comrade.ComradeHud;
import life.shizune.mistinn.client.comrade.ComradeRenderer;
import life.shizune.mistinn.client.living.BodyRenderer;
import life.shizune.mistinn.dragon.GhostFire;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.registry.DragonEntities;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

/** What a client needs of the white dragon and the lamps about it. */
public final class DragonClient {
	private static @Nullable WhiteDragon dragon;
	private static List<GhostFire> fires = List.of();

	private DragonClient() {
	}

	/** The white dragon that is there to be seen, if one is. */
	public static @Nullable WhiteDragon dragon() {
		return dragon;
	}

	/** Every lamp of its that is there to be seen. */
	static List<GhostFire> fires() {
		return fires;
	}

	private static void tick(final Minecraft mc) {
		WhiteDragon found = null;
		List<GhostFire> burning = new ArrayList<>();
		if (mc.level != null) {
			for (Entity each : mc.level.entitiesForRendering()) {
				if (each instanceof WhiteDragon one) {
					found = one;
				} else if (each instanceof GhostFire fire) {
					burning.add(fire);
				}
			}
		}
		dragon = found;
		fires = burning;
		DragonAir.tick(mc);
		DragonMusic.tick(mc, DragonHud.state(mc));
		DragonHud.tick(mc);
		ComradeChord.tick(mc);
		CarriedLight.tick(mc);
	}

	public static void register() {
		EntityRenderers.register(DragonEntities.WHITE_DRAGON, BodyRenderer::new);
		EntityRenderers.register(DragonEntities.GHOST_FIRE, GhostFireRenderer::new);
		EntityRenderers.register(DragonEntities.COMRADE, ComradeRenderer::new);
		EntityRenderers.register(DragonEntities.COMRADE_ARROW, ComradeArrowRenderer::new);
		ClientTickEvents.END_CLIENT_TICK.register(DragonSoundscape::tick);
		ClientTickEvents.END_CLIENT_TICK.register(DragonClient::tick);
		SaltFires.register();
		LampFires.register();
		HudElementRegistry.addLast(Mistinn.id("white_dragon"), new DragonHud());
		HudElementRegistry.addLast(Mistinn.id("comrades"), new ComradeHud());
		ComradeChord.init();
	}
}
