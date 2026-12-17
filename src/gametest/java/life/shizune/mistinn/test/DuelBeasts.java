package life.shizune.mistinn.test;

import life.shizune.mistinn.client.duel.DuelScript;
import life.shizune.mistinn.duel.Duel;
import life.shizune.mistinn.hunt.GreatBeast;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;

/** The head-on list's great beasts, looked over before any is fought. */
final class DuelBeasts {
	private DuelBeasts() {
	}

	/** Every great beast on the list is one of its kind, met in its body's place, with its picture, its words and its opening. */
	static void everyBeast(final ClientGameTestContext context) {
		MistinnDuelTest.onServer(context, running -> {
			ServerLevel level = running.overworld();
			for (Duel duel : Duel.values()) {
				if (duel.stage == null) {
					continue;
				}
				Mob made = duel.foe().create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
				MistinnDuelTest.check(made instanceof GreatBeast beast && beast.kind().equals(duel.id), duel.id + " is a great beast of its own kind");
				made.discard();
			}
			return null;
		});
		context.runOnClient(mc -> {
			for (Duel duel : Duel.values()) {
				if (duel.stage == null) {
					continue;
				}
				for (String texture : new String[] {"icon_" + duel.id, "emblem_" + duel.clip}) {
					MistinnDuelTest.check(mc.getResourceManager().getResource(life.shizune.mistinn.Mistinn.id("textures/gui/duel/" + texture + ".png")).isPresent(),
						duel.id + " has its " + texture);
				}
				for (String words : new String[] {".pretext", ".pretext.under", ".epithet", ".desc"}) {
					MistinnDuelTest.check(net.minecraft.locale.Language.getInstance().has("duel.mistinn." + duel.clip + words), duel.id + " has its words " + duel.clip + words);
				}
				MistinnDuelTest.check(DuelScript.get(duel.clip).length == duel.opening, duel.id + "'s opening runs as long as the server waits");
			}
		});
	}
}
