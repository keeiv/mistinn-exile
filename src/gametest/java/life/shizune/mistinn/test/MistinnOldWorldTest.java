package life.shizune.mistinn.test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.fix.SaveAside;
import life.shizune.mistinn.fix.VanillaFixes;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.server.MinecraftServer;

/**
 * A measure, not a check: opens a copy of a world that has been played ({@code -Dmistinn.world=<folder>}) and says how
 * long it takes, first the hunter's first ticks in it and then a while of standing there. Run with {@code -PslowTicks}
 * to see where a long tick went; {@code -Dmistinn.saves=10} makes that many autosaves each way and says how long they took.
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
			saves(context, world);
		}
	}

	/**
	 * Autosaves, as the game makes one every five minutes, and how long the server stands still for each: in turn with its
	 * small files put aside ({@link SaveAside}) and as vanilla writes them, two seconds apart, for a file just written is
	 * still held for a moment and the next write to it waits.
	 */
	private static void saves(final ClientGameTestContext context, final TestSingleplayerContext world) {
		Map<Boolean, List<Double>> took = Map.of(true, new ArrayList<>(), false, new ArrayList<>());
		for (int i = 0; i < 2 * Integer.getInteger("mistinn.saves", 0); i++) {
			boolean aside = i % 2 == 0;
			context.waitTicks(40);
			world.getServer().runOnServer(server -> {
				VanillaFixes.set(VanillaFixes.SAVE_ASIDE, aside);
				long start = System.nanoTime();
				autosave(server);
				took.get(aside).add((System.nanoTime() - start) / 1e6);
				VanillaFixes.set(VanillaFixes.SAVE_ASIDE, true);
			});
		}
		took.forEach((aside, all) -> Mistinn.LOGGER.info("[mistinn save] {}: {} ms", aside ? "files put aside" : "vanilla's way",
			all.stream().sorted().map(ms -> String.format(Locale.ROOT, "%.1f", ms)).toList()));
	}

	private static void autosave(final MinecraftServer server) {
		try {
			Method save = MinecraftServer.class.getDeclaredMethod("autoSave");
			save.setAccessible(true);
			save.invoke(server);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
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
