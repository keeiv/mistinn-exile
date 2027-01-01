package life.shizune.mistinn.test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;

/**
 * A measure, not a check: opens a copy of a world that has been played ({@code -Dmistinn.world=<folder>}) and says how
 * long it takes, first the hunter's first ticks in it and then a while of standing there. Run with {@code -PslowTicks}
 * to see where a long tick went.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnOldWorldTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		String from = System.getProperty("mistinn.world", "");
		if (from.isBlank() || TestFilter.skip(getClass())) {
			return;
		}
		TestWorldSave save;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			save = world.getWorldSave();
		}
		replace(Path.of(from), save.getSaveDirectory());
		long began = System.nanoTime();
		try (TestSingleplayerContext world = save.open()) {
			Mistinn.LOGGER.info("[mistinn old] in the world after {} ms", (System.nanoTime() - began) / 1_000_000L);
			world.getServer().runOnServer(server -> Mistinn.LOGGER.info("[mistinn old] the server answers after {} ms, at tick {}",
				(System.nanoTime() - began) / 1_000_000L, server.getTickCount()));
			context.waitTicks(20);
			Mistinn.LOGGER.info("[mistinn old] twenty ticks on after {} ms", (System.nanoTime() - began) / 1_000_000L);
			context.waitTicks(200);
			world.getServer().runOnServer(server -> Mistinn.LOGGER.info("[mistinn old] settled: tick {}, {} ms a tick", server.getTickCount(),
				server.getAverageTickTimeNanos() / 1e6));
		}
	}

	private static void replace(final Path from, final Path to) {
		try {
			List<Path> old;
			try (Stream<Path> files = Files.walk(to)) {
				old = files.sorted(java.util.Comparator.reverseOrder()).filter(file -> !file.equals(to)).toList();
			}
			for (Path file : old) {
				Files.delete(file);
			}
			List<Path> played;
			try (Stream<Path> files = Files.walk(from)) {
				played = files.filter(file -> !file.equals(from)).toList();
			}
			for (Path file : played) {
				Files.copy(file, to.resolve(from.relativize(file).toString()));
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
