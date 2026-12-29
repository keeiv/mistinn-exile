package life.shizune.mistinn.client.dragon;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.comrade.ComradeArrowRenderer;
import life.shizune.mistinn.client.comrade.ComradeChord;
import life.shizune.mistinn.client.comrade.ComradeHud;
import life.shizune.mistinn.client.comrade.ComradeRenderer;
import life.shizune.mistinn.client.comrade.ComradeWords;
import life.shizune.mistinn.client.living.BodyRenderer;
import life.shizune.mistinn.dragon.DragonPlace;
import life.shizune.mistinn.dragon.GhostFire;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.duel.Duel;
import life.shizune.mistinn.duel.DuelService;
import life.shizune.mistinn.registry.DragonEntities;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** What a client needs of the white dragon and the lamps about it. */
public final class DragonClient {
	private static @Nullable WhiteDragon dragon;
	private static List<GhostFire> fires = List.of();

	/** Whether the hunter is on its ground, though nothing may be left of it there. */
	private static boolean ground;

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
		DuelService.State state = DragonHud.state(mc);
		ground = state != null && state.phase() != DuelService.SELECT && state.phase() != DuelService.DEPART;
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
		DragonMusic.tick(mc, state);
		DragonHud.tick(mc);
		ComradeChord.tick(mc);
		ComradeWords.tick(mc);
		CarriedLight.tick(mc);
	}

	/** Whether this lies outside the ground it is fought on, where nobody can go. */
	public static boolean beyond(final int x, final int z) {
		if (!ground && dragon == null) {
			return false;
		}
		Vec3 middle = Duel.WHITE_DRAGON.centre();
		double far = DragonPlace.REACH + 2.0;
		return (x + 0.5 - middle.x) * (x + 0.5 - middle.x) + (z + 0.5 - middle.z) * (z + 0.5 - middle.z) > far * far;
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
		ComradeWords.init();
	}
}
