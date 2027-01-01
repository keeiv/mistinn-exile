package life.shizune.mistinn.test;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

/**
 * With {@code -PslowTicks}, every server tick in the test run is watched by {@link SlowTicks#SERVER} and every frame by
 * {@link SlowTicks#FRAMES}, and the slow ones are written to the log as they are found, to see which of the mod's systems
 * ever make one run long.
 */
public final class SlowTickWatch implements ModInitializer {
	@Override
	public void onInitialize() {
		if (!Boolean.getBoolean("mistinn.slowticks")) {
			return;
		}
		ServerTickEvents.START_SERVER_TICK.register(server -> SlowTicks.SERVER.begin());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			SlowTicks.SERVER.end();
			if (server.getTickCount() % 100 == 0) {
				write();
			}
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> write());
	}

	private static void write() {
		for (String slow : SlowTicks.SERVER.found()) {
			life.shizune.mistinn.Mistinn.LOGGER.info("[mistinn slow] {}", slow);
		}
		for (String slow : SlowTicks.FRAMES.found()) {
			life.shizune.mistinn.Mistinn.LOGGER.info("[mistinn slow] {}", slow);
		}
	}
}
