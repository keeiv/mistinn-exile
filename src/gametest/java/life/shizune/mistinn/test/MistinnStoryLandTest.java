package life.shizune.mistinn.test;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.function.Function;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.story.StoryAnchor;
import life.shizune.mistinn.story.StoryProgress;
import life.shizune.mistinn.story.StorySaltRoad;
import life.shizune.mistinn.story.StorySaltWorks;
import life.shizune.mistinn.story.StoryService;
import life.shizune.mistinn.story.StoryStep;
import life.shizune.mistinn.story.WorldMode;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;

/**
 * A measure, not a check (run only when named): how long a story world stands still while each of the story's places is
 * looked for and built, in ordinary country nobody has been to, at the moment a hunter gets that far.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnStoryLandTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (!Arrays.asList(System.getProperty("mistinn.only", "").split(",")).contains(getClass().getSimpleName())) {
			return;
		}
		for (String seed : System.getProperty("mistinn.seeds", "3412,20270101").split(",")) {
			WorldMode.choose(WorldMode.STORY);
			try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setSeed(seed)).create()) {
				// as long as it takes a hunter to walk there, or hardly any: with the ground looked for ahead, and without
				int walks = Integer.getInteger("mistinn.walks", 40);
				world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().forEach(hunter ->
					hunter.setAttached(StoryService.PROGRESS, new StoryProgress(StoryStep.LIGHTHOUSE, java.util.Optional.empty(), java.util.List.of(), true))));
				context.waitTicks(walks);
				time(world, seed, "the salt road", StorySaltRoad::ensureRoad);
				context.waitTicks(walks);
				time(world, seed, "the salt works", StorySaltWorks::ensureWorks);
				context.waitTicks(walks);
				time(world, seed, "the Mist Inn", StoryAnchor::ensureInn);
				context.waitTicks(40);
				time(world, seed, "the shaft", server -> deep("ensureShaft", server));
				context.waitTicks(40);
				// the ground is asked for the first time, and it goes up once that is there
				for (boolean[] up = {false}; !up[0]; context.waitTicks(10)) {
					time(world, seed, "the vein in the Nether", server -> up[0] = (boolean) deep("ensureVein", server, server.getLevel(Level.NETHER), new BlockPos(0, 64, 0)));
				}
				context.waitTicks(40);
				time(world, seed, "the anchor in the End", server -> deep("ensureAnchor", server, server.getLevel(Level.END)));
				context.waitTicks(20);
			}
		}
		WorldMode.choose(null);
	}

	private static void time(final TestSingleplayerContext world, final String seed, final String what, final Function<MinecraftServer, Object> builds) {
		world.getServer().runOnServer(server -> {
			long began = System.nanoTime();
			Object built = builds.apply(server);
			Mistinn.LOGGER.info("[mistinn land] seed {}, {}: {} ms, {}", seed, what, (System.nanoTime() - began) / 1_000_000L, built);
		});
	}

	/** The places under the ground are the story's own affair: asked for by name. */
	private static Object deep(final String name, final Object... with) {
		try {
			for (Method method : Class.forName("life.shizune.mistinn.story.StoryDeep").getDeclaredMethods()) {
				if (method.getName().equals(name)) {
					method.setAccessible(true);
					return method.invoke(null, with);
				}
			}
		} catch (ReflectiveOperationException error) {
			throw new AssertionError(name, error);
		}
		throw new AssertionError("there is no " + name);
	}
}
