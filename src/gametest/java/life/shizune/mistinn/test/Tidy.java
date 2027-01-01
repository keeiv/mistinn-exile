package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.locks.LockSupport;
import life.shizune.mistinn.Mistinn;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestException;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * What a server test leaves behind is cleared away as it ends, whether it passed or not: the hunters it had join go home,
 * and the ground it kept at work is let go. All the tests share one server, and nobody was ever sent away: by the last of
 * them six hundred hunters stood about being fed and mended every tick, on land held for tests long over, and the server
 * spent most of its time on them.
 *
 * What a test does on each tick is kept here too. The game writes such a thing down once for every tick the test may
 * last, thousands of times over, and reads through all of it on each of them.
 */
public final class Tidy {
	/** What one test has to have put back. */
	private static final class Left {
		private final List<Runnable> eachTick = new ArrayList<>();
		private final List<UUID> hunters = new ArrayList<>();
		private final List<Ground> grounds = new ArrayList<>();
	}

	private record Ground(ServerLevel level, List<ChunkPos> chunks) {
	}

	private record Place(ResourceKey<Level> level, ChunkPos chunk) {
	}

	private static final Map<GameTestInfo, Left> LEFT = new IdentityHashMap<>();
	/** How many grounds each chunk is held for: two tests may share a stretch of it. Where a test stands the game holds the land itself, and that is not in here. */
	private static final Map<Place, Integer> HELD = new HashMap<>();
	/** The test whose turn it is; null outside the tests' own ticks, and in a client's test. */
	private static @Nullable GameTestInfo turn;

	private Tidy() {
	}

	/** One test's turn in a tick begins. */
	public static void begin(final GameTestInfo test) {
		turn = test;
	}

	/** And ends; with the test over, everything it left goes. */
	public static void end(final GameTestInfo test) {
		turn = null;
		Left left = test.isDone() ? LEFT.remove(test) : null;
		if (left == null) {
			return;
		}
		left.grounds.forEach(Tidy::release);
		for (UUID who : left.hunters) {
			ServerPlayer hunter = test.getLevel().getServer().getPlayerList().getPlayer(who);
			if (hunter != null) {
				hunter.level().getServer().getPlayerList().remove(hunter);
			}
		}
	}

	/** Something the test does on every tick from now on, for as long as it may last. */
	public static void onEachTick(final GameTestInfo test, final Runnable action) {
		LEFT.computeIfAbsent(test, one -> new Left()).eachTick.add(action);
	}

	/** Does what the test does on every tick; returns what went wrong in it, or null. */
	public static @Nullable Exception eachTick(final GameTestInfo test) {
		Left left = LEFT.get(test);
		if (left == null || test.getTick() >= test.getTimeoutTicks()) {
			return null;
		}
		Exception wrong = null;
		for (Runnable action : List.copyOf(left.eachTick)) {
			try {
				action.run();
			} catch (GameTestException failed) {
				wrong = failed;
			} catch (Exception broken) {
				Mistinn.LOGGER.error("A test broke down in what it does each tick", broken);
				wrong = broken;
			}
		}
		return wrong;
	}

	/**
	 * Gives a disk or another thread five milliseconds, while a test waits for what they do. The server goes through a test's
	 * ticks as fast as it can, four thousand of them in three seconds, and a world is no sooner written for that.
	 */
	static void breathe() {
		LockSupport.parkNanos(5_000_000L);
	}

	/** A hunter has joined for the test whose turn it is. */
	static void joined(final ServerPlayer hunter) {
		if (turn != null) {
			LEFT.computeIfAbsent(turn, one -> new Left()).hunters.add(hunter.getUUID());
		}
	}

	/** Keeps the ground this far round {@code middle} at work until the test whose turn it is ends; returns whether there is one. */
	static boolean hold(final ServerLevel level, final BlockPos middle, final int half) {
		if (turn == null) {
			return false;
		}
		Ground ground = new Ground(level, ChunkPos.rangeClosed(ChunkPos.containing(middle.offset(-half, 0, -half)), ChunkPos.containing(middle.offset(half, 0, half))).toList());
		LEFT.computeIfAbsent(turn, one -> new Left()).grounds.add(ground);
		for (ChunkPos chunk : ground.chunks()) {
			Place place = new Place(level.dimension(), chunk);
			if (HELD.containsKey(place) || !level.getForceLoadedChunks().contains(chunk.pack())) {
				if (HELD.merge(place, 1, Integer::sum) == 1) {
					level.setChunkForced(chunk.x(), chunk.z(), true);
				}
			}
		}
		return true;
	}

	/** Lets go of all the ground the test whose turn it is holds in this world, before its end; returns whether there is such a test. */
	static boolean letGo(final ServerLevel level) {
		if (turn == null) {
			return false;
		}
		Left left = LEFT.get(turn);
		if (left != null) {
			left.grounds.stream().filter(ground -> ground.level() == level).forEach(Tidy::release);
			left.grounds.removeIf(ground -> ground.level() == level);
		}
		return true;
	}

	private static void release(final Ground ground) {
		for (ChunkPos chunk : ground.chunks()) {
			Place place = new Place(ground.level().dimension(), chunk);
			if (HELD.containsKey(place) && HELD.merge(place, -1, (had, less) -> had + less == 0 ? null : had + less) == null) {
				ground.level().setChunkForced(chunk.x(), chunk.z(), false);
			}
		}
	}
}
