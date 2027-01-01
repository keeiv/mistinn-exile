package life.shizune.mistinn.test;

import java.util.concurrent.locks.LockSupport;
import life.shizune.mistinn.test.mixin.ChunksAccessor;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ServerLevel;

/**
 * How fast the server's tests go by. The test server never waits between ticks, so a hundred of them may be over in the
 * time it takes to load a few chunks, and whoever stands there stands still for all of it: a test given a hundred and
 * twenty ticks then fails on a slow machine and passes on a quick one. While there is land on its way, a tick lasts up to
 * a twentieth of a second, as long as a real one; with none to wait for, they go by as fast as they can be worked out.
 */
public final class TestPace {
	private static final long TICK = 50_000_000L;
	private static final long LOOKS_AGAIN = 200_000L;

	private TestPace() {
	}

	/** Called between one tick and the next. */
	public static void keep(final MinecraftServer server) {
		long until = System.nanoTime() + TICK;
		while (onItsWay(server) && System.nanoTime() < until) {
			LockSupport.parkNanos(LOOKS_AGAIN);
		}
	}

	/** Whether any land asked for is not there yet; what there is to do for it on the server's own thread is done meanwhile. */
	private static boolean onItsWay(final MinecraftServer server) {
		boolean some = false;
		for (ServerLevel level : server.getAllLevels()) {
			for (ChunkHolder chunk : ((ChunksAccessor) level.getChunkSource().chunkMap).mistinn$asked().values()) {
				if (!chunk.getFullChunkFuture().isDone() || !chunk.getTickingChunkFuture().isDone() || !chunk.getEntityTickingChunkFuture().isDone()) {
					some = true;
					break;
				}
			}
			while (some && level.getChunkSource().pollTask()) {
				// every task there is for this level
				Thread.onSpinWait();
			}
		}
		return some;
	}
}
