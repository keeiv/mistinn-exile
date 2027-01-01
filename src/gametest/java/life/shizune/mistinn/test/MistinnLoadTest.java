package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.hardship.Hardship;
import life.shizune.mistinn.story.WorldMode;
import life.shizune.mistinn.udasru.Udasru;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;

/**
 * A measure, not a check (run only when named): how long the server's ticks take under load, in a free world at night
 * with seventy creatures closing on the hunter, then fifty of the mod's own, and walking through the epic's capital as it rises. Each part logs the
 * mean, the 95th percentile and the slowest tick; run with {@code -Pjfr=<file>} to see where the time goes.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnLoadTest implements FabricClientGameTest {
	private static final List<Long> TICKS = new ArrayList<>();
	/** How many of Udasru's pieces each measured tick built. */
	private static final List<Integer> BUILT = new ArrayList<>();
	private static int builtBefore;
	private static long start;
	/** The garbage collector's pauses while measuring, in milliseconds. */
	private static final List<Long> PAUSES = java.util.Collections.synchronizedList(new ArrayList<>());
	private static boolean measuring;

	@Override
	public void runTest(final ClientGameTestContext context) {
		String only = System.getProperty("mistinn.only", "");
		if (!Arrays.asList(only.split(",")).contains(getClass().getSimpleName())) {
			return;
		}
		for (java.lang.management.GarbageCollectorMXBean bean : java.lang.management.ManagementFactory.getGarbageCollectorMXBeans()) {
			((javax.management.NotificationEmitter) bean).addNotificationListener((notification, handback) -> {
				if (measuring && notification.getType().equals(com.sun.management.GarbageCollectionNotificationInfo.GARBAGE_COLLECTION_NOTIFICATION)) {
					com.sun.management.GarbageCollectionNotificationInfo info = com.sun.management.GarbageCollectionNotificationInfo.from(
						(javax.management.openmbean.CompositeData) notification.getUserData());
					// G1's concurrent work and ZGC's cycles run alongside the game: only what stops it counts as a pause
					if (!info.getGcName().contains("Cycles") && !info.getGcName().contains("Concurrent")) {
						PAUSES.add(info.getGcInfo().getDuration());
					}
				}
			}, null, null);
		}
		ServerTickEvents.START_SERVER_TICK.register(server -> {
			SlowTicks.SERVER.begin();
			start = System.nanoTime();
			builtBefore = server.overworld().getAttachedOrElse(life.shizune.mistinn.udasru.UdasruSites.BUILT, List.of()).size();
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			long took = System.nanoTime() - start;
			SlowTicks.SERVER.end();
			if (measuring) {
				TICKS.add(took);
				BUILT.add(server.overworld().getAttachedOrElse(life.shizune.mistinn.udasru.UdasruSites.BUILT, List.of()).size() - builtBefore);
			}
		});
		// a free world at night, the creatures closing in
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("time set midnight");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.getAbilities().invulnerable = true;
				player.onUpdateAbilities();
				ServerLevel level = (ServerLevel) player.level();
				List<EntityType<? extends Mob>> kinds = List.of(EntityTypes.ZOMBIE, EntityTypes.SKELETON, EntityTypes.SPIDER, EntityTypes.CREEPER);
				for (int i = 0; i < 70; i++) {
					double a = i * 2.39996;
					double r = 10 + (i % 14);
					Mob mob = kinds.get(i % kinds.size()).create(level, EntitySpawnReason.COMMAND);
					int x = (int) (player.getX() + Math.cos(a) * r);
					int z = (int) (player.getZ() + Math.sin(a) * r);
					mob.snapTo(x + 0.5, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z + 0.5, 0.0F, 0.0F);
					mob.setPersistenceRequired();
					level.addFreshEntity(mob);
				}
			});
			measure(context, "a free world at night, seventy creatures closing in", 600);
		}
		// the mod's own creatures, which think more than the game's: fifty of them closing in
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("time set midnight");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.getAbilities().invulnerable = true;
				player.onUpdateAbilities();
				ServerLevel level = (ServerLevel) player.level();
				List<EntityType<? extends Mob>> kinds = List.of(life.shizune.mistinn.registry.MistinnEntities.SALT_CORPSE,
					life.shizune.mistinn.registry.MistinnEntities.LAMP_THRALL, life.shizune.mistinn.registry.MistinnEntities.MIST_SHADE,
					life.shizune.mistinn.registry.MistinnEntities.PIRATE, life.shizune.mistinn.registry.MistinnEntities.RIFT_HOUND,
					life.shizune.mistinn.registry.MistinnEntities.RIFT_WALKER, EntityTypes.ZOMBIE);
				for (int i = 0; i < 50; i++) {
					double a = i * 2.39996;
					double r = 10 + (i % 12);
					Mob mob = kinds.get(i % kinds.size()).create(level, EntitySpawnReason.COMMAND);
					int x = (int) (player.getX() + Math.cos(a) * r);
					int z = (int) (player.getZ() + Math.sin(a) * r);
					mob.snapTo(x + 0.5, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z + 0.5, 0.0F, 0.0F);
					mob.setPersistenceRequired();
					level.addFreshEntity(mob);
				}
			});
			measure(context, "the mod's own creatures, fifty closing in", 600);
		}
		// what the game keeps in memory once the rubbish is out: twice, as the first round frees what the second can reach
		System.gc();
		System.gc();
		life.shizune.mistinn.Mistinn.LOGGER.info("[mistinn load] kept in memory: {} MB",
			java.lang.management.ManagementFactory.getMemoryMXBean().getHeapMemoryUsage().getUsed() / 1_000_000);
		if (Boolean.getBoolean("mistinn.load.short")) {
			return;
		}
		// the epic: the capital rising round the hunter
		WorldMode.choose(WorldMode.EPIC);
		Hardship.choose(Hardship.HUNTER);
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setWorldType(
			new WorldCreationUiState.WorldTypeEntry(s.getSettings().worldgenLoadContext().lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(Udasru.PRESET))))
			.create()) {
			context.waitTicks(100);
			for (int[] at : new int[][] {{0, 150}, {0, 40}, {40, 0}, {0, -40}, {-50, 0}}) {
				world.getServer().runOnServer(server -> {
					ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
					player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
					player.getAbilities().flying = true;
					player.onUpdateAbilities();
					player.teleportTo(player.level(), at[0] + 0.5, 150, at[1] + 0.5, Set.of(), 0.0F, 0.0F, true);
				});
				closeScreens(context);
				measure(context, "the capital, at " + at[0] + ", " + at[1], 200);
			}
		}
		WorldMode.choose(null);
		Hardship.choose(null);
	}

	private static void measure(final ClientGameTestContext context, final String what, final int ticks) {
		TICKS.clear();
		BUILT.clear();
		PAUSES.clear();
		PacketCount.start();
		measuring = true;
		for (int t = 0; t < ticks; t += 20) {
			context.waitTicks(20);
		}
		measuring = false;
		long[] sorted = TICKS.stream().mapToLong(Long::longValue).sorted().toArray();
		if (sorted.length == 0) {
			return;
		}
		double mean = Arrays.stream(sorted).average().orElse(0) / 1e6;
		double p95 = sorted[(int) (sorted.length * 0.95)] / 1e6;
		double max = sorted[sorted.length - 1] / 1e6;
		int fps = context.computeOnClient(mc -> mc.getFps());
		int pieces = BUILT.stream().mapToInt(Integer::intValue).sum();
		int most = BUILT.stream().mapToInt(Integer::intValue).max().orElse(0);
		long over = Arrays.stream(sorted).filter(t -> t > 50_000_000L).count();
		life.shizune.mistinn.Mistinn.LOGGER.info("[mistinn load] {}: {} ticks, mean {} ms, p95 {} ms, slowest {} ms, {} over 50 ms; client {} fps; {} pieces built, at most {} in a tick",
			what, sorted.length, String.format("%.2f", mean), String.format("%.2f", p95), String.format("%.2f", max), over, fps, pieces, most);
		long[] pauses;
		synchronized (PAUSES) {
			pauses = PAUSES.stream().mapToLong(Long::longValue).sorted().toArray();
		}
		life.shizune.mistinn.Mistinn.LOGGER.info("[mistinn load] {}: gc {} pauses, {} ms in all, longest {} ms, {} over 50 ms", what, pauses.length,
			Arrays.stream(pauses).sum(), pauses.length == 0 ? 0 : pauses[pauses.length - 1], Arrays.stream(pauses).filter(p -> p > 50).count());
		life.shizune.mistinn.Mistinn.LOGGER.info("[mistinn load] {}: sent {}", what, PacketCount.stop(14, sorted.length / 20.0));
		for (String slow : SlowTicks.FRAMES.found()) {
			life.shizune.mistinn.Mistinn.LOGGER.info("[mistinn load] {}: slow {}", what, slow);
		}
		for (String slow : SlowTicks.SERVER.found()) {
			life.shizune.mistinn.Mistinn.LOGGER.info("[mistinn load] {}: slow {}", what, slow);
		}
	}

	private static void closeScreens(final ClientGameTestContext context) {
		for (int quiet = 0; quiet < 3;) {
			boolean clear = context.computeOnClient(mc -> {
				if (mc.gui.screen() != null) {
					mc.gui.screen().onClose();
				}
				return mc.gui.screen() == null && life.shizune.mistinn.client.story.StoryClient.idle();
			});
			quiet = clear ? quiet + 1 : 0;
			context.waitTicks(1);
		}
	}
}
