package life.shizune.mistinn.test;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.BooleanSupplier;
import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.InactivityFpsLimit;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * A measure, not a check (run only when named): whether a world grows slower or larger the longer it is played. A hunter
 * in full armour stands in ordinary country for hours of the game's time, and after every ten minutes of it the log says
 * how long a tick takes, the longest there was, what is kept in memory and what is about. {@code -Dmistinn.parts=40} for
 * how many times ten minutes; with {@code -PslowTicks} the log names each long tick as well. The test client keeps the
 * server to its own pace, so the server is ticked ahead by hand: ten minutes take about twenty seconds. With
 * {@code -Dmistinn.roam=600} the hunter goes that many blocks further on before each part, to country not seen before.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnLongPlayTest implements FabricClientGameTest {
	private static final int PART = 12000;
	/** How many ticks the server goes for each of the client's. */
	private static final int AHEAD = 50;
	private static final int ROAM = Integer.getInteger("mistinn.roam", 0);
	private static long began;
	private static long spent;
	private static long ticks;
	private static long longest;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (!Arrays.asList(System.getProperty("mistinn.only", "").split(",")).contains(getClass().getSimpleName())) {
			return;
		}
		ServerTickEvents.START_SERVER_TICK.register(server -> began = System.nanoTime());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			long took = System.nanoTime() - began;
			spent += took;
			ticks++;
			longest = Math.max(longest, took);
		});
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setSeed("3412")).create()) {
			world.getServer().runCommand("effect give @a minecraft:resistance infinite 4 true");
			world.getServer().runCommand("effect give @a minecraft:saturation infinite 4 true");
			for (String piece : new String[] {"head with minecraft:netherite_helmet", "chest with minecraft:netherite_chestplate", "legs with minecraft:netherite_leggings",
				"feet with minecraft:netherite_boots"}) {
				world.getServer().runCommand("item replace entity @a armor." + piece);
			}
			// the game draws ten a second once nobody has touched a key for ten minutes, and the server would go no faster
			context.runOnClient(client -> client.options.inactivityFpsLimit().set(InactivityFpsLimit.MINIMIZED));
			context.waitTicks(200);
			told(context, world, 0);
			for (int part = 1; part <= Integer.getInteger("mistinn.parts", 12); part++) {
				if (ROAM > 0) {
					world.getServer().runOnServer(MistinnLongPlayTest::on);
					context.waitTicks(200);
				}
				spent = 0;
				ticks = 0;
				longest = 0;
				while (ticks < PART) {
					world.getServer().runOnServer(MistinnLongPlayTest::ahead);
					context.waitTick();
				}
				told(context, world, part * PART);
			}
		}
	}

	/** The hunter further on, on top of whatever stands there. */
	private static void on(final MinecraftServer server) {
		ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
		int x = hunter.getBlockX() + ROAM;
		hunter.level().getChunk(x >> 4, hunter.getBlockZ() >> 4);
		hunter.teleportTo(hunter.level(), x + 0.5, hunter.level().getHeight(Heightmap.Types.MOTION_BLOCKING, x, hunter.getBlockZ()), hunter.getZ(), Set.of(), 0.0F, 0.0F, true);
	}

	private static void ahead(final MinecraftServer server) {
		try {
			Method tick = MinecraftServer.class.getDeclaredMethod("tickServer", BooleanSupplier.class);
			tick.setAccessible(true);
			BooleanSupplier noTimeLeft = () -> false;
			for (int i = 0; i < AHEAD; i++) {
				tick.invoke(server, noTimeLeft);
			}
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static void told(final ClientGameTestContext context, final TestSingleplayerContext world, final int at) {
		System.gc();
		context.waitTicks(10);
		System.gc();
		long kept = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) >> 20;
		String about = world.getServer().computeOnServer(server -> {
			Map<String, Integer> kinds = new TreeMap<>();
			int all = 0;
			for (ServerLevel level : server.getAllLevels()) {
				for (Entity entity : level.getAllEntities()) {
					kinds.merge(entity.getType().toShortString(), 1, Integer::sum);
					all++;
				}
			}
			kinds.values().removeIf(many -> many < 8);
			return all + " about, of them " + kinds;
		});
		Mistinn.LOGGER.info("[mistinn long] after {} ticks: {} ms a tick, the longest {} ms, {} MB kept, {}", at,
			String.format("%.2f", ticks == 0 ? 0.0 : spent / 1e6 / ticks), longest / 1_000_000L, kept, about);
	}
}
