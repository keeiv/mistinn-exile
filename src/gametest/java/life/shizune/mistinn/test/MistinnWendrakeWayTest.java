package life.shizune.mistinn.test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.wendrake.Keeping;
import life.shizune.mistinn.wendrake.Wendrake;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * A wendrake left far behind, over real country with nobody on it, comes the whole way back on its feet. Run with
 * {@code -Dmistinn.longway=5000} for a trip of days, and {@code -Dmistinn.longway.log=<file>} to have its road written down.
 */
public final class MistinnWendrakeWayTest {
	private static final int FAR = Integer.getInteger("mistinn.longway", 600);
	private static final int FROM = Integer.getInteger("mistinn.longway.from", 4000);
	private static final String LOG = System.getProperty("mistinn.longway.log");

	static ServerLevel wild(final GameTestHelper helper) {
		return helper.getLevel().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath("mistinn-test", "wild")));
	}

	/** Fair weather there, for as long as it is asked for every tick: in a thunderstorm of the world's own it lies down and waits, ten minutes at a time. */
	static void fair(final ServerLevel wild) {
		wild.setRainLevel(0.0F);
		wild.setThunderLevel(0.0F);
	}

	static BlockPos ground(final ServerLevel level, final int x, final int z) {
		level.getChunk(x >> 4, z >> 4);
		return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
	}

	static ServerPlayer hunter(final ServerLevel wild, final int x, final int z) {
		BlockPos camp = ground(wild, x, z);
		ServerPlayer hunter = MockHunter.in(wild, GameType.CREATIVE);
		hunter.teleportTo(wild, camp.getX() + 0.5, camp.getY(), camp.getZ() + 0.5, java.util.Set.of(), 0.0F, 0.0F, true);
		return hunter;
	}

	static Wendrake left(final ServerLevel wild, final ServerPlayer hunter, final int x, final int z) {
		BlockPos from = ground(wild, x, z);
		Wendrake own = MistinnEntities.WENDRAKE.create(wild, EntitySpawnReason.COMMAND);
		own.snapTo(from.getX() + 0.5, from.getY(), from.getZ() + 0.5, 0.0F, 0.0F);
		wild.addFreshEntity(own);
		own.joins(hunter);
		return own;
	}

	/** Where it is and what it is about, for a failure to say. */
	static String about(final ServerPlayer hunter) {
		Wendrake now = Keeping.find(hunter);
		return now == null ? "nowhere awake, last at " + Keeping.of(hunter).at()
			: now.stageName() + " at " + now.position() + ", they at " + hunter.position() + ", covered " + now.homeward().covered() + ", helped " + now.homeward().helped()
				+ ", its way " + (now.getNavigation().getPath() == null ? "none" : now.getNavigation().getPath().toString()) + ", " + now.level().getBlockState(now.blockPosition());
	}

	/** The land about it is there before it goes on: a test's ticks go by far quicker than the land can be made, as no real second does. */
	private static void awake(final ServerLevel wild, final Wendrake self) {
		ChunkPos at = self.chunkPosition();
		ChunkPos.rangeClosed(at, 3).forEach(chunk -> wild.getChunk(chunk.x(), chunk.z()));
	}

	private static void go(final ServerPlayer hunter) {
		hunter.level().getServer().getPlayerList().remove(hunter);
	}

	@GameTest(maxTicks = 260000)
	public void itComesTheWholeWay(final GameTestHelper helper) {
		ServerLevel wild = wild(helper);
		helper.assertTrue(wild != null, "there is real country to cross");
		int lanes = Integer.getInteger("mistinn.longway.lanes", 1);
		List<ServerPlayer> hunters = new ArrayList<>();
		for (int lane = 0; lane < lanes; lane++) {
			int z = FROM + lane * 6000;
			ServerPlayer hunter = hunter(wild, 0, z);
			left(wild, hunter, FAR, z);
			Keeping.call(hunter);
			hunters.add(hunter);
		}
		List<String> road = new ArrayList<>();
		long[] ticks = {0L};
		double[] leap = {0.0};
		double[] last = new double[lanes];
		boolean[] home = new boolean[lanes];
		java.util.Arrays.fill(last, FAR);
		helper.onEachTick(() -> {
			fair(wild);
			if (++ticks[0] == 3) {
				// it sets out at first light
				wild.dimensionType().defaultClock().ifPresent(clock -> wild.clockManager().setTotalTicks(clock, 240000L));
			}
			for (int lane = 0; lane < lanes; lane++) {
				ServerPlayer hunter = hunters.get(lane);
				Wendrake now = home[lane] ? null : Keeping.find(hunter);
				if (now == null) {
					continue;
				}
				awake(wild, now);
				leap[0] = Math.max(leap[0], Math.abs(now.getX() - last[lane]));
				last[lane] = now.getX();
				if (ticks[0] % 100 == 0 || !now.isComing()) {
					road.add(String.format(Locale.ROOT, "%d,%d,%s,%.1f,%.1f,%.1f,%s,%d,%.0f,%d", lane, ticks[0], wild.isDarkOutside(), now.getX(), now.getY(),
						now.getZ(), now.stageName(), wild.getChunkSource().getLoadedChunksCount(), now.homeward().covered(), now.homeward().helped()));
				}
				home[lane] = !now.isComing() && now.distanceTo(hunter) < 48.0F;
				if (home[lane]) {
					now.discard();
				}
			}
			if (ticks[0] % 2000 == 0) {
				write(road);
			}
		});
		helper.succeedWhen(() -> {
			for (int lane = 0; lane < lanes; lane++) {
				helper.assertTrue(home[lane], "it is still on its way, at " + last[lane]);
			}
			helper.assertTrue(leap[0] < 30.0, "it was never carried there: " + leap[0]);
			write(road);
			hunters.forEach(MistinnWendrakeWayTest::go);
		});
	}

	/** While its hunter is out of the world it stays where it got to, asleep with its ground; it goes on when they are back. */
	@GameTest(maxTicks = 9000)
	public void itWaitsWhileTheyAreAway(final GameTestHelper helper) {
		ServerLevel wild = wild(helper);
		ServerPlayer hunter = hunter(wild, 0, -6000);
		java.util.UUID who = hunter.getUUID();
		java.util.UUID which = left(wild, hunter, 420, -6000).getUUID();
		Keeping.call(hunter);
		double[] stood = new double[1];
		ServerPlayer[] back = new ServerPlayer[1];
		helper.startSequence()
			.thenIdle(400)
			.thenWaitUntil(() -> helper.assertTrue(Keeping.find(hunter) != null, "it is up and about"))
			.thenExecute(() -> {
				Wendrake now = Keeping.find(hunter);
				helper.assertTrue(now != null && now.isComing() && now.getX() < 405.0, "it has set out: " + (now == null ? "lost" : now.getX()));
				stood[0] = now.getX();
				go(hunter);
			})
			.thenIdle(500)
			.thenExecute(() -> {
				helper.assertTrue(wild.getEntity(which) == null, "the ground it stands on is let go of while they are away");
				back[0] = MockHunter.in(wild, GameType.CREATIVE, who);
				helper.assertTrue(Keeping.of(back[0]) != null && Keeping.of(back[0]).coming(), "they still have it, and it is still coming");
			})
			.thenWaitUntil(() -> {
				Wendrake now = Keeping.find(back[0]);
				helper.assertTrue(now != null, "its ground is awake again");
			})
			.thenExecute(() -> helper.assertTrue(Math.abs(Keeping.find(back[0]).getX() - stood[0]) < 40.0, "it stood where they left it: "
				+ stood[0] + " " + Keeping.find(back[0]).getX()))
			.thenWaitUntil(() -> helper.assertTrue(!Keeping.of(back[0]).coming(), "it goes on to them: " + about(back[0])))
			.thenExecute(() -> {
				helper.assertTrue(Keeping.find(back[0]).distanceTo(back[0]) < 48.0F, "it is with them");
				Keeping.find(back[0]).discard();
				go(back[0]);
			})
			.thenSucceed();
	}

	/** One the world has lost is found again where it was last seen, and there are never two of it. */
	@GameTest(maxTicks = 9000)
	public void aLostOneIsFoundAgain(final GameTestHelper helper) {
		ServerLevel wild = wild(helper);
		ServerPlayer hunter = hunter(wild, 0, -12000);
		left(wild, hunter, 300, -12000);
		Keeping.call(hunter);
		Wendrake[] lost = new Wendrake[1];
		helper.startSequence()
			.thenIdle(200)
			// the ground under it is made in its own time, however fast the ticks go by
			.thenWaitUntil(() -> helper.assertTrue(Keeping.find(hunter) != null, "it is up and about"))
			.thenExecute(() -> {
				lost[0] = Keeping.find(hunter);
				lost[0].discard();
			})
			.thenWaitUntil(() -> {
				Wendrake again = Keeping.find(hunter);
				helper.assertTrue(again != null && again != lost[0], "it is found again");
			})
			.thenExecute(() -> {
				Wendrake again = Keeping.find(hunter);
				helper.assertTrue(again.isTamed() && again.isComing() && Math.abs(again.getX() - lost[0].getX()) < 24.0, "as it was, where it was");
				// the lost one turns up after all, as one from an old piece of the world would
				Wendrake old = MistinnEntities.WENDRAKE.create(wild, EntitySpawnReason.LOAD);
				old.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, wild.registryAccess(), Keeping.of(hunter).body()));
				old.setUUID(java.util.UUID.randomUUID());
				old.snapTo(again.getX(), again.getY(), again.getZ());
				wild.addFreshEntity(old);
			})
			.thenIdle(40)
			.thenExecute(() -> {
				List<Wendrake> all = wild.getEntitiesOfClass(Wendrake.class, Keeping.find(hunter).getBoundingBox().inflate(96.0), w -> w.isTamed());
				helper.assertValueEqual(all.size(), 1, "how many of it there are");
				all.getFirst().discard();
				go(hunter);
			})
			.thenSucceed();
	}

	private static void write(final List<String> road) {
		if (LOG == null) {
			return;
		}
		try {
			Files.write(Path.of(LOG), road);
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}
}
