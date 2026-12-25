package life.shizune.mistinn.gear;

import life.shizune.mistinn.registry.MistinnAttachments;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerPlayer;

/** Lets those around a hunter see what hangs on them ({@link Hung}), and tells them again only when it looks different. */
public final class HungService {
	private HungService() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(HungService::show));
	}

	private static void show(final ServerPlayer hunter) {
		Hung now = hunter.isSpectator() ? Hung.NONE : Hung.lay(hunter);
		if (!now.same(hunter.getAttachedOrElse(MistinnAttachments.HUNG, Hung.NONE))) {
			hunter.setAttached(MistinnAttachments.HUNG, now);
		}
	}
}
